package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val RushColorScheme = darkColorScheme(
    primary = TurquoisePrimary,
    onPrimary = IndigoVoid,
    primaryContainer = TurquoiseContainer,
    onPrimaryContainer = TurquoisePrimary,
    secondary = SaffronGold,
    onSecondary = IndigoVoid,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = SaffronGold,
    tertiary = SunsetCoral,
    onTertiary = TextPrimary,
    tertiaryContainer = CoralContainer,
    onTertiaryContainer = SunsetCoral,
    background = IndigoVoid,
    onBackground = TextPrimary,
    surface = IndigoSurface,
    onSurface = TextPrimary,
    surfaceVariant = IndigoCard,
    onSurfaceVariant = TextSecondary,
    outline = IndigoOutline,
    error = DangerRed,
    onError = TextPrimary
)

val RushShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun EndlessRushTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = RushColorScheme,
            typography = RushTypography,
            shapes = RushShapes,
            content = content
        )
    }
}
