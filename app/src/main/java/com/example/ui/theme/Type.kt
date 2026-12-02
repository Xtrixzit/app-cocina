package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val RawCaveatFontFamily = FontFamily(
    Font(R.font.caveat, FontWeight.Normal),
    Font(R.font.caveat, FontWeight.Bold)
)

val RawPatrickHandFontFamily = FontFamily(
    Font(R.font.patrick_hand, FontWeight.Normal)
)

val RawPlayfairDisplayFontFamily = FontFamily(
    Font(R.font.playfair_display, FontWeight.Normal),
    Font(R.font.playfair_display, FontWeight.Bold)
)

val RawPlusJakartaSansFontFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

val RawFredokaFontFamily = FontFamily(
    Font(R.font.fredoka, FontWeight.Normal),
    Font(R.font.fredoka, FontWeight.SemiBold),
    Font(R.font.fredoka, FontWeight.Bold)
)

val RawNunitoFontFamily = FontFamily(
    Font(R.font.nunito, FontWeight.Normal),
    Font(R.font.nunito, FontWeight.Medium),
    Font(R.font.nunito, FontWeight.Bold)
)

val RawBitterFontFamily = FontFamily(
    Font(R.font.bitter, FontWeight.Normal),
    Font(R.font.bitter, FontWeight.SemiBold),
    Font(R.font.bitter, FontWeight.Bold)
)

val RawWorkSansFontFamily = FontFamily(
    Font(R.font.work_sans, FontWeight.Normal),
    Font(R.font.work_sans, FontWeight.Medium),
    Font(R.font.work_sans, FontWeight.Bold)
)

val CaveatFontFamily: FontFamily
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.displayFont

val PatrickHandFontFamily: FontFamily
    @Composable
    @ReadOnlyComposable
    get() = LocalKitchenTheme.current.bodyFont

fun displayFontFor(theme: KitchenTheme): FontFamily = when (theme) {
    KitchenTheme.CLASSIC_NOTEBOOK -> RawCaveatFontFamily
    KitchenTheme.BISTRO_GOURMET -> RawPlayfairDisplayFontFamily
    KitchenTheme.PASTRY_BAKERY -> RawFredokaFontFamily
    KitchenTheme.CHEF_CHALKBOARD -> RawBitterFontFamily
}

fun bodyFontFor(theme: KitchenTheme): FontFamily = when (theme) {
    KitchenTheme.CLASSIC_NOTEBOOK -> RawPatrickHandFontFamily
    KitchenTheme.BISTRO_GOURMET -> RawPlusJakartaSansFontFamily
    KitchenTheme.PASTRY_BAKERY -> RawNunitoFontFamily
    KitchenTheme.CHEF_CHALKBOARD -> RawWorkSansFontFamily
}

@Composable
@ReadOnlyComposable
fun scaledDisplaySize(classicSp: Float): androidx.compose.ui.unit.TextUnit =
    if (LocalKitchenTheme.current.theme == KitchenTheme.CLASSIC_NOTEBOOK) {
        classicSp.sp
    } else {
        (classicSp * 0.84f).sp
    }

fun typographyFor(theme: KitchenTheme): Typography {
    val displayFont = displayFontFor(theme)
    val bodyFont = bodyFontFor(theme)
    val isCompactMetrics = theme != KitchenTheme.CLASSIC_NOTEBOOK

    return Typography(
        displayLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 36.sp else 44.sp,
            lineHeight = if (isCompactMetrics) 42.sp else 48.sp,
            letterSpacing = 0.sp
        ),
        displayMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 30.sp else 36.sp,
            lineHeight = if (isCompactMetrics) 35.sp else 40.sp,
            letterSpacing = 0.sp
        ),
        headlineLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 27.sp else 32.sp,
            lineHeight = if (isCompactMetrics) 32.sp else 36.sp
        ),
        headlineMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 24.sp else 28.sp,
            lineHeight = if (isCompactMetrics) 29.sp else 32.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 21.sp else 24.sp,
            lineHeight = if (isCompactMetrics) 26.sp else 28.sp
        ),
        titleLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 21.sp else 26.sp,
            lineHeight = if (isCompactMetrics) 26.sp else 30.sp
        ),
        titleMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 18.sp else 22.sp,
            lineHeight = if (isCompactMetrics) 23.sp else 26.sp
        ),
        titleSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 16.sp else 19.sp,
            lineHeight = if (isCompactMetrics) 21.sp else 23.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = if (isCompactMetrics) 16.sp else 18.sp,
            lineHeight = if (isCompactMetrics) 23.sp else 24.sp,
            letterSpacing = 0.15.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = if (isCompactMetrics) 14.sp else 16.sp,
            lineHeight = if (isCompactMetrics) 20.sp else 22.sp
        ),
        bodySmall = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = if (isCompactMetrics) 12.5.sp else 14.sp,
            lineHeight = if (isCompactMetrics) 17.sp else 18.sp
        ),
        labelLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 15.sp else 20.sp,
            lineHeight = if (isCompactMetrics) 20.sp else 24.sp
        ),
        labelMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 13.5.sp else 18.sp,
            lineHeight = if (isCompactMetrics) 18.sp else 22.sp
        ),
        labelSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = if (isCompactMetrics) 12.sp else 15.sp,
            lineHeight = if (isCompactMetrics) 16.sp else 18.sp
        )
    )
}

val AppTypography = typographyFor(KitchenTheme.CLASSIC_NOTEBOOK)
