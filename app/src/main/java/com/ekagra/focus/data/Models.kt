package com.ekagra.focus.data

enum class TaskTag(val label: String) {
    STUDY("Study"),
    WORK("Work"),
    PERSONAL("Personal"),
    HEALTH("Health")
}

enum class TimerMode(val label: String, val defaultMinutes: Int) {
    FOCUS("Deep Focus", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15)
}

data class TaskItem(
    val id: Long,
    val title: String,
    val tag: TaskTag,
    val done: Boolean = false
)

data class FocusSession(
    val label: String,
    val minutes: Int,
    val timeLabel: String
)

data class InstalledAppInfo(
    val packageName: String,
    val appName: String
)

data class UpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val apkUrl: String,
    val releaseNotes: String = ""
)

data class EkagraState(
    val dailyGoalMinutes: Int = 120,
    val focusMinutesToday: Int = 75,
    val sessionsToday: Int = 3,
    val distractionsCaught: Int = 0,
    val streakDays: Int = 5,
    val xpPoints: Int = 340,
    val shieldActive: Boolean = false,
    val autoShield: Boolean = true,
    val allowModeOnly: Boolean = false,
    val weeklyMinutes: List<Int> = listOf(95, 120, 60, 140, 105, 80, 75),
    val tasks: List<TaskItem> = defaultTasks(),
    val activeTaskId: Long? = 1L,
    val allowedPackages: Set<String> = defaultAllowedPackages(),
    val blockedPackages: Set<String> = defaultBlockedPackages(),
    val recentSessions: List<FocusSession> = defaultRecentSessions(),
    val remainingSecondsSnapshot: Int = TimerMode.FOCUS.defaultMinutes * 60
) {
    companion object {
        fun defaultTasks(): List<TaskItem> = listOf(
            TaskItem(id = 1L, title = "Draft quarterly study outline", tag = TaskTag.STUDY, done = false),
            TaskItem(id = 2L, title = "Review project notes & action items", tag = TaskTag.WORK, done = false),
            TaskItem(id = 3L, title = "20-minute evening walk", tag = TaskTag.HEALTH, done = true)
        )

        fun defaultAllowedPackages(): Set<String> = setOf(
            "com.google.android.apps.docs",
            "com.google.android.keep",
            "com.android.dialer",
            "com.google.android.dialer",
            "com.google.android.calendar",
            "com.android.deskclock",
            "com.google.android.deskclock"
        )

        fun defaultBlockedPackages(): Set<String> = setOf(
            "com.instagram.android",
            "com.google.android.youtube",
            "com.twitter.android",
            "com.reddit.frontpage",
            "com.zhiliaoapp.musically"
        )

        fun defaultRecentSessions(): List<FocusSession> = listOf(
            FocusSession(label = "Morning reading block", minutes = 25, timeLabel = "09:10 AM"),
            FocusSession(label = "Review project notes", minutes = 25, timeLabel = "10:45 AM"),
            FocusSession(label = "Deep writing sprint", minutes = 25, timeLabel = "01:30 PM")
        )
    }
}
