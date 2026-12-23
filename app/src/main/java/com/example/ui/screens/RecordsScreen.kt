package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.CharacterCatalog
import com.example.game.PlayerSaveState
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
fun RecordsScreen(
    saveState: PlayerSaveState,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF15214E), IndigoSurface, IndigoVoid))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        ScreenTopBar(
            title = "رکوردها و آمار",
            coins = saveState.coins,
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero key art banner generated for Endless Rush!
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(168.dp)
                        .clip(RoundedCornerShape(22.dp))
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = "تصویر هنری شهر فرار بی‌پایان",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(IndigoVoid.copy(alpha = 0.85f), IndigoVoid.copy(alpha = 0.2f))
                                )
                            )
                            .padding(18.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("بهترین رکورد تو", style = MaterialTheme.typography.titleSmall, color = TurquoisePrimary)
                            Text(
                                saveState.highScore.formatPersianNumber(),
                                style = MaterialTheme.typography.displayLarge,
                                color = SaffronGold
                            )
                            Text(
                                "مجموع بازی‌ها: ${saveState.totalRuns.toPersianDigits()}",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // Lifetime stats cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile("مسافت کل", "${saveState.totalDistance.formatPersianNumber()} متر", TurquoisePrimary, Modifier.weight(1f))
                    StatTile("سکه‌های کل", saveState.totalCoinsCollected.formatPersianNumber(), SaffronGold, Modifier.weight(1f))
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile("موانع ردشده", saveState.totalObstaclesDodged.formatPersianNumber(), SuccessEmerald, Modifier.weight(1f))
                    StatTile("بیشترین پرش پیاپی", saveState.maxConsecutiveJumps.toPersianDigits(), SunsetCoral, Modifier.weight(1f))
                }
            }

            item {
                Text(
                    text = "۱۰ رکورد برتر شما",
                    style = MaterialTheme.typography.titleLarge,
                    color = SaffronGold,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (saveState.scoreHistory.isEmpty()) {
                item {
                    GlassCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                "هنوز رکوردی ثبت نشده!",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                "اولین دویدن خود را شروع کن تا نامت در جدول ثبت شود.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(saveState.scoreHistory) { index, rec ->
                    val ch = CharacterCatalog.byId(rec.characterId)
                    val rankColor = when (index) {
                        0 -> SaffronGold
                        1 -> Color(0xFFD5E1FF)
                        2 -> Color(0xFFE08B5D)
                        else -> TextSecondary
                    }
                    GlassCard(
                        borderColor = if (index == 0) SaffronGold.copy(alpha = 0.7f) else IndigoElevated
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = rankColor.copy(alpha = 0.2f),
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            (index + 1).toPersianDigits(),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = rankColor
                                        )
                                    }
                                }
                                CharacterAvatarPreview(character = ch, size = 40.dp)
                                Column {
                                    Text(
                                        rec.score.formatPersianNumber(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary
                                    )
                                    Text(
                                        "${ch.nameFa} • ${rec.distanceMeters.toPersianDigits()} متر • ${rec.coinsCollected.toPersianDigits()} سکه",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                            if (index == 0) {
                                Icon(Icons.Rounded.EmojiEvents, contentDescription = "رتبه اول", tint = SaffronGold)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        borderColor = accent.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = TextSecondary)
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent)
        }
    }
}
