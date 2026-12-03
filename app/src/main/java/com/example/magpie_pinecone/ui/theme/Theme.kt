package com.example.magpie_pinecone.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/*
 * Theme.kt picks the colors the whole app uses.
 *
 * MagpiepineconeTheme wraps every screen and uses the theme chosen on the Appearance screen.
 * System default (the starting choice) follows the phone's light or dark setting.
 * accentColorScheme recolors the light or dark theme for the colour-blind themes.
 * customColorScheme builds the Custom theme from the entrant's chosen colour.
 */

// Light mode: the Figma colors
private val PineconeLightColorScheme = lightColorScheme(
    primary = PineconePurple,            // default Button color
    onPrimary = Color.White,             // text/icons on top of primary
    secondary = PillPurple,              // pill buttons (Edit Profile, Download CSV)
    onSecondary = Color.White,
    tertiary = ReserveGreen,             // positive actions like Reserve
    onTertiary = Color.White,
    error = DeclineRed,                  // negative actions like Decline
    onError = Color.White,
    background = Color.White,            // screen background
    surface = Color.White,
    surfaceContainer = LavenderSurface,  // bottom nav bar color
    outlineVariant = OutlineLavender     // card outlines and dividers
)

// Dark mode: used for the Dark theme, and for System default when the phone is in dark mode
private val PineconeDarkColorScheme = darkColorScheme(
    primary = PineconePurple,
    onPrimary = Color.White,
    secondary = DarkSecondary,
    onSecondary = DarkOnSecondary,
    tertiary = ReserveGreen,                  // positive actions like Reserve
    onTertiary = Color.White,
    error = DeclineRed,
    onError = Color.White,
    background = DarkBackground,
    onBackground = DarkOnBackground,
    surface = DarkBackground,
    onSurface = DarkOnBackground,
    surfaceContainer = DarkSurfaceContainer,  // bottom nav bar color in dark mode
    outlineVariant = DarkOutline
)

/**
 * The app's theme. Wrap every screen in this (MainActivity already does).
 *
 * The colors come from the theme picked on the Appearance screen. Until the entrant
 * picks one, System default is used, which follows the phone's light or dark setting.
 * Dynamic (wallpaper) colors are turned off, so the app always uses our own colors.
 *
 * @param darkTheme Whether the phone itself is in dark mode.
 */
@Composable
fun MagpiepineconeTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    // Light or dark, depending on the phone's own setting
    val phoneColorScheme = if (darkTheme) PineconeDarkColorScheme else PineconeLightColorScheme

    // Pick the colors for the theme chosen on the Appearance screen
    val colorScheme = when (AppearanceSettings.theme) {
        AppTheme.SYSTEM -> phoneColorScheme
        AppTheme.LIGHT -> PineconeLightColorScheme
        AppTheme.DARK -> PineconeDarkColorScheme
        // Colour-blind themes keep the phone's light/dark background and swap the action colors
        AppTheme.PROTANOPIA -> accentColorScheme(phoneColorScheme, ProtanPrimary, ProtanSecondary, ProtanPositive, ProtanNegative)
        AppTheme.DEUTERANOPIA -> accentColorScheme(phoneColorScheme, DeutanPrimary, DeutanSecondary, DeutanPositive, DeutanNegative)
        AppTheme.TRITANOPIA -> accentColorScheme(phoneColorScheme, TritanPrimary, TritanSecondary, TritanPositive, TritanNegative)
        AppTheme.CUSTOM -> customColorScheme(
            mainColor = Color(AppearanceSettings.customColor),
            darkBase = AppearanceSettings.customDarkBase
        )
    }

    // Keep the clock and battery icons readable: dark icons on light themes, light icons on dark themes
    val isDarkColors = colorScheme.background.luminance() < 0.5f
    val view = LocalView.current
    if (!view.isInEditMode) {   // Skip this in Android Studio previews
        SideEffect {
            val window = (view.context as Activity).window
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !isDarkColors
            insetsController.isAppearanceLightNavigationBars = !isDarkColors
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}

/**
 * Takes the light or dark theme and swaps in colour-blind friendly action colors.
 *
 * @param base The light or dark color scheme to start from.
 * @param primary Main buttons and banners.
 * @param secondary Pill buttons.
 * @param positive Positive actions like Reserve.
 * @param negative Negative actions like Decline.
 */
private fun accentColorScheme(
    base: ColorScheme,
    primary: Color,
    secondary: Color,
    positive: Color,
    negative: Color
): ColorScheme {
    return base.copy(
        primary = primary,
        onPrimary = Color.White,
        secondary = secondary,
        onSecondary = Color.White,
        tertiary = positive,
        onTertiary = Color.White,
        error = negative,
        onError = Color.White
    )
}

/**
 * Builds the Custom theme from the entrant's chosen main colour.
 *
 * @param mainColor The colour picked on the custom theme screen.
 * @param darkBase True for a dark background, false for a light one.
 */
private fun customColorScheme(
    mainColor: Color,
    darkBase: Boolean
): ColorScheme {
    val base = if (darkBase) PineconeDarkColorScheme else PineconeLightColorScheme

    // White text on dark colours and black text on light colours, so buttons stay readable
    val textOnMain = if (mainColor.luminance() < 0.5f) Color.White else Color.Black

    return base.copy(
        primary = mainColor,
        onPrimary = textOnMain,
        secondary = mainColor,
        onSecondary = textOnMain
    )
}