package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

private val BarlowCondensedBase = FontFamily(
    Font(R.font.barlow_condensed, FontWeight.Normal),
    Font(R.font.barlow_condensed, FontWeight.Medium),
    Font(R.font.barlow_condensed, FontWeight.SemiBold),
    Font(R.font.barlow_condensed, FontWeight.Bold)
)

private val PlusJakartaSansBase = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold)
)

private val JetBrainsMonoBase = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
    Font(R.font.jetbrains_mono, FontWeight.Bold)
)

val TurfBoxTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = BarlowCondensedBase,
        fontWeight = FontWeight.Bold,
        fontSize = 60.sp,
        lineHeight = 62.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = BarlowCondensedBase,
        fontWeight = FontWeight.Bold,
        fontSize = 44.sp,
        lineHeight = 48.sp,
        letterSpacing = 0.sp
    ),
    displaySmall = TextStyle(
        fontFamily = BarlowCondensedBase,
        fontWeight = FontWeight.SemiBold,
        fontSize = 34.sp,
        lineHeight = 38.sp,
        letterSpacing = 0.25.sp
    ),
    headlineLarge = TextStyle(
        fontFamily = BarlowCondensedBase,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.5.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp
    ),
    headlineSmall = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleLarge = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp
    ),
    titleSmall = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.2.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp
    ),
    bodySmall = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 16.sp
    ),
    labelLarge = TextStyle(
        fontFamily = PlusJakartaSansBase,
        fontWeight = FontWeight.Bold,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.4.sp
    ),
    labelMedium = TextStyle(
        fontFamily = JetBrainsMonoBase,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoBase,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp
    )
)

// Playground theme fonts (variable TTFs from Google Fonts, OFL). Weight axis is honoured on API 26+.
@OptIn(ExperimentalTextApi::class)
private fun variableFont(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

val FredokaFontFamily = FontFamily(
    variableFont(R.font.fredoka, 400),
    variableFont(R.font.fredoka, 500),
    variableFont(R.font.fredoka, 600),
    variableFont(R.font.fredoka, 700)
)

val NunitoFontFamily = FontFamily(
    variableFont(R.font.nunito, 400),
    variableFont(R.font.nunito, 600),
    variableFont(R.font.nunito, 700),
    variableFont(R.font.nunito, 800)
)

/** Same sizes as TurfBoxTypography: Fredoka for display/titles/buttons, Nunito for reading text. */
val PlaygroundTypography = TurfBoxTypography.run {
    fun TextStyle.fredoka() = copy(fontFamily = FredokaFontFamily, fontWeight = FontWeight.SemiBold)
    fun TextStyle.nunito() = copy(fontFamily = NunitoFontFamily, fontWeight = if ((fontWeight?.weight ?: 400) < 700) FontWeight(700) else FontWeight(800))
    copy(
        displayLarge = displayLarge.fredoka(), displayMedium = displayMedium.fredoka(), displaySmall = displaySmall.fredoka(),
        headlineLarge = headlineLarge.fredoka(), headlineMedium = headlineMedium.fredoka(), headlineSmall = headlineSmall.fredoka(),
        titleLarge = titleLarge.fredoka(), titleMedium = titleMedium.fredoka(), titleSmall = titleSmall.fredoka(),
        labelLarge = labelLarge.fredoka(),
        bodyLarge = bodyLarge.nunito(), bodyMedium = bodyMedium.nunito(), bodySmall = bodySmall.nunito(),
        labelMedium = labelMedium.nunito(), labelSmall = labelSmall.nunito()
    )
}

// Screens hard-code these families; Playground and Pro swap in their own fonts, elsewhere unchanged.
val BarlowCondensedFontFamily: FontFamily
    @Composable get() = if (isPlayground()) FredokaFontFamily else if (isPro()) ProFontFamily else BarlowCondensedBase
val JetBrainsMonoFontFamily: FontFamily
    @Composable get() = if (isPlayground()) FredokaFontFamily else if (isPro()) ProFontFamily else JetBrainsMonoBase
val PlusJakartaSansFontFamily: FontFamily
    @Composable get() = if (isPlayground()) NunitoFontFamily else if (isPro()) ProFontFamily else PlusJakartaSansBase
