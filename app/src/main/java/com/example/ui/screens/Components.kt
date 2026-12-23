package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Attractions
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.HeadGearStyle
import com.example.game.PowerUpType
import com.example.game.RunnerCharacter
import com.example.ui.theme.IndigoCard
import com.example.ui.theme.IndigoElevated
import com.example.ui.theme.IndigoOutline
import com.example.ui.theme.IndigoVoid
import com.example.ui.theme.SaffronAmber
import com.example.ui.theme.SaffronGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TurquoisePrimary
import com.example.ui.theme.formatPersianNumber

fun powerUpIcon(type: PowerUpType): ImageVector = when (type) {
    PowerUpType.SHIELD -> Icons.Rounded.Shield
    PowerUpType.JETPACK -> Icons.Rounded.FlightTakeoff
    PowerUpType.MAGNET -> Icons.Rounded.Attractions
    PowerUpType.SNEAKERS -> Icons.Rounded.DirectionsRun
    PowerUpType.SPEED_BURST -> Icons.Rounded.Bolt
}

@Composable
fun CoinPill(
    coins: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = IndigoVoid.copy(alpha = 0.78f),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, SaffronGold.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(SaffronGold, SaffronAmber))),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MonetizationOn,
                    contentDescription = "سکه طلایی",
                    tint = IndigoVoid,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = coins.formatPersianNumber(),
                style = MaterialTheme.typography.titleSmall,
                color = SaffronGold
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = IndigoOutline.copy(alpha = 0.7f),
    backgroundColor: Color = IndigoCard.copy(alpha = 0.90f),
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(backgroundColor)
            .border(1.2.dp, borderColor, RoundedCornerShape(20.dp))
    ) {
        content()
    }
}

@Composable
fun ScreenTopBar(
    title: String,
    coins: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .testTag("back_button")
                    .clip(CircleShape)
                    .background(IndigoElevated.copy(alpha = 0.85f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = "بازگشت",
                    tint = TextPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }
        CoinPill(coins = coins)
    }
}

@Composable
fun GradientActionButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    colors: List<Color> = listOf(TurquoisePrimary, Color(0xFF00B8A9)),
    contentColor: Color = IndigoVoid,
    testTag: String = "action_button"
) {
    Box(
        modifier = modifier
            .testTag(testTag)
            .height(52.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.horizontalGradient(colors))
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor
            )
        }
    }
}

/**
 * Custom stylized 2D portrait avatar matching each of the 12 3D runner characters exactly!
 */
