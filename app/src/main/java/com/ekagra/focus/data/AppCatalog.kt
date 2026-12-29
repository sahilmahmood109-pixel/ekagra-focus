package com.ekagra.focus.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.util.Locale

object AppCatalog {
    const val SELF_PACKAGE = "com.ekagra.focus"

    fun getInstalledApps(context: Context): List<InstalledAppInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolveInfos = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0)
        }

        val seenPackages = mutableSetOf<String>()
        return resolveInfos.mapNotNull { info ->
            val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
            if (packageName == SELF_PACKAGE || !seenPackages.add(packageName)) {
                return@mapNotNull null
            }
            val label = runCatching { info.loadLabel(pm).toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: readablePackageFallback(packageName)
            InstalledAppInfo(packageName = packageName, appName = label)
        }.sortedBy { it.appName.lowercase(Locale.getDefault()) }
    }

    fun getAppLabel(context: Context, packageName: String): String {
        val pm = context.packageManager
        return runCatching {
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo).toString()
        }.getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: readablePackageFallback(packageName)
    }

    private fun readablePackageFallback(packageName: String): String {
        val cleaned = packageName.trim()
        if (cleaned.isEmpty()) return "App"
        val segments = cleaned.split('.').filter { it.isNotBlank() }
        val raw = when {
            segments.isEmpty() -> cleaned
            segments.last().equals("android", ignoreCase = true) && segments.size >= 2 ->
                segments[segments.lastIndex - 1]
            else -> segments.last()
        }
        return raw.replace('_', ' ')
            .replace('-', ' ')
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(Locale.getDefault()) else ch.toString()
            }
    }
}
