package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.RunSummary
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoElevated
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.formatPersianNumber
import com.example.ui.theme.toPersianDigits

@Composable
fun PauseOverlay(
    musicEnabled: Boolean,
    sfxEnabled: Boolean,
    onToggleMusic: (Boolean) -> Unit,
    onToggleSfx: (Boolean) -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IndigoVoid.copy(alpha = 0.72f)),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .widthIn(max = 420.dp),
            borderColor = TurquoisePrimary.copy(alpha = 0.55f),
            backgroundColor = IndigoCard.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "توقف بازی",
                    style = MaterialTheme.typography.displayMedium,
                    color = SaffronGold
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onToggleMusic(!musicEnabled) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(IndigoElevated)
                            .border(
                                1.2.dp,
                                if (musicEnabled) TurquoisePrimary else Color.White.copy(alpha = 0.2f),
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Icon(
                            imageVector = if (musicEnabled) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
                            contentDescription = "موسیقی",
                            tint = if (musicEnabled) TurquoisePrimary else TextSecondary
                        )
                    }
                    IconButton(
                        onClick = { onToggleSfx(!sfxEnabled) },
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(IndigoElevated)
                            .border(
                                1.2.dp,
                                if (sfxEnabled) SaffronGold else Color.White.copy(alpha = 0.2f),
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Icon(
                            imageVector = if (sfxEnabled) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff,
                            contentDescription = "جلوه‌های صوتی",
                            tint = if (sfxEnabled) SaffronGold else TextSecondary
                        )
                    }
                }

                GradientActionButton(
                    text = "ادامه بازی",
                    icon = Icons.Rounded.PlayArrow,
                    onClick = onResume,
                    colors = listOf(TurquoisePrimary, Color(0xFF00B8A9)),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "resume_button"
                )
                GradientActionButton(
                    text = "شروع مجدد",
                    icon = Icons.Rounded.Refresh,
                    onClick = onRestart,
                    colors = listOf(SaffronGold, SaffronAmber),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_restart_button"
                )
                GradientActionButton(
                    text = "منوی اصلی",
                    icon = Icons.Rounded.Home,
                    onClick = onMainMenu,
                    colors = listOf(IndigoElevated, IndigoElevated),
                    contentColor = TextPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "pause_menu_button"
                )
            }
        }
    }
}

@Composable
fun GameOverOverlay(
    summary: RunSummary,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit,
    onOpenMissions: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(IndigoVoid.copy(alpha = 0.78f)),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .fillMaxWidth(0.90f)
                .widthIn(max = 440.dp),
            borderColor = if (summary.isNewRecord) SaffronGold else SunsetCoral.copy(alpha = 0.7f),
            backgroundColor = IndigoCard.copy(alpha = 0.96f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (summary.isNewRecord) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SaffronGold
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = IndigoVoid, modifier = Modifier.size(18.dp))
                            Text("رکورد جدید ثبت شد!", style = MaterialTheme.typography.titleSmall, color = IndigoVoid)
                        }
                    }
                }

                Text(
                    text = "پایان بازی",
                    style = MaterialTheme.typography.displayMedium,
                    color = TextPrimary
                )

                // Big score readout
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "امتیاز این دور", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Text(
                        text = summary.score.formatPersianNumber(),
                        style = MaterialTheme.typography.displayLarge,
                        color = TurquoisePrimary
                    )
                    Text(
                        text = "بهترین رکورد: ${summary.bestScore.formatPersianNumber()}",
                        style = MaterialTheme.typography.titleSmall,
                        color = SaffronGold
                    )
                }

                // Stats grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SummaryStatBox("سکه", summary.coinsCollected.formatPersianNumber(), SaffronGold, Modifier.weight(1f))
                    SummaryStatBox("مسافت", "${summary.distanceMeters.toPersianDigits()} م", TurquoisePrimary, Modifier.weight(1f))
                    SummaryStatBox("پرش پیاپی", summary.maxConsecutiveJumps.toPersianDigits(), SuccessEmerald, Modifier.weight(1f))
                }

                if (summary.completedMissionsCount > 0) {
                    Surface(
                        onClick = onOpenMissions,
                        shape = RoundedCornerShape(14.dp),
                        color = SuccessEmerald.copy(alpha = 0.16f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, SuccessEmerald.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(18.dp))
                            Text(
                                text = "  ${summary.completedMissionsCount.toPersianDigits()} مأموریت یا مدال تکمیل شد! بزن برای دریافت جایزه",
                                style = MaterialTheme.typography.labelMedium,
                                color = SuccessEmerald,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                GradientActionButton(
                    text = "شروع مجدد",
                    icon = Icons.Rounded.Refresh,
                    onClick = onRestart,
                    colors = listOf(SaffronGold, SaffronAmber, SunsetCoral),
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "gameover_restart_button"
                )
                GradientActionButton(
                    text = "منوی اصلی",
                    icon = Icons.Rounded.Home,
                    onClick = onMainMenu,
                    colors = listOf(IndigoElevated, IndigoElevated),
                    contentColor = TextPrimary,
                    modifier = Modifier.fillMaxWidth(),
                    testTag = "gameover_menu_button"
                )
            }
        }
    }
}

@Composable
private fun SummaryStatBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(IndigoElevated.copy(alpha = 0.85f))
            .padding(vertical = 10.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = color)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
