package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmerald,
    primaryContainer = SageContainer,
    onPrimaryContainer = OnSageContainer,
    secondary = HarvestAmber,
    onSecondary = OnAmber,
    secondaryContainer = WheatContainer,
    onSecondaryContainer = OnWheatContainer,
    tertiary = TerracottaClay,
    onTertiary = OnTerracotta,
    tertiaryContainer = SoftClayContainer,
    onTertiaryContainer = OnSoftClayContainer,
    background = LinenBackground,
    onBackground = EspressoText,
    surface = IvorySurface,
    onSurface = EspressoText,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = SlateMuted,
    outline = WarmOutline,
    outlineVariant = SubtleOutline,
    error = UrgentRed,
    onError = OnEmerald,
    errorContainer = UrgentRedBg,
    onErrorContainer = UrgentRed
)

private val DarkColors = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkOnEmerald,
    primaryContainer = DarkSageContainer,
    onPrimaryContainer = DarkOnSageContainer,
    secondary = DarkAmber,
    onSecondary = DarkOnAmber,
    secondaryContainer = DarkWheatContainer,
    onSecondaryContainer = DarkOnWheatContainer,
    tertiary = DarkTerracotta,
    onTertiary = DarkOnTerracotta,
    tertiaryContainer = DarkClayContainer,
    onTertiaryContainer = DarkOnClayContainer,
    background = PineNightBackground,
    onBackground = CreamDarkText,
    surface = PineNightSurface,
    onSurface = CreamDarkText,
    surfaceVariant = PineNightSurfaceVariant,
    onSurfaceVariant = MutedDarkText,
    outline = DarkOutline,
    outlineVariant = DarkSubtleOutline,
    error = DarkTerracotta,
    onError = DarkOnTerracotta,
    errorContainer = DarkClayContainer,
    onErrorContainer = DarkOnClayContainer
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RabbitFarmTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
