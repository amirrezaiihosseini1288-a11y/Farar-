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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.game.CharacterCatalog
import com.example.game.PlayerSaveState
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoElevated
import com.example.ui.theme.IndigoSurface
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.SuccessEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.formatPersianNumber
import com.example.ui.theme.toPersianDigits

@Composable
fun CharactersScreen(
    saveState: PlayerSaveState,
    onBack: () -> Unit,
    onBuyOrSelect: (String) -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF0E2A3F), IndigoSurface, IndigoVoid))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopBar(
            title = "شخصیت‌ها (${saveState.unlockedCharacterIds.size.toPersianDigits()}/${CharacterCatalog.all.size.toPersianDigits()})",
            coins = saveState.coins,
            onBack = onBack
        )

        val selected = saveState.selectedCharacter
        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            borderColor = Color(selected.accentColorHex).copy(alpha = 0.8f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CharacterAvatarPreview(character = selected, size = 72.dp)
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(selected.nameFa, style = MaterialTheme.typography.headlineMedium, color = SaffronGold)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TurquoisePrimary.copy(alpha = 0.22f)
                        ) {
                            Text(
                                selected.speedFeelTagFa,
                                style = MaterialTheme.typography.labelSmall,
                                color = TurquoisePrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(selected.roleFa, style = MaterialTheme.typography.labelLarge, color = TurquoisePrimary)
                    Text(selected.bioFa, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(CharacterCatalog.all, key = { it.id }) { ch ->
                val isUnlocked = saveState.unlockedCharacterIds.contains(ch.id)
                val isSelected = saveState.selectedCharacterId == ch.id
                val canAfford = saveState.coins >= ch.price
                val accent = Color(ch.accentColorHex)

                Box(
                    modifier = Modifier
                        .testTag("char_card_${ch.id}")
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            if (isSelected) IndigoElevated else IndigoCard.copy(alpha = 0.92f)
                        )
                        .border(
                            width = if (isSelected) 2.2.dp else 1.dp,
                            color = if (isSelected) TurquoisePrimary else accent.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { onBuyOrSelect(ch.id) }
                        .padding(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(contentAlignment = Alignment.TopEnd) {
                            CharacterAvatarPreview(character = ch, size = 76.dp)
                            if (!isUnlocked) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(IndigoVoid.copy(alpha = 0.9f))
                                        .padding(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Lock,
                                        contentDescription = "قفل",
                                        tint = SaffronGold,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(IndigoVoid)
                                        .padding(2.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = "انتخاب‌شده",
                                        tint = TurquoisePrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = ch.nameFa,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = ch.roleFa,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isSelected -> TurquoisePrimary
                                isUnlocked -> SuccessEmerald.copy(alpha = 0.2f)
                                canAfford -> SaffronGold
                                else -> IndigoElevated
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 7.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!isUnlocked) {
                                    Icon(
                                        Icons.Rounded.MonetizationOn,
                                        contentDescription = null,
                                        tint = if (canAfford) IndigoVoid else TextMuted,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(" ", style = MaterialTheme.typography.labelSmall)
                                }
                                Text(
                                    text = when {
                                        isSelected -> "انتخاب‌شده"
                                        isUnlocked -> if (ch.isFree) "رایگان • انتخاب" else "انتخاب"
                                        else -> "خرید ${ch.price.formatPersianNumber()}"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = when {
                                        isSelected -> IndigoVoid
                                        isUnlocked -> SuccessEmerald
                                        canAfford -> IndigoVoid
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
