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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.game.CharacterCatalog
import com.example.game.PlayerSaveState
import com.example.game.PowerUpType
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoElevated
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.formatPersianNumber
import com.example.ui.theme.toPersianDigits

@Composable
fun ShopScreen(
    saveState: PlayerSaveState,
    onBack: () -> Unit,
    onUpgradePowerUp: (PowerUpType) -> Unit,
    onBuyOrSelectCharacter: (String) -> Unit,
    onOpenAllCharacters: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF141E46), IndigoSurface, IndigoVoid))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopBar(
            title = "فروشگاه",
            coins = saveState.coins,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "ارتقای قدرت‌های ویژه",
                        style = MaterialTheme.typography.titleLarge,
                        color = TurquoisePrimary
                    )
                    Text(
                        text = "حداکثر سطح ۵",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }
            }

            items(PowerUpType.entries) { power ->
                val level = saveState.powerUpLevel(power)
                val isMax = level >= 5
                val cost = power.upgradeCostForLevel(level)
                val canAfford = saveState.coins >= cost
                val duration = power.durationForLevel(level)

                GlassCard(
                    borderColor = power.accentColor.copy(alpha = 0.5f),
                    backgroundColor = IndigoCard.copy(alpha = 0.92f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(power.accentColor.copy(alpha = 0.2f))
                                        .border(1.4.dp, power.accentColor, RoundedCornerShape(14.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = powerUpIcon(power),
                                        contentDescription = power.titleFa,
                                        tint = power.accentColor,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = power.titleFa,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = power.shortDescFa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "مدت فعال: ${String.format(java.util.Locale.US, "%.1f", duration).toPersianDigits()} ثانیه",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = power.accentColor
                                    )
                                }
                            }
                        }

                        // Level pips + upgrade button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                for (i in 1..5) {
                                    Box(
                                        modifier = Modifier
                                            .width(26.dp)
                                            .height(8.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (i <= level) power.accentColor else IndigoElevated
                                            )
                                    )
                                }
                            }

                            if (isMax) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SuccessEmerald.copy(alpha = 0.2f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessEmerald, modifier = Modifier.size(16.dp))
                                        Text("حداکثر سطح", style = MaterialTheme.typography.labelLarge, color = SuccessEmerald)
                                    }
                                }
                            } else {
                                Surface(
                                    onClick = { onUpgradePowerUp(power) },
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (canAfford) SaffronGold else IndigoElevated,
                                    modifier = Modifier.testTag("upgrade_${power.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.ArrowUpward,
                                            contentDescription = "ارتقا",
                                            tint = if (canAfford) IndigoVoid else TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = "ارتقا (${cost.formatPersianNumber()})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (canAfford) IndigoVoid else TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "شخصیت‌های پیشنهادی",
                        style = MaterialTheme.typography.titleLarge,
                        color = SaffronGold
                    )
                    Text(
                        text = "مشاهده همه (${CharacterCatalog.all.size.toPersianDigits()})",
                        style = MaterialTheme.typography.labelLarge,
                        color = TurquoisePrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onOpenAllCharacters)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 18.dp)
                ) {
                    items(CharacterCatalog.all.filter { !it.isFree }.take(6)) { ch ->
                        val unlocked = saveState.unlockedCharacterIds.contains(ch.id)
                        val selected = saveState.selectedCharacterId == ch.id
                        GlassCard(
                            modifier = Modifier
                                .width(150.dp)
                                .clickable { onBuyOrSelectCharacter(ch.id) },
                            borderColor = if (selected) TurquoisePrimary else Color(ch.accentColorHex).copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CharacterAvatarPreview(character = ch, size = 64.dp)
                                Text(ch.nameFa, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = when {
                                        selected -> TurquoisePrimary
                                        unlocked -> SuccessEmerald.copy(alpha = 0.25f)
                                        saveState.coins >= ch.price -> SaffronGold
                                        else -> IndigoElevated
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (!unlocked) {
                                            Icon(
                                                Icons.Rounded.MonetizationOn,
                                                contentDescription = null,
                                                tint = if (saveState.coins >= ch.price) IndigoVoid else TextMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = when {
                                                selected -> "فعال"
                                                unlocked -> "انتخاب"
                                                else -> ch.price.formatPersianNumber()
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = when {
                                                selected -> IndigoVoid
                                                unlocked -> SuccessEmerald
                                                saveState.coins >= ch.price -> IndigoVoid
                                                else -> TextMuted
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
