package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.text.googlefonts.Font
import com.example.R

val provider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

val fontName = GoogleFont("Inter")

val SfProFontFamily = FontFamily(
    Font(googleFont = fontName, fontProvider = provider, weight = FontWeight.Normal),
    Font(googleFont = fontName, fontProvider = provider, weight = FontWeight.Medium),
    Font(googleFont = fontName, fontProvider = provider, weight = FontWeight.SemiBold),
    Font(googleFont = fontName, fontProvider = provider, weight = FontWeight.Bold)
)

private val defaultTypography = Typography()

val Typography = Typography(
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = SfProFontFamily),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = SfProFontFamily),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = SfProFontFamily),
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = SfProFontFamily),
    headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = SfProFontFamily),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = SfProFontFamily),
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = SfProFontFamily),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = SfProFontFamily),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = SfProFontFamily),
    bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = SfProFontFamily),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = SfProFontFamily),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = SfProFontFamily),
    labelLarge = defaultTypography.labelLarge.copy(fontFamily = SfProFontFamily),
    labelMedium = defaultTypography.labelMedium.copy(fontFamily = SfProFontFamily),
    labelSmall = defaultTypography.labelSmall.copy(fontFamily = SfProFontFamily)
)
