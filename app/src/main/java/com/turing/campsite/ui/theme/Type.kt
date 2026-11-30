package com.turing.campsite.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.turing.campsite.R

// Both files are variable fonts, so each weight sets the wght axis
private fun font(res: Int, weight: Int) =
    Font(res, FontWeight(weight), variationSettings = FontVariation.Settings(FontVariation.weight(weight)))

/** Body font used for all regular text in the app. */
val Inter = FontFamily(font(R.font.inter, 400), font(R.font.inter, 500), font(R.font.inter, 600), font(R.font.inter, 700))

/** Heading font used for page and card titles. */
val Fraunces = FontFamily(font(R.font.fraunces, 400), font(R.font.fraunces, 600), font(R.font.fraunces, 700))

private val Default = Typography()

/**
 * Material 3 typography used by [TuringTheme].
 *
 * Display, headline and titleLarge use Fraunces; everything else uses Inter.
 */
val Typography = Typography(
    displayLarge = Default.displayLarge.copy(fontFamily = Fraunces),
    displayMedium = Default.displayMedium.copy(fontFamily = Fraunces),
    displaySmall = Default.displaySmall.copy(fontFamily = Fraunces),
    headlineLarge = Default.headlineLarge.copy(fontFamily = Fraunces),
    headlineMedium = Default.headlineMedium.copy(fontFamily = Fraunces),
    headlineSmall = Default.headlineSmall.copy(fontFamily = Fraunces),
    titleLarge = Default.titleLarge.copy(fontFamily = Fraunces),
    titleMedium = Default.titleMedium.copy(fontFamily = Inter),
    titleSmall = Default.titleSmall.copy(fontFamily = Inter),
    bodyLarge = TextStyle(
        fontFamily = Inter,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.5.sp
    ),
    bodyMedium = Default.bodyMedium.copy(fontFamily = Inter),
    bodySmall = Default.bodySmall.copy(fontFamily = Inter),
    labelLarge = Default.labelLarge.copy(fontFamily = Inter),
    labelMedium = Default.labelMedium.copy(fontFamily = Inter),
    labelSmall = Default.labelSmall.copy(fontFamily = Inter)
)
