package com.vortessence.mahjong.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.vortessence.mahjong.R

// Main font for the app (Tomorrow-Medium)
val TomorrowMedium = FontFamily(
    Font(R.font.tomorrow_medium, FontWeight.Normal),
    Font(R.font.tomorrow_medium, FontWeight.Medium),
    Font(R.font.tomorrow_medium, FontWeight.SemiBold),
    Font(R.font.tomorrow_medium, FontWeight.Bold),
)

// Exclusively for main menu heading (Tomorrow-Bold)
val TomorrowBold = FontFamily(
    Font(R.font.tomorrow_bold, FontWeight.Bold),
)

// Material's own type scale, in the device's system font
private val SystemTypography = Typography()

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 57.sp,
        lineHeight = 64.sp,
        letterSpacing = (-0.25).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 45.sp,
        lineHeight = 52.sp,
    ),
    displaySmall = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 36.sp,
        lineHeight = 44.sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 32.sp,
        lineHeight = 40.sp,
        letterSpacing = 1.5.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = 0.5.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 28.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = 0.25.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.15.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = TomorrowMedium,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    // Running text, buttons and labels in the system font, as in the rest of Android: it reads
    // better at small sizes, while Tomorrow above keeps the game's character in headings and numbers
    bodyLarge = SystemTypography.bodyLarge,
    bodyMedium = SystemTypography.bodyMedium,
    bodySmall = SystemTypography.bodySmall,
    labelLarge = SystemTypography.labelLarge,
    labelMedium = SystemTypography.labelMedium,
    labelSmall = SystemTypography.labelSmall,
)
