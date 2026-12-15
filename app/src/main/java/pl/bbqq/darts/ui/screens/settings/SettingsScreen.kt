package pl.bbqq.darts.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.bbqq.darts.AppContainer
import pl.bbqq.darts.BuildConfig
import pl.bbqq.darts.data.repository.CallerMode
import pl.bbqq.darts.data.repository.KeypadMode
import pl.bbqq.darts.domain.caller.CallerEvent
import pl.bbqq.darts.ui.components.SectionLabel
import pl.bbqq.darts.ui.theme.DartsColors

@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit
) {
    val settingsRepo = container.settingsRepository
    val settings by settingsRepo.settings.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DartsColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DartsColors.TextPrimary)
            }
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge,
                color = DartsColors.TextPrimary
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Voice Caller (Lektor) Section
            SettingsSection(title = "Voice Caller") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CallerMode.entries.forEach { mode ->
                            val selected = settings.callerMode == mode
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (selected) DartsColors.EmeraldDark else DartsColors.SurfaceElevated)
                                    .border(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) DartsColors.Emerald else DartsColors.Border,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .clickable { settingsRepo.setCallerMode(mode) }
                                    .padding(vertical = 11.dp, horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = mode.label,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) DartsColors.Emerald else DartsColors.TextSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    if (settings.callerMode != CallerMode.OFF) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    container.currentCaller().announce(CallerEvent.ScoreEntered(11, 490))
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DartsColors.Border)
                            ) {
                                Text("11 (Sad)", fontSize = 12.sp, color = DartsColors.TextPrimary)
                            }
                            OutlinedButton(
                                onClick = {
                                    container.currentCaller().announce(CallerEvent.ScoreEntered(180, 321))
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DartsColors.Emerald)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = DartsColors.Emerald, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("180!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DartsColors.Emerald)
                            }
                            OutlinedButton(
                                onClick = {
                                    container.currentCaller().announce(CallerEvent.MatchWon("Player 1", 40))
                                },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, DartsColors.Amber)
                            ) {
                                Text("Match!", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DartsColors.Amber)
                            }
                        }
                    }

                    Text(
                        text = "Includes the offline emotional Tournament Caller pack (0–180 + match calls) built on the pluggable ScoreCaller interface.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DartsColors.TextMuted
                    )
                }
            }

            // Gameplay Preferences
            SettingsSection(title = "Gameplay") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Default Score Entry Mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = DartsColors.TextPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            KeypadMode.entries.forEach { mode ->
                                val selected = settings.defaultKeypadMode == mode
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) DartsColors.EmeraldDark else DartsColors.SurfaceElevated)
                                        .border(
                                            width = if (selected) 1.5.dp else 1.dp,
                                            color = if (selected) DartsColors.Emerald else DartsColors.Border,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable { settingsRepo.setDefaultKeypadMode(mode) }
                                        .padding(vertical = 11.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) DartsColors.Emerald else DartsColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = DartsColors.Border)

                    SettingsToggleRow(
                        title = "Ask Darts at Double on Missed Out",
                        subtitle = "Prompts for double attempts when finishing range was missed in Turn mode (enables exact Checkout %).",
                        checked = settings.askDartsAtDoubleOnMiss,
                        onCheckedChange = { settingsRepo.setAskDartsAtDoubleOnMiss(it) }
                    )

                    HorizontalDivider(color = DartsColors.Border)

                    SettingsToggleRow(
                        title = "Haptic Keypad Feedback",
                        subtitle = "Subtle tap vibration when entering scores.",
                        checked = settings.hapticFeedback,
                        onCheckedChange = { settingsRepo.setHapticFeedback(it) }
                    )

                    HorizontalDivider(color = DartsColors.Border)

                    SettingsToggleRow(
                        title = "Keep Screen Awake in Match",
                        subtitle = "Prevents display sleep while playing.",
                        checked = settings.keepScreenOn,
                        onCheckedChange = { settingsRepo.setKeepScreenOn(it) }
                    )
                }
            }

            // About Open Source Card
            SettingsSection(title = "About BBQQ Darts") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "BBQQ Darts — Open Dart Counter v${BuildConfig.VERSION_NAME}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DartsColors.TextPrimary
                    )
                    Text(
                        text = "100% free, open-source (MIT License), zero ads, zero trackers. All matches and player statistics stay privately on your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DartsColors.TextSecondary
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(DartsColors.Surface)
            .border(1.dp, DartsColors.Border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SectionLabel(title)
        content()
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = DartsColors.TextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodyMedium, color = DartsColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF04210F),
                checkedTrackColor = DartsColors.Emerald
            )
        )
    }
}
