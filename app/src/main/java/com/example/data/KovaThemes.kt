package com.example.data

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.example.R
import com.example.ui.theme.KovaAmber
import com.example.ui.theme.KovaAmberDark
import com.example.ui.theme.KovaBone
import com.example.ui.theme.KovaBoneMuted
import com.example.ui.theme.KovaBoneSecondary
import com.example.ui.theme.KovaCream
import com.example.ui.theme.KovaCreamElevated
import com.example.ui.theme.KovaCreamHighlight
import com.example.ui.theme.KovaFontStyle
import com.example.ui.theme.KovaHairline
import com.example.ui.theme.KovaInk
import com.example.ui.theme.KovaInkMuted
import com.example.ui.theme.KovaInkSecondary
import com.example.ui.theme.KovaObsidian
import com.example.ui.theme.KovaObsidianHairline
import com.example.ui.theme.KovaObsidianHighlight
import com.example.ui.theme.KovaObsidianSurface
import com.example.ui.theme.KovaPalette

enum class ThemeType(val label: String, val filterLabel: String) {
    COLOR("Color Palette", "Color"),
    WALLPAPER("Wallpaper", "Wallpaper"),
    GIF("GIF", "GIF"),
    ANIMATED("Animated", "Animated"),
}

enum class IconPackStyle(val label: String) {
    DEFAULT("Default"),
    OUTLINE("Outline"),
    FILLED("Filled"),
    CERAMIC("Ceramic"),
    MONOCHROME("Monochrome"),
}

@Immutable
data class KovaThemeSpec(
    val id: String,
    val name: String,
    val type: ThemeType,
    val iconPack: IconPackStyle,
    val fontStyle: KovaFontStyle,
    val lightPalette: KovaPalette,
    val darkPalette: KovaPalette,
    val lightSwatchBand: Color = lightPalette.hairline,
    val darkSwatchBand: Color = darkPalette.hairline,
    @DrawableRes val wallpaperRes: Int? = null,
    val lightMotionColors: List<Color> = emptyList(),
    val darkMotionColors: List<Color> = emptyList(),
    val darkDockUsesLightIcons: Boolean = true,
) {
    fun palette(darkMode: Boolean): KovaPalette = if (darkMode) darkPalette else lightPalette
    fun swatchBand(darkMode: Boolean): Color = if (darkMode) darkSwatchBand else lightSwatchBand
    fun motionColors(darkMode: Boolean): List<Color> = if (darkMode) darkMotionColors else lightMotionColors
}

object KovaThemeCatalog {

    const val DEFAULT_THEME_ID = "default"

