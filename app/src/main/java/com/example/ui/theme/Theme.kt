package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

@Immutable
data class AtelierOverlayColors(
    val sanguine: Color,
    val blueprint: Color,
    val gold: Color,
    val verdigris: Color,
    val graphite: Color,
    val paperGrid: Color,
    val lightPlane: Color,
    val midPlane: Color,
    val shadowPlane: Color,
    val paperCanvas: Color
)

val LocalAtelierOverlayColors = staticCompositionLocalOf {
    AtelierOverlayColors(
        sanguine = OverlaySanguine,
        blueprint = OverlayBlueprint,
        gold = OverlayGold,
        verdigris = OverlayVerdigris,
        graphite = OverlayCharcoal,
        paperGrid = OverlayPaperGrid,
        lightPlane = OverlayLightPlane,
        midPlane = OverlayMidPlane,
        shadowPlane = OverlayShadowPlane,
        paperCanvas = ParchmentBackground
    )
}

private val LightColorScheme = lightColorScheme(
    primary = SanguinePrimary,
    onPrimary = SanguineOnPrimary,
    primaryContainer = SanguineContainer,
    onPrimaryContainer = SanguineOnContainer,
    secondary = PrussianSecondary,
    onSecondary = PrussianOnSecondary,
    secondaryContainer = PrussianContainer,
    onSecondaryContainer = PrussianOnContainer,
    tertiary = OchreTertiary,
    onTertiary = OchreOnTertiary,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OchreOnContainer,
    background = ParchmentBackground,
    onBackground = CharcoalInk,
    surface = ParchmentBackground,
    onSurface = CharcoalInk,
    surfaceVariant = ParchmentSurface,
    onSurfaceVariant = SepiaInkMuted,
    surfaceContainerLow = ParchmentSurface,
    surfaceContainer = ParchmentSurface,
    surfaceContainerHigh = ParchmentSurfaceHigh,
    outline = ParchmentOutline,
    outlineVariant = ParchmentOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = SanguineDarkPrimary,
    onPrimary = SanguineDarkOnPrimary,
    primaryContainer = SanguineDarkContainer,
    onPrimaryContainer = SanguineDarkOnContainer,
    secondary = PrussianDarkSecondary,
    onSecondary = PrussianDarkOnSecondary,
    secondaryContainer = PrussianDarkContainer,
    onSecondaryContainer = PrussianDarkOnContainer,
    tertiary = OchreDarkTertiary,
    onTertiary = OchreDarkOnTertiary,
    tertiaryContainer = OchreDarkContainer,
    onTertiaryContainer = OchreDarkOnContainer,
    background = DarkSlateBackground,
    onBackground = ChalkWhite,
    surface = DarkSlateBackground,
    onSurface = ChalkWhite,
    surfaceVariant = DarkSlateSurface,
    onSurfaceVariant = WarmAshMuted,
    surfaceContainerLow = DarkSlateSurface,
    surfaceContainer = DarkSlateSurface,
    surfaceContainerHigh = DarkSlateSurfaceHigh,
    outline = DarkSlateOutline,
    outlineVariant = DarkSlateOutline
)

@Composable
fun LoomisAtelierTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val overlayColors = AtelierOverlayColors(
        sanguine = OverlaySanguine,
        blueprint = if (darkTheme) PrussianDarkSecondary else OverlayBlueprint,
        gold = OverlayGold,
        verdigris = OverlayVerdigris,
        graphite = if (darkTheme) ChalkWhite else OverlayCharcoal,
        paperGrid = if (darkTheme) Color(0x33C8B9A6) else OverlayPaperGrid,
        lightPlane = OverlayLightPlane,
        midPlane = OverlayMidPlane,
        shadowPlane = OverlayShadowPlane,
        paperCanvas = if (darkTheme) Color(0xFF1D1A17) else ParchmentBackground
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalAtelierOverlayColors provides overlayColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AtelierTypography,
            content = content
        )
    }
}
