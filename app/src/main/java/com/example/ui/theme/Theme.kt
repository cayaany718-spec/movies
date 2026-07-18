package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import com.example.data.AppLanguage

private val CinematicColorScheme = darkColorScheme(
    primary = PrimaryCoral,
    secondary = PrimaryGold,
    tertiary = LightGreen,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = SurfaceVariant,
    onPrimary = OnPrimary,
    onBackground = OnBackground,
    onSurface = OnSurface,
    onSecondary = DarkBackground,
    outline = BorderColor
)

@Composable
fun MyApplicationTheme(
    appLanguage: AppLanguage = AppLanguage.ENGLISH,
    content: @Composable () -> Unit
) {
    val dynamicTypography = getTypographyForLanguage(appLanguage)
    MaterialTheme(
        colorScheme = CinematicColorScheme,
        typography = dynamicTypography,
        content = content
    )
}