    val all: List<KovaThemeSpec> = listOf(
        // 0. Default (Color Palette · Native App Icons & System Typography)
        KovaThemeSpec(
            id = "default",
            name = "Default",
            type = ThemeType.COLOR,
            iconPack = IconPackStyle.DEFAULT,
            fontStyle = KovaFontStyle.DEFAULT,
            lightPalette = KovaPalette(
                canvas = Color(0xFFF6F7F9),
                canvasHighlight = Color(0xFFFFFFFF),
                ink = Color(0xFF1A1D21),
                inkSecondary = Color(0xFF4B525C),
                inkMuted = Color(0xFF7B828E),
                hairline = Color(0xFFE0E3E8),
                sheetSurface = Color(0xFFFFFFFF),
                accent = Color(0xFF3E63DD),
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = Color(0xFF121417),
                canvasHighlight = Color(0xFF1B1E23),
                ink = Color(0xFFF1F3F5),
                inkSecondary = Color(0xFFB5BCC6),
                inkMuted = Color(0xFF7D8590),
                hairline = Color(0xFF2B3038),
                sheetSurface = Color(0xFF191C21),
                accent = Color(0xFF7494FF),
                isDark = true,
            ),
            lightSwatchBand = Color(0xFFDCE3F5),
            darkSwatchBand = Color(0xFF222938),
        ),

        // 1. Linen & Sand (Color Palette · Signature Kova Minimal)
        KovaThemeSpec(
            id = "linen_sand",
            name = "Linen & Sand",
            type = ThemeType.COLOR,
            iconPack = IconPackStyle.OUTLINE,
            fontStyle = KovaFontStyle.SANS,
            lightPalette = KovaPalette(
                canvas = KovaCream,
                canvasHighlight = KovaCreamHighlight,
                ink = KovaInk,
                inkSecondary = KovaInkSecondary,
                inkMuted = KovaInkMuted,
                hairline = KovaHairline,
                sheetSurface = KovaCreamElevated,
                accent = KovaAmber,
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = KovaObsidian,
                canvasHighlight = KovaObsidianHighlight,
                ink = KovaBone,
                inkSecondary = KovaBoneSecondary,
                inkMuted = KovaBoneMuted,
                hairline = KovaObsidianHairline,
                sheetSurface = KovaObsidianSurface,
                accent = KovaAmberDark,
                isDark = true,
            ),
            lightSwatchBand = Color(0xFFDCD6C8),
            darkSwatchBand = Color(0xFF2B2822),
        ),

        // 2. Midnight Forest (Wallpaper · Real Generated Misty Pine Ridge)
        KovaThemeSpec(
            id = "midnight_forest",
            name = "Midnight Forest",
            type = ThemeType.WALLPAPER,
            iconPack = IconPackStyle.FILLED,
            fontStyle = KovaFontStyle.SANS,
            lightPalette = KovaPalette(
                canvas = Color(0xFFD4DFDF),
                canvasHighlight = Color(0xFFEAF0F0),
                ink = Color(0xFF142426),
                inkSecondary = Color(0xFF2D4547),
                inkMuted = Color(0xFF5A7173),
                hairline = Color(0xFFB3C3C4),
                sheetSurface = Color(0xFFF1F5F5),
                accent = Color(0xFF244247),
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = Color(0xFF0E191B),
                canvasHighlight = Color(0xFF16272A),
                ink = Color(0xFFE3ECEB),
                inkSecondary = Color(0xFFB2C4C3),
                inkMuted = Color(0xFF7B908F),
                hairline = Color(0xFF273B3E),
                sheetSurface = Color(0xFF162426),
                accent = Color(0xFF7DA39F),
                isDark = true,
            ),
            wallpaperRes = R.drawable.wallpaper_midnight_forest_1798256585566,
            darkDockUsesLightIcons = true,
        ),

        // 3. Soft Breeze (GIF · Looping Ambient Wave Ribbons)
        KovaThemeSpec(
            id = "soft_breeze",
            name = "Soft Breeze",
            type = ThemeType.GIF,
            iconPack = IconPackStyle.CERAMIC,
            fontStyle = KovaFontStyle.SANS,
            lightPalette = KovaPalette(
                canvas = Color(0xFFEEF4F7),
                canvasHighlight = Color(0xFFF8FBFD),
                ink = Color(0xFF18242C),
                inkSecondary = Color(0xFF425460),
                inkMuted = Color(0xFF788B98),
                hairline = Color(0xFFCDE0EA),
                sheetSurface = Color(0xFFF7FAFC),
                accent = Color(0xFF4B7D96),
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = Color(0xFF0F1820),
                canvasHighlight = Color(0xFF172430),
                ink = Color(0xFFE5EFF5),
                inkSecondary = Color(0xFFB2C5D1),
                inkMuted = Color(0xFF738998),
                hairline = Color(0xFF263847),
                sheetSurface = Color(0xFF16222C),
                accent = Color(0xFF7FB2CC),
                isDark = true,
            ),
            lightMotionColors = listOf(
                Color(0xFFD5E6F0),
                Color(0xFFE2EEF4),
                Color(0xFFC3DBE8),
            ),
            darkMotionColors = listOf(
                Color(0xFF1D3547),
                Color(0xFF152938),
                Color(0xFF294A61),
            ),
        ),

        // 4. Aurora Flow (Animated · Breathing Mesh Motion)
        KovaThemeSpec(
            id = "aurora_flow",
            name = "Aurora Flow",
            type = ThemeType.ANIMATED,
            iconPack = IconPackStyle.MONOCHROME,
            fontStyle = KovaFontStyle.MONO,
            lightPalette = KovaPalette(
                canvas = Color(0xFFF2F5F4),
                canvasHighlight = Color(0xFFF9FBFA),
                ink = Color(0xFF1C2224),
                inkSecondary = Color(0xFF495357),
                inkMuted = Color(0xFF7D898D),
                hairline = Color(0xFFD2DBD9),
                sheetSurface = Color(0xFFF7FAF9),
                accent = Color(0xFF5E8A87),
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = Color(0xFF0F1317),
                canvasHighlight = Color(0xFF171E24),
                ink = Color(0xFFE6ECEB),
                inkSecondary = Color(0xFFB1BCBC),
                inkMuted = Color(0xFF748184),
                hairline = Color(0xFF263138),
                sheetSurface = Color(0xFF161C22),
                accent = Color(0xFF7FB6B0),
                isDark = true,
            ),
            lightMotionColors = listOf(
                Color(0xFFC8E2DC),
                Color(0xFFD8DDF0),
                Color(0xFFE9E2D2),
            ),
            darkMotionColors = listOf(
                Color(0xFF1F4745),
                Color(0xFF2B2E52),
                Color(0xFF3E352A),
            ),
        ),

        // 5. Dune Horizon (Wallpaper · Real Generated Warm Desert Dunes)
        KovaThemeSpec(
            id = "dune_horizon",
            name = "Dune Horizon",
            type = ThemeType.WALLPAPER,
            iconPack = IconPackStyle.OUTLINE,
            fontStyle = KovaFontStyle.SERIF,
            lightPalette = KovaPalette(
                canvas = Color(0xFFF4EDE3),
                canvasHighlight = Color(0xFFFBF7F1),
                ink = Color(0xFF2B221A),
                inkSecondary = Color(0xFF5B4A3B),
                inkMuted = Color(0xFF8C7A69),
                hairline = Color(0xFFDFD1C1),
                sheetSurface = Color(0xFFFAF4EC),
                accent = Color(0xFF9C7654),
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = Color(0xFF18130F),
                canvasHighlight = Color(0xFF241C15),
                ink = Color(0xFFF0E6D8),
                inkSecondary = Color(0xFFC6B6A3),
                inkMuted = Color(0xFF8A7A68),
                hairline = Color(0xFF382D24),
                sheetSurface = Color(0xFF201913),
                accent = Color(0xFFCFA57D),
                isDark = true,
            ),
            wallpaperRes = R.drawable.wallpaper_dune_horizon_1798256588471,
        ),

        // 6. Sage Paper (Color Palette · Botanical Serif)
        KovaThemeSpec(
            id = "sage_paper",
            name = "Sage Paper",
            type = ThemeType.COLOR,
            iconPack = IconPackStyle.CERAMIC,
            fontStyle = KovaFontStyle.SERIF,
            lightPalette = KovaPalette(
                canvas = Color(0xFFEDF1EA),
                canvasHighlight = Color(0xFFF6F9F3),
                ink = Color(0xFF1B231B),
                inkSecondary = Color(0xFF455245),
                inkMuted = Color(0xFF798679),
                hairline = Color(0xFFCCD6C6),
                sheetSurface = Color(0xFFF4F7F1),
                accent = Color(0xFF5B7357),
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = Color(0xFF111612),
                canvasHighlight = Color(0xFF1A211B),
                ink = Color(0xFFE7EDE4),
                inkSecondary = Color(0xFFB3BEA9),
                inkMuted = Color(0xFF768274),
                hairline = Color(0xFF2B352C),
                sheetSurface = Color(0xFF171E18),
                accent = Color(0xFF93AF8C),
                isDark = true,
            ),
            lightSwatchBand = Color(0xFFD2DCC9),
            darkSwatchBand = Color(0xFF222D23),
        ),

        // 7. Pebble & Slate (Color Palette · Architectural Mono)
        KovaThemeSpec(
            id = "pebble_slate",
            name = "Pebble & Slate",
            type = ThemeType.COLOR,
            iconPack = IconPackStyle.MONOCHROME,
            fontStyle = KovaFontStyle.MONO,
            lightPalette = KovaPalette(
                canvas = Color(0xFFECEDEE),
                canvasHighlight = Color(0xFFF6F7F8),
                ink = Color(0xFF17191C),
                inkSecondary = Color(0xFF494D54),
                inkMuted = Color(0xFF7F858E),
                hairline = Color(0xFFD0D4D9),
                sheetSurface = Color(0xFFF4F5F6),
                accent = Color(0xFF4A5563),
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = Color(0xFF111316),
                canvasHighlight = Color(0xFF1A1D22),
                ink = Color(0xFFE9EBEE),
                inkSecondary = Color(0xFFB4B9C2),
                inkMuted = Color(0xFF777E88),
                hairline = Color(0xFF2C313A),
                sheetSurface = Color(0xFF171A1F),
                accent = Color(0xFF9AA6B8),
                isDark = true,
            ),
            lightSwatchBand = Color(0xFFD5D8DC),
            darkSwatchBand = Color(0xFF242830),
        ),

        // 8. Warm Mist (GIF · Slow Amber Fog Loops)
        KovaThemeSpec(
            id = "warm_mist",
            name = "Warm Mist",
            type = ThemeType.GIF,
            iconPack = IconPackStyle.OUTLINE,
            fontStyle = KovaFontStyle.SERIF,
            lightPalette = KovaPalette(
                canvas = Color(0xFFF5EFEA),
                canvasHighlight = Color(0xFFFCF8F5),
                ink = Color(0xFF241B18),
                inkSecondary = Color(0xFF5A4942),
                inkMuted = Color(0xFF8C7A72),
                hairline = Color(0xFFE1D4CB),
                sheetSurface = Color(0xFFFAF5F1),
                accent = Color(0xFF9E6E58),
                isDark = false,
            ),
            darkPalette = KovaPalette(
                canvas = Color(0xFF181210),
                canvasHighlight = Color(0xFF241B18),
                ink = Color(0xFFF0E6E0),
                inkSecondary = Color(0xFFC7B6AD),
                inkMuted = Color(0xFF8B7A72),
                hairline = Color(0xFF392D28),
                sheetSurface = Color(0xFF211916),
                accent = Color(0xFFD19E86),
                isDark = true,
            ),
            lightMotionColors = listOf(
                Color(0xFFECDAD0),
                Color(0xFFF1E6DE),
                Color(0xFFE2C9BC),
            ),
            darkMotionColors = listOf(
                Color(0xFF3D2922),
                Color(0xFF2D1F1A),
                Color(0xFF4D352B),
            ),
        ),
    )

    fun findById(id: String): KovaThemeSpec =
        all.firstOrNull { it.id == id } ?: all.first()
}
