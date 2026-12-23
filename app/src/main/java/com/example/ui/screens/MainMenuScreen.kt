package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AppScreen
import com.example.game.PlayerSaveState
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.formatPersianNumber

@Composable
fun MainMenuOverlay(
    saveState: PlayerSaveState,
    onPlayClick: () -> Unit,
    onNavigate: (AppScreen) -> Unit,
    modifier: Modifier = Modifier
) {
    val claimableCount = saveState.missions.count { it.isComplete && !it.claimed } +
        saveState.achievements.count { it.unlocked && !it.claimed }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        IndigoVoid.copy(alpha = 0.62f),
                        Color.Transparent,
                        Color.Transparent,
                        IndigoVoid.copy(alpha = 0.85f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: Coins, Best Score, Settings
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CoinPill(coins = saveState.coins)
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = IndigoVoid.copy(alpha = 0.78f),
                        border = androidx.compose.foundation.BorderStroke(1.2.dp, TurquoisePrimary.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "بهترین رکورد",
                                tint = TurquoisePrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = saveState.highScore.formatPersianNumber(),
                                style = MaterialTheme.typography.titleSmall,
                                color = TurquoisePrimary
                            )
                        }
                    }
                }

                IconButton(
                    onClick = { onNavigate(AppScreen.SETTINGS) },
                    modifier = Modifier
                        .testTag("settings_button")
                        .clip(CircleShape)
                        .background(IndigoVoid.copy(alpha = 0.78f))
                        .border(1.2.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "تنظیمات",
                        tint = TextPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // Title block floating cleanly above the live 3D character!
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 6.dp)
            ) {
                Text(
                    text = "فرار بی‌پایان",
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 52.sp),
                    color = SaffronGold,
                    textAlign = TextAlign.Center
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = IndigoVoid.copy(alpha = 0.62f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, TurquoisePrimary.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "ENDLESS RUSH  •  سرعت و رکوردشکنی",
                        style = MaterialTheme.typography.labelMedium,
                        color = TurquoisePrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }
            }

            // Open middle window so the live 3D hero character shines clearly!
            Spacer(modifier = Modifier.weight(1f))

            // Active character mini pill + Hero Play Button + Bottom Dock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    onClick = { onNavigate(AppScreen.CHARACTERS) },
                    shape = RoundedCornerShape(50),
                    color = IndigoVoid.copy(alpha = 0.78f),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, Color(saveState.selectedCharacter.accentColorHex).copy(alpha = 0.75f))
                ) {
                    Row(
                        modifier = Modifier.padding(start = 6.dp, end = 14.dp, top = 5.dp, bottom = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CharacterAvatarPreview(character = saveState.selectedCharacter, size = 34.dp)
                        Text(
                            text = "${saveState.selectedCharacter.nameFa} • ${saveState.selectedCharacter.roleFa}",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }

                // Giant glowing Play CTA
                Box(
                    modifier = Modifier
                        .testTag("play_button")
                        .fillMaxWidth(0.86f)
                        .height(64.dp)
                        .shadow(18.dp, RoundedCornerShape(26.dp), ambientColor = SaffronGold, spotColor = SunsetCoral)
                        .clip(RoundedCornerShape(26.dp))
                        .background(
                            Brush.horizontalGradient(listOf(SaffronGold, SaffronAmber, SunsetCoral))
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.45f), RoundedCornerShape(26.dp))
                        .clickable(onClick = onPlayClick),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "شروع بازی",
                            tint = IndigoVoid,
                            modifier = Modifier.size(34.dp)
                        )
                        Text(
                            text = "شروع بازی",
                            style = MaterialTheme.typography.headlineLarge,
                            color = IndigoVoid
                        )
                    }
                }

                // Bottom navigation dock
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = IndigoVoid.copy(alpha = 0.86f),
                    border = androidx.compose.foundation.BorderStroke(1.2.dp, TurquoisePrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MenuDockItem(
                            icon = Icons.Rounded.Storefront,
                            label = "فروشگاه",
                            accent = SaffronGold,
                            testTag = "nav_shop",
                            onClick = { onNavigate(AppScreen.SHOP) }
                        )
                        MenuDockItem(
                            icon = Icons.Rounded.Face,
                            label = "شخصیت‌ها",
                            accent = TurquoisePrimary,
                            testTag = "nav_characters",
                            onClick = { onNavigate(AppScreen.CHARACTERS) }
                        )
                        MenuDockItem(
                            icon = Icons.Rounded.Assignment,
                            label = "مأموریت‌ها",
                            accent = SunsetCoral,
                            badgeCount = claimableCount,
                            testTag = "nav_missions",
                            onClick = { onNavigate(AppScreen.MISSIONS) }
                        )
                        MenuDockItem(
                            icon = Icons.Rounded.EmojiEvents,
                            label = "رکوردها",
                            accent = Color(0xFFC084FC),
                            testTag = "nav_records",
                            onClick = { onNavigate(AppScreen.RECORDS) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MenuDockItem(
    icon: ImageVector,
    label: String,
    accent: Color,
    testTag: String,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.2.dp, accent.copy(alpha = 0.55f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }
            if (badgeCount > 0) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(SunsetCoral)
                        .border(1.5.dp, IndigoVoid, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (badgeCount > 9) "+" else badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontSize = 10.sp
                    )
                }
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary
        )
    }
}
