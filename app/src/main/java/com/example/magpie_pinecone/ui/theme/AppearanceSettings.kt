package com.example.magpie_pinecone.ui.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb

/*
 * AppearanceSettings.kt keeps track of which theme the app uses and saves it on the phone.
 *
 * AppTheme lists every option on the Appearance screen.
 * AppearanceSettings remembers the chosen theme while the app runs, and saves it with
 * SharedPreferences so it is still chosen after the app is closed.
 */

/**
 * Every theme the entrant can pick on the Appearance screen.
 *
 * @property title Name shown on the Appearance screen.
 * @property description Short line shown under the name.
 */
enum class AppTheme(
    val title: String,
    val description: String
) {
    SYSTEM("System default", "Follows your phone's light or dark setting"),
    LIGHT("Light", "Always use the light theme"),
    DARK("Dark", "Always use the dark theme"),
    PROTANOPIA("Protanopia", "Colour-blind friendly: red-weak vision"),
    DEUTERANOPIA("Deuteranopia", "Colour-blind friendly: green-weak vision"),
    TRITANOPIA("Tritanopia", "Colour-blind friendly: blue-yellow vision"),
    CUSTOM("Custom", "Pick your own main colour")
}

// The custom theme starts as our normal purple until the entrant picks a colour
private val DEFAULT_CUSTOM_COLOR = PineconePurple.toArgb()

/**
 * Holds the chosen theme for the whole app.
 * Because these values use mutableStateOf, every screen redraws as soon as they change.
 */
object AppearanceSettings {

    // Names used to save the values on the phone
    private const val PREFS_NAME = "appearance_settings"
    private const val KEY_THEME = "theme"
    private const val KEY_CUSTOM_COLOR = "custom_color"
    private const val KEY_CUSTOM_DARK = "custom_dark_base"

    // The chosen theme (System default until the entrant changes it)
    var theme by mutableStateOf(AppTheme.SYSTEM)
        private set

    // Custom theme: the main colour (stored as a number) and whether it has a dark background
    var customColor by mutableIntStateOf(DEFAULT_CUSTOM_COLOR)
        private set
    var customDarkBase by mutableStateOf(false)
        private set

    /**
     * Loads the saved choice. MainActivity calls this once when the app starts.
     */
    fun load(context: Context) {
        val prefs = getPrefs(context)

        val savedName = prefs.getString(KEY_THEME, AppTheme.SYSTEM.name)
        // If nothing was saved (or the name is unknown), use System default
        theme = AppTheme.entries.find { it.name == savedName } ?: AppTheme.SYSTEM

        customColor = prefs.getInt(KEY_CUSTOM_COLOR, DEFAULT_CUSTOM_COLOR)
        customDarkBase = prefs.getBoolean(KEY_CUSTOM_DARK, false)
    }

    /**
     * Switches to [newTheme] and saves it.
     */
    fun selectTheme(context: Context, newTheme: AppTheme) {
        theme = newTheme
        getPrefs(context).edit()
            .putString(KEY_THEME, newTheme.name)
            .apply()
    }

    /**
     * Saves the entrant's custom colours and switches to the Custom theme.
     *
     * @param color The main colour (from Color.toArgb()).
     * @param darkBase True for a dark background, false for a light one.
     */
    fun saveCustomTheme(context: Context, color: Int, darkBase: Boolean) {
        customColor = color
        customDarkBase = darkBase
        theme = AppTheme.CUSTOM

        getPrefs(context).edit()
            .putInt(KEY_CUSTOM_COLOR, color)
            .putBoolean(KEY_CUSTOM_DARK, darkBase)
            .putString(KEY_THEME, AppTheme.CUSTOM.name)
            .apply()
    }

    // The small file on the phone where these settings are kept
    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }
}