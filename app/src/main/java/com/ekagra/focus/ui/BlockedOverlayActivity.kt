package com.ekagra.focus.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ekagra.focus.MainActivity
import com.ekagra.focus.data.AppCatalog
import com.ekagra.focus.data.FocusRepository
import com.ekagra.focus.ui.theme.DuoColors
import com.ekagra.focus.ui.theme.EkagraTheme
import java.util.Locale

class BlockedOverlayActivity : ComponentActivity() {

    private var currentAppLabel by mutableStateOf("This app")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        currentAppLabel = resolveAppLabel(intent)

        val repository = FocusRepository.getInstance(this)

        setContent {
            val state by repository.state.collectAsState()

            EkagraTheme {
                BackHandler {
                    goHome()
                }
                BlockedOverlayScreen(
                    appLabel = currentAppLabel,
                    remainingSeconds = state.remainingSecondsSnapshot,
                    onBackToEkagra = ::openEkagra,
                    onGoHome = ::goHome
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        currentAppLabel = resolveAppLabel(intent)
    }

    private fun resolveAppLabel(intent: Intent?): String {
        val explicitLabel = intent?.getStringExtra(EXTRA_APP_LABEL)?.trim()
        if (!explicitLabel.isNullOrBlank()) return explicitLabel

        val pkg = intent?.getStringExtra(EXTRA_PACKAGE_NAME)?.trim()
        if (!pkg.isNullOrBlank()) {
            return AppCatalog.getAppLabel(this, pkg)
        }
        return "This app"
    }

    private fun openEkagra() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        startActivity(intent)
        finish()
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_package_name"
        const val EXTRA_APP_LABEL = "extra_app_label"
    }
}

@Composable
private fun BlockedOverlayScreen(
    appLabel: String,
    remainingSeconds: Int,
    onBackToEkagra: () -> Unit,
    onGoHome: () -> Unit
) {
    val isDark = isSystemInDarkTheme()
    val cardBorder = if (isDark) DuoColors.GrayBorderDark else DuoColors.GrayBorderLight
    val cardBg = MaterialTheme.colorScheme.surface
    val cardShape = RoundedCornerShape(24.dp)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Tactile Duolingo-style card with 2.dp border and 4.dp bottom shadow lip
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(y = 4.dp)
                        .clip(cardShape)
                        .background(cardBorder)
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(cardBg)
                        .border(BorderStroke(2.dp, cardBorder), cardShape)
                        .padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Coral Red 3D shield badge
                    Box(
                        modifier = Modifier.size(88.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .offset(y = 4.dp)
                                .clip(CircleShape)
                                .background(DuoColors.RedDark)
                        )
                        Box(
                            modifier = Modifier
                                .size(82.dp)
                                .clip(CircleShape)
                                .background(DuoColors.Red),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Focus Shield active",
                                tint = Color.White,
                                modifier = Modifier.size(42.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Coral red pause pill badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = DuoColors.Red.copy(alpha = if (isDark) 0.22f else 0.12f),
                        border = BorderStroke(1.5.dp, DuoColors.Red.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "FOCUS SHIELD PAUSED",
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = DuoColors.Red
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "$appLabel is paused!",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Protect your streak! Take a deep breath and jump back into your focus quest.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Big tabular countdown pill
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = DuoColors.Blue.copy(alpha = if (isDark) 0.18f else 0.10f),
                        border = BorderStroke(2.dp, DuoColors.Blue.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 22.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Timer,
                                contentDescription = null,
                                tint = DuoColors.Blue,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = formatCountdown(remainingSeconds),
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontFeatureSettings = "tnum"
                                ),
                                fontWeight = FontWeight.ExtraBold,
                                color = DuoColors.BlueDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))

                    // Chunky 3D primary green button
                    DuoTactileButton(
                        text = "BACK TO EKAGRA",
                        containerColor = DuoColors.Green,
                        lipColor = DuoColors.GreenDark,
                        contentColor = Color.White,
                        onClick = onBackToEkagra,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Tactile secondary outlined button
                    DuoTactileButton(
                        text = "GO HOME",
                        containerColor = cardBg,
                        lipColor = cardBorder,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        borderColor = cardBorder,
                        onClick = onGoHome,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun DuoTactileButton(
    text: String,
    containerColor: Color,
    lipColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipHeight = 4.dp
    val topOffset = if (pressed) lipHeight else 0.dp
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .height(54.dp + lipHeight)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
    ) {
        // Bottom 3D lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .align(Alignment.BottomCenter)
                .clip(shape)
                .background(lipColor)
        )
        // Top pressable face
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .offset(y = topOffset)
                .clip(shape)
                .background(containerColor)
                .then(
                    if (borderColor != null) {
                        Modifier.border(BorderStroke(2.dp, borderColor), shape)
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.8.sp,
                color = contentColor
            )
        }
    }
}

private fun formatCountdown(totalSeconds: Int): String {
    val safeSeconds = totalSeconds.coerceAtLeast(0)
    val minutes = safeSeconds / 60
    val seconds = safeSeconds % 60
    return String.format(Locale.US, "%02d:%02d left", minutes, seconds)
}
