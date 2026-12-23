package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.HudSnapshot
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.formatPersianNumber
import com.example.ui.theme.toPersianDigits

@Composable
fun HudOverlay(
    hud: HudSnapshot,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        // Top minimal HUD strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Score + Best + Multiplier
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = IndigoVoid.copy(alpha = 0.72f),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, TurquoisePrimary.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = hud.score.formatPersianNumber(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            if (hud.scoreMultiplier > 1) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(SaffronGold)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "×${hud.scoreMultiplier.toPersianDigits()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = IndigoVoid
                                    )
                                }
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniHudPill(text = "${hud.distanceMeters.toPersianDigits()} متر", accent = TurquoisePrimary)
                        MiniHudPill(text = "${hud.speedKmh.toPersianDigits()} ک‌س", accent = SunsetCoral, icon = Icons.Rounded.Speed)
                    }
                }

                // Right side: Coins + Pause Button
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoinPill(coins = hud.coins)
                    IconButton(
                        onClick = onPause,
                        modifier = Modifier
                            .testTag("pause_button")
                            .clip(CircleShape)
                            .background(IndigoVoid.copy(alpha = 0.78f))
                            .border(1.2.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Pause,
                            contentDescription = "توقف بازی",
                            tint = TextPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }

            // Dynamic Banner (Power-up activated, Shield save, Rush Wave, Secret Path!)
            AnimatedVisibility(
                visible = hud.bannerMessage != null,
                enter = fadeIn() + slideInVertically { -it / 2 },
                exit = fadeOut() + slideOutVertically { -it / 2 },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (hud.bannerIsPositive) TurquoisePrimary.copy(alpha = 0.92f) else SunsetCoral.copy(alpha = 0.92f)
                ) {
                    Text(
                        text = hud.bannerMessage.orEmpty(),
                        style = MaterialTheme.typography.titleSmall,
                        color = IndigoVoid,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                    )
                }
            }

            // Active Power-up Countdown Bars
            if (hud.activePowerUps.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    hud.activePowerUps.take(3).forEach { active ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = IndigoVoid.copy(alpha = 0.78f),
                            border = androidx.compose.foundation.BorderStroke(1.2.dp, active.type.accentColor.copy(alpha = 0.8f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = powerUpIcon(active.type),
                                    contentDescription = active.type.titleFa,
                                    tint = active.type.accentColor,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${active.remainingSec.toInt().coerceAtLeast(1).toPersianDigits()} ث",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary
                                    )
                                    LinearProgressIndicator(
                                        progress = { active.fraction },
                                        color = active.type.accentColor,
                                        trackColor = Color.White.copy(alpha = 0.2f),
                                        modifier = Modifier
                                            .width(48.dp)
                                            .height(4.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subtle roof-run or secret zone badge at bottom
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (hud.consecutiveJumps >= 2) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = IndigoVoid.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, SaffronGold.copy(alpha = 0.75f))
                ) {
                    Text(
                        text = "پرش متوالی ×${hud.consecutiveJumps.toPersianDigits()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = SaffronGold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }

            if (hud.inSecretZone) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = SaffronGold.copy(alpha = 0.9f)
                ) {
                    Text(
                        text = "مسیر مخفی • سکه‌های ×۲",
                        style = MaterialTheme.typography.labelLarge,
                        color = IndigoVoid,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }
            } else if (hud.onRoof) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = IndigoVoid.copy(alpha = 0.72f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "روی سقف وسیله نقلیه!",
                        style = MaterialTheme.typography.labelMedium,
                        color = TurquoisePrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 3.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = hud.showSwipeHint,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = IndigoVoid.copy(alpha = 0.72f)
                ) {
                    Text(
                        text = "چپ/راست: تغییر مسیر  •  بالا: پرش  •  پایین: سُر خوردن",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniHudPill(
    text: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = IndigoVoid.copy(alpha = 0.68f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(13.dp))
            }
            Text(text = text, style = MaterialTheme.typography.labelSmall, color = accent)
        }
    }
}
