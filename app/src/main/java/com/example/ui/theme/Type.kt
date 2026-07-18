package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.googlefonts.Font
import androidx.compose.ui.text.googlefonts.GoogleFont
import androidx.compose.ui.unit.sp
import com.example.data.AppLanguage
import com.example.shortdrama.R

// Google Fonts Provider Setup
val fontProvider = GoogleFont.Provider(
    providerAuthority = "com.google.android.gms.fonts",
    providerPackage = "com.google.android.gms",
    certificates = R.array.com_google_android_gms_fonts_certs
)

// Helper to load a dynamic FontFamily via Google Fonts
fun getFontFamily(fontName: String): FontFamily {
    val googleFont = GoogleFont(fontName)
    return FontFamily(
        Font(googleFont = googleFont, fontProvider = fontProvider, weight = FontWeight.Normal),
        Font(googleFont = googleFont, fontProvider = fontProvider, weight = FontWeight.Medium),
        Font(googleFont = googleFont, fontProvider = fontProvider, weight = FontWeight.Bold)
    )
}

// Maps each AppLanguage to a gorgeous, cute and distinctive Google Font
fun getFontFamilyForLanguage(language: AppLanguage): FontFamily {
    return when (language) {
        AppLanguage.VIETNAMESE -> getFontFamily("Comfortaa")      // Cute rounded Viet-supporting font
        AppLanguage.ENGLISH -> getFontFamily("Fredoka")          // Playful rounded sans
        AppLanguage.CHINESE -> getFontFamily("ZCOOL KuaiLe")     // Super cute playful Chinese
        AppLanguage.SPANISH -> getFontFamily("Itim")             // Elegant rounded brush pen
        AppLanguage.FRENCH -> getFontFamily("Caveat")            // Handwritten brush pen French
        AppLanguage.JAPANESE -> getFontFamily("M PLUS Rounded 1c") // Rounded Japanese Maru Gothic
        AppLanguage.KOREAN -> getFontFamily("Gaegu")             // Cute handwritten Korean Gaegu
        AppLanguage.RUSSIAN -> getFontFamily("Pangolin")         // Lovely friendly Cyrillic font
        AppLanguage.GERMAN -> getFontFamily("Baloo 2")           // Chubby modern German
        AppLanguage.PORTUGUESE -> getFontFamily("Grandstander")  // Cute playful Portuguese
        AppLanguage.ITALIAN -> getFontFamily("Salsa")            // Organic cheerful Italian
        AppLanguage.TAGALOG -> getFontFamily("Comic Neue")       // Friendly cute Tagalog
        AppLanguage.INDONESIAN -> getFontFamily("Patrick Hand")  // Warm cute handwritten
        AppLanguage.THAI -> getFontFamily("Mali")                // Super cute rounded Thai
    }
}

// Generates the customized dynamic Typography object for the active language
fun getTypographyForLanguage(language: AppLanguage): Typography {
    val fontFamily = getFontFamilyForLanguage(language)
    return Typography(
        displayLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 57.sp, lineHeight = 64.sp),
        displayMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 45.sp, lineHeight = 52.sp),
        displaySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 36.sp, lineHeight = 44.sp),
        headlineLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 32.sp, lineHeight = 40.sp),
        headlineMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 28.sp, lineHeight = 36.sp),
        headlineSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 24.sp, lineHeight = 32.sp),
        titleLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
        titleMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 24.sp),
        titleSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        bodyLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp, letterSpacing = 0.5.sp),
        bodyMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
        bodySmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
        labelLarge = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 14.sp, lineHeight = 20.sp),
        labelMedium = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
        labelSmall = TextStyle(fontFamily = fontFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 16.sp, letterSpacing = 0.5.sp)
    )
}

// Static default typography for initial loading or fallback purposes
val Typography = getTypographyForLanguage(AppLanguage.ENGLISH)
