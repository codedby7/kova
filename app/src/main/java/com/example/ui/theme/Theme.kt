package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class KovaPalette(
    val canvas: Color,
    val canvasHighlight: Color,
    val ink: Color,
    val inkSecondary: Color,
    val inkMuted: Color,
    val hairline: Color,
    val sheetSurface: Color,
    val accent: Color,
    val isDark: Boolean,
)

private val DefaultWarmPaperPalette = KovaPalette(
    canvas = KovaCream,
    canvasHighlight = KovaCreamHighlight,
    ink = KovaInk,
    inkSecondary = KovaInkSecondary,
    inkMuted = KovaInkMuted,
    hairline = KovaHairline,
    sheetSurface = KovaCreamElevated,
    accent = KovaAmber,
    isDark = false,
)

private val DefaultObsidianPalette = KovaPalette(
    canvas = KovaObsidian,
    canvasHighlight = KovaObsidianHighlight,
    ink = KovaBone,
    inkSecondary = KovaBoneSecondary,
    inkMuted = KovaBoneMuted,
    hairline = KovaObsidianHairline,
    sheetSurface = KovaObsidianSurface,
    accent = KovaAmberDark,
    isDark = true,
)

val LocalKovaPalette = staticCompositionLocalOf { DefaultWarmPaperPalette }
val LocalKovaUseDefaultIcons = staticCompositionLocalOf { false }

private val KovaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun KovaTheme(
    palette: KovaPalette = DefaultWarmPaperPalette,
    fontStyle: KovaFontStyle = KovaFontStyle.SANS,
    useDefaultIcons: Boolean = false,
    content: @Composable () -> Unit,
) {
    val typography = remember(fontStyle) { buildKovaTypography(fontStyle) }
    val colorScheme = remember(palette) {
        if (palette.isDark) {
            darkColorScheme(
                primary = palette.ink,
                onPrimary = palette.canvas,
                secondary = palette.accent,
                onSecondary = palette.canvas,
                background = palette.canvas,
                onBackground = palette.ink,
                surface = palette.sheetSurface,
                onSurface = palette.ink,
                surfaceVariant = palette.canvasHighlight,
                onSurfaceVariant = palette.inkSecondary,
                outline = palette.hairline,
                outlineVariant = palette.hairline,
            )
        } else {
            lightColorScheme(
                primary = palette.ink,
                onPrimary = palette.canvasHighlight,
                secondary = palette.accent,
                onSecondary = palette.canvasHighlight,
                background = palette.canvas,
                onBackground = palette.ink,
                surface = palette.sheetSurface,
                onSurface = palette.ink,
                surfaceVariant = palette.canvasHighlight,
                onSurfaceVariant = palette.inkSecondary,
                outline = palette.hairline,
                outlineVariant = palette.hairline,
            )
        }
    }

    CompositionLocalProvider(
        LocalKovaPalette provides palette,
        LocalKovaUseDefaultIcons provides useDefaultIcons,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = KovaShapes,
            content = content,
        )
    }
}

@Composable
fun KovaTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit,
) {
    KovaTheme(
        palette = if (darkTheme) DefaultObsidianPalette else DefaultWarmPaperPalette,
        fontStyle = KovaFontStyle.SANS,
        content = content,
    )
}

object KovaTokens {
    val palette: KovaPalette
        @Composable
        get() = LocalKovaPalette.current
}