@Composable
fun CharacterAvatarPreview(
    character: RunnerCharacter,
    size: Dp = 74.dp,
    modifier: Modifier = Modifier
) {
    val skin = Color(character.skinColorHex)
    val jacket = Color(character.jacketColorHex)
    val accent = Color(character.accentColorHex)
    val hair = Color(character.hairColorHex)

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    listOf(accent.copy(alpha = 0.35f), IndigoVoid.copy(alpha = 0.92f))
                )
            )
            .border(2.dp, accent.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            val w = this.size.width
            val h = this.size.height
            val cx = w * 0.5f

            // Cape backdrop
            if (character.hasCape) {
                val capePath = Path().apply {
                    moveTo(cx - w * 0.28f, h * 0.58f)
                    lineTo(cx + w * 0.28f, h * 0.58f)
                    lineTo(cx + w * 0.42f, h * 0.98f)
                    lineTo(cx - w * 0.42f, h * 0.98f)
                    close()
                }
                drawPath(capePath, accent.copy(alpha = 0.88f))
            }

            // Jacket / Shoulders
            drawRoundRect(
                color = jacket,
                topLeft = Offset(cx - w * 0.32f, h * 0.62f),
                size = Size(w * 0.64f, h * 0.40f),
                cornerRadius = CornerRadius(18f, 18f)
            )
            // Center stripe
            drawRect(
                color = accent,
                topLeft = Offset(cx - w * 0.06f, h * 0.64f),
                size = Size(w * 0.12f, h * 0.36f)
            )
            // Scarf
            if (character.hasScarf) {
                drawRoundRect(
                    color = accent,
                    topLeft = Offset(cx - w * 0.22f, h * 0.58f),
                    size = Size(w * 0.44f, h * 0.11f),
                    cornerRadius = CornerRadius(10f, 10f)
                )
            }

            // Head
            drawCircle(color = skin, radius = w * 0.22f, center = Offset(cx, h * 0.40f))

            // Eyes
            drawCircle(color = Color(0xFF141824), radius = w * 0.032f, center = Offset(cx - w * 0.08f, h * 0.40f))
            drawCircle(color = Color(0xFF141824), radius = w * 0.032f, center = Offset(cx + w * 0.08f, h * 0.40f))

            // Headgear match
            when (character.headGear) {
                HeadGearStyle.CAP -> {
                    drawArc(
                        color = accent,
                        startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(cx - w * 0.24f, h * 0.16f),
                        size = Size(w * 0.48f, h * 0.36f)
                    )
                    drawRect(accent, Offset(cx - w * 0.18f, h * 0.30f), Size(w * 0.46f, h * 0.06f))
                }
                HeadGearStyle.HEADBAND -> {
                    drawArc(
                        color = hair,
                        startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(cx - w * 0.23f, h * 0.16f),
                        size = Size(w * 0.46f, h * 0.34f)
                    )
                    drawRect(accent, Offset(cx - w * 0.24f, h * 0.27f), Size(w * 0.48f, h * 0.06f))
                }
                HeadGearStyle.BEANIE -> {
                    drawArc(
                        color = accent,
                        startAngle = 180f, sweepAngle = 180f, useCenter = true,
                        topLeft = Offset(cx - w * 0.25f, h * 0.12f),
                        size = Size(w * 0.50f, h * 0.42f)
                    )
                    drawCircle(SaffronGold, w * 0.06f, Offset(cx, h * 0.11f))
                }
                HeadGearStyle.HELMET -> {
                    drawCircle(jacket, w * 0.26f, Offset(cx, h * 0.38f))
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx - w * 0.18f, h * 0.31f),
                        size = Size(w * 0.36f, h * 0.14f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }
                HeadGearStyle.CROWN -> {
                    drawArc(hair, 180f, 180f, true, Offset(cx - w * 0.23f, h * 0.16f), Size(w * 0.46f, h * 0.32f))
                    val crown = Path().apply {
                        moveTo(cx - w * 0.18f, h * 0.25f)
                        lineTo(cx - w * 0.14f, h * 0.10f)
                        lineTo(cx, h * 0.20f)
                        lineTo(cx + w * 0.14f, h * 0.10f)
                        lineTo(cx + w * 0.18f, h * 0.25f)
                        close()
                    }
                    drawPath(crown, SaffronGold)
                }
                HeadGearStyle.HOOD -> {
                    drawCircle(jacket, w * 0.26f, Offset(cx, h * 0.38f))
                    drawCircle(skin, w * 0.17f, Offset(cx, h * 0.41f))
                    drawCircle(Color(0xFF141824), w * 0.028f, Offset(cx - w * 0.06f, h * 0.40f))
                    drawCircle(Color(0xFF141824), w * 0.028f, Offset(cx + w * 0.06f, h * 0.40f))
                }
                HeadGearStyle.VISOR -> {
                    drawArc(hair, 180f, 180f, true, Offset(cx - w * 0.23f, h * 0.16f), Size(w * 0.46f, h * 0.32f))
                    drawRoundRect(
                        color = accent,
                        topLeft = Offset(cx - w * 0.19f, h * 0.34f),
                        size = Size(w * 0.38f, h * 0.10f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                }
                HeadGearStyle.TURBAN_SCARF -> {
                    drawArc(accent, 180f, 180f, true, Offset(cx - w * 0.26f, h * 0.14f), Size(w * 0.52f, h * 0.36f))
                }
                HeadGearStyle.SPIKY_HAIR -> {
                    val spikes = Path().apply {
                        moveTo(cx - w * 0.22f, h * 0.32f)
                        lineTo(cx - w * 0.16f, h * 0.10f)
                        lineTo(cx - w * 0.02f, h * 0.24f)
                        lineTo(cx + w * 0.06f, h * 0.06f)
                        lineTo(cx + w * 0.16f, h * 0.22f)
                        lineTo(cx + w * 0.24f, h * 0.14f)
                        lineTo(cx + w * 0.22f, h * 0.32f)
                        close()
                    }
                    drawPath(spikes, hair)
                }
                HeadGearStyle.WINGS_BAND -> {
                    drawArc(hair, 180f, 180f, true, Offset(cx - w * 0.23f, h * 0.16f), Size(w * 0.46f, h * 0.32f))
                    val lw = Path().apply {
                        moveTo(cx - w * 0.20f, h * 0.28f)
                        lineTo(cx - w * 0.42f, h * 0.12f)
                        lineTo(cx - w * 0.26f, h * 0.36f)
                        close()
                    }
                    val rw = Path().apply {
                        moveTo(cx + w * 0.20f, h * 0.28f)
                        lineTo(cx + w * 0.42f, h * 0.12f)
                        lineTo(cx + w * 0.26f, h * 0.36f)
                        close()
                    }
                    drawPath(lw, accent)
                    drawPath(rw, accent)
                }
            }
        }
    }
}
