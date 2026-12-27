package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

enum class KovaFontStyle(val displayName: String) {
    DEFAULT("Default"),
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono"),
}

val KovaDisplayFont = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Light),
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val KovaBodyFont = FontFamily(
    Font(R.font.inter, FontWeight.Light),
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
)

val KovaSerifFont = FontFamily(
    Font(R.font.lora, FontWeight.Normal),
    Font(R.font.lora, FontWeight.Medium),
    Font(R.font.lora, FontWeight.SemiBold),
    Font(R.font.lora, FontWeight.Bold),
)

val KovaMonoFont = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Light),
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.SemiBold),
)

fun fontFamilyFor(style: KovaFontStyle): FontFamily = when (style) {
    KovaFontStyle.DEFAULT -> FontFamily.Default
    KovaFontStyle.SANS -> KovaDisplayFont
    KovaFontStyle.SERIF -> KovaSerifFont
    KovaFontStyle.MONO -> KovaMonoFont
}

fun buildKovaTypography(style: KovaFontStyle): Typography {
    val display = when (style) {
        KovaFontStyle.DEFAULT -> FontFamily.Default
        KovaFontStyle.SANS -> KovaDisplayFont
        KovaFontStyle.SERIF -> KovaSerifFont
        KovaFontStyle.MONO -> KovaMonoFont
    }
    val body = when (style) {
        KovaFontStyle.DEFAULT -> FontFamily.Default
        KovaFontStyle.SANS -> KovaBodyFont
        KovaFontStyle.SERIF -> KovaBodyFont
        KovaFontStyle.MONO -> KovaMonoFont
    }
    val clockTracking = when (style) {
        KovaFontStyle.DEFAULT -> (-1.5).sp
        KovaFontStyle.SANS -> (-2.4).sp
        KovaFontStyle.SERIF -> (-1.2).sp
        KovaFontStyle.MONO -> (-2.0).sp
    }

    return Typography(
        displayLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Normal,
            fontSize = if (style == KovaFontStyle.MONO) 60.sp else 68.sp,
            lineHeight = 72.sp,
            letterSpacing = clockTracking,
        ),
        displayMedium = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Medium,
            fontSize = 36.sp,
            lineHeight = 42.sp,
            letterSpacing = (-0.8).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Medium,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = (-0.3).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = display,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = (-0.1).sp,
        ),
        titleMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 22.sp,
            letterSpacing = 0.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            lineHeight = 23.sp,
            letterSpacing = 0.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.2.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            letterSpacing = 0.2.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 14.sp,
            letterSpacing = 1.4.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = body,
            fontWeight = FontWeight.Medium,
            fontSize = 10.sp,
            lineHeight = 12.sp,
            letterSpacing = 1.6.sp,
        ),
    )
}

val KovaTypography = buildKovaTypography(KovaFontStyle.SANS)
