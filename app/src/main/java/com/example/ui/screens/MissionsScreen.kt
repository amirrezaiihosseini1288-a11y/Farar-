package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.game.MissionPeriod
import com.example.game.PlayerSaveState
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoElevated
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.SunsetCoral
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.formatPersianNumber
import com.example.ui.theme.toPersianDigits

@Composable
fun MissionsScreen(
    saveState: PlayerSaveState,
    onBack: () -> Unit,
    onClaimMission: (String) -> Unit,
    onClaimAchievement: (String) -> Unit
) {
    BackHandler { onBack() }
    var selectedTab by remember { mutableIntStateOf(0) } // 0=Daily, 1=Weekly, 2=Achievements

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF281942), IndigoSurface, IndigoVoid))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopBar(
            title = "مأموریت‌ها و مدال‌ها",
            coins = saveState.coins,
            onBack = onBack
        )

        // Clean segmented tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(IndigoElevated.copy(alpha = 0.7f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("روزانه", "هفتگی", "مدال‌ها").forEachIndexed { idx, label ->
                val active = selectedTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) TurquoisePrimary else Color.Transparent)
                        .clickable { selectedTab = idx }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (active) IndigoVoid else TextSecondary
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (selectedTab == 0 || selectedTab == 1) {
                val period = if (selectedTab == 0) MissionPeriod.DAILY else MissionPeriod.WEEKLY
                val list = saveState.missions.filter { it.period == period }
                items(list, key = { it.id }) { m ->
                    val border = when {
                        m.claimed -> IndigoElevated
                        m.isComplete -> SuccessEmerald
                        m.isHard -> SunsetCoral
                        else -> TurquoisePrimary.copy(alpha = 0.4f)
                    }
                    GlassCard(borderColor = border) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (m.isHard) {
                                        Icon(
                                            Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "چالش سخت",
                                            tint = SunsetCoral,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(m.titleFa, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = SaffronGold.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.MonetizationOn, contentDescription = null, tint = SaffronGold, modifier = Modifier.size(14.dp))
                                        Text(m.rewardCoins.formatPersianNumber(), style = MaterialTheme.typography.labelMedium, color = SaffronGold)
                                    }
                                }
                            }

                            Text(m.descFa, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LinearProgressIndicator(
                                    progress = { m.progressFraction },
                                    color = if (m.isComplete) SuccessEmerald else if (m.isHard) SunsetCoral else TurquoisePrimary,
                                    trackColor = IndigoElevated,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                )
                                Text(
                                    text = "${m.progress.toPersianDigits()}/${m.target.toPersianDigits()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary
                                )
                            }

                            if (m.isComplete && !m.claimed) {
                                GradientActionButton(
                                    text = "دریافت جایزه (${m.rewardCoins.formatPersianNumber()} سکه)",
                                    onClick = { onClaimMission(m.id) },
                                    colors = listOf(SuccessEmerald, Color(0xFF10B981)),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else if (m.claimed) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                                    Text("جایزه دریافت شد", style = MaterialTheme.typography.labelMedium, color = SuccessEmerald)
                                }
                            }
                        }
                    }
                }
            } else {
                items(saveState.achievements, key = { it.id }) { ach ->
                    val badgeColor = Color(ach.badgeColorHex)
                    GlassCard(
                        borderColor = if (ach.unlocked) badgeColor else IndigoElevated,
                        backgroundColor = if (ach.unlocked) IndigoCard else IndigoCard.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(if (ach.unlocked) badgeColor.copy(alpha = 0.25f) else IndigoElevated)
                                    .border(2.dp, if (ach.unlocked) badgeColor else TextMuted.copy(alpha = 0.4f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = ach.titleFa,
                                    tint = if (ach.unlocked) badgeColor else TextMuted,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(ach.titleFa, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(ach.descFa, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text(
                                    text = "جایزه: ${ach.rewardCoins.formatPersianNumber()} سکه",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SaffronGold
                                )
                            }

                            if (ach.unlocked && !ach.claimed) {
                                Surface(
                                    onClick = { onClaimAchievement(ach.id) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = SuccessEmerald
                                ) {
                                    Text(
                                        "دریافت",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IndigoVoid,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            } else if (ach.claimed) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = "دریافت شد", tint = SuccessEmerald)
                            }
                        }
                    }
                }
            }
        }
    }
}
