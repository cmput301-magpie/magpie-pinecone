package com.example.magpie_pinecone.frontend.entrantScreens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.ui.components.PillButton
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.AppTheme
import com.example.magpie_pinecone.ui.theme.DarkBackground
import com.example.magpie_pinecone.ui.theme.DarkOnBackground
import com.example.magpie_pinecone.ui.theme.DarkPrimary
import com.example.magpie_pinecone.ui.theme.DeutanNegative
import com.example.magpie_pinecone.ui.theme.DeutanPrimary
import com.example.magpie_pinecone.ui.theme.DeutanSecondary
import com.example.magpie_pinecone.ui.theme.LavenderSurface
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import com.example.magpie_pinecone.ui.theme.PineconePurple
import com.example.magpie_pinecone.ui.theme.ProtanNegative
import com.example.magpie_pinecone.ui.theme.ProtanPrimary
import com.example.magpie_pinecone.ui.theme.ProtanSecondary
import com.example.magpie_pinecone.ui.theme.TritanNegative
import com.example.magpie_pinecone.ui.theme.TritanPositive
import com.example.magpie_pinecone.ui.theme.TritanPrimary

/*
 * AppearanceScreen.kt contains all relevant functions for displaying the entrant's appearance (theme) settings.
 *
 * Composable Functions:
 * AppearanceScreen displays every theme option and the custom theme editor.
 * ThemeSectionLabel displays a small gray heading above a group of themes.
 * ThemeGroupCard displays a rounded card holding a group of theme options.
 * ThemeOptionRow displays one theme with a radio button, its name, description and colour dots.
 * ColorDots displays small circles previewing a theme's colours.
 * CustomThemeEditor lets the entrant pick a main colour and a light or dark background.
 * CustomThemePreview displays a small live preview of the custom theme.
 * ColorSwatch displays one colour circle the entrant can tap in the custom editor.
 * ShowAppearanceScreenPreview displays a preview of AppearanceScreen for reference.
 */

// Colours the entrant can pick from for the Custom theme
private val CustomSwatches = listOf(
    Color(0xFF6155F5),   // Pinecone purple
    Color(0xFF1E88E5),   // Ocean blue
    Color(0xFF00897B),   // Teal
    Color(0xFF2E7D32),   // Forest green
    Color(0xFFF57C00),   // Sunset orange
    Color(0xFFC62828),   // Red
    Color(0xFFD81B60),   // Pink
    Color(0xFF6D4C41),   // Brown
    Color(0xFF455A64),   // Slate
    Color(0xFFF9A825)    // Gold
)

/**
 * Lets the entrant choose how the app looks: System default, Light, Dark,
 * three colour-blind friendly themes, or their own custom colour.
 * Picking an option applies it right away.
 *
 * @param currentTheme The theme that is in use now.
 * @param customColor The saved custom main colour (from Color.toArgb()).
 * @param customDarkBase Whether the saved custom theme has a dark background.
 * @param onSelectTheme Called when the entrant picks a theme.
 * @param onSaveCustomTheme Called with the new custom colour and background when the entrant saves.
 * @param onBack Returns to the previous screen.
 */
@Composable
fun AppearanceScreen(
    currentTheme: AppTheme,
    customColor: Int,
    customDarkBase: Boolean,
    onSelectTheme: (AppTheme) -> Unit,
    onSaveCustomTheme: (color: Int, darkBase: Boolean) -> Unit,
    onBack: () -> Unit
) {
    // Whether the custom colour editor is open
    var showCustomEditor by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp
            )
    ) {
        PineconeTopBar(
            title = "Appearance",
            onBack = onBack
        )

        // Everything under the title scrolls, so the editor fits on small phones
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeSectionLabel(text = "Standard")
            ThemeGroupCard(
                themes = listOf(AppTheme.SYSTEM, AppTheme.LIGHT, AppTheme.DARK),
                currentTheme = currentTheme,
                customColor = customColor,
                onSelectTheme = onSelectTheme
            )

            ThemeSectionLabel(text = "Colour-blind friendly")
            ThemeGroupCard(
                themes = listOf(AppTheme.PROTANOPIA, AppTheme.DEUTERANOPIA, AppTheme.TRITANOPIA),
                currentTheme = currentTheme,
                customColor = customColor,
                onSelectTheme = onSelectTheme
            )

            ThemeSectionLabel(text = "Custom")
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                ThemeOptionRow(
                    theme = AppTheme.CUSTOM,
                    selected = currentTheme == AppTheme.CUSTOM,
                    previewColors = previewColorsFor(AppTheme.CUSTOM, customColor),
                    onClick = { onSelectTheme(AppTheme.CUSTOM) }
                )

                // Opens or closes the colour editor
                TextButton(
                    onClick = { showCustomEditor = !showCustomEditor },
                    modifier = Modifier.padding(start = 8.dp, bottom = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Palette,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (showCustomEditor) "Hide editor" else "Edit colours")
                }
            }

            if (showCustomEditor) {
                CustomThemeEditor(
                    startColor = customColor,
                    startDarkBase = customDarkBase,
                    onSave = { color, darkBase ->
                        onSaveCustomTheme(color, darkBase)
                        showCustomEditor = false
                    },
                    onCancel = { showCustomEditor = false }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

/**
 * Small gray heading above a group of themes.
 */
@Composable
private fun ThemeSectionLabel(
    text: String
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, start = 4.dp)
    )
}

/**
 * One rounded card holding a group of theme options, with a thin line between rows.
 */
@Composable
private fun ThemeGroupCard(
    themes: List<AppTheme>,
    currentTheme: AppTheme,
    customColor: Int,
    onSelectTheme: (AppTheme) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        themes.forEachIndexed { index, theme ->
            // A thin line between rows, but not above the first one
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant
                )
            }

            ThemeOptionRow(
                theme = theme,
                selected = currentTheme == theme,
                previewColors = previewColorsFor(theme, customColor),
                onClick = { onSelectTheme(theme) }
            )
        }
    }
}

/**
 * One theme option: radio button, name and description, and colour dots on the right.
 * The whole row can be tapped.
 */
@Composable
private fun ThemeOptionRow(
    theme: AppTheme,
    selected: Boolean,
    previewColors: List<Color>,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // onClick = null because the whole row already handles the tap
        RadioButton(
            selected = selected,
            onClick = null
        )

        Spacer(modifier = Modifier.width(12.dp))

        // weight(1f) makes the text take the empty space, pushing the dots to the right
        Column(
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = theme.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = theme.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        ColorDots(colors = previewColors)
    }
}

/**
 * A row of small circles showing a theme's main colours.
 * Each circle has a thin outline so white and black still show up.
 */
@Composable
private fun ColorDots(
    colors: List<Color>
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (color in colors) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(color)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            )
        }
    }
}

/**
 * Lets the entrant pick a main colour and a light or dark background, with a live preview.
 * Nothing changes in the app until Save is pressed.
 *
 * @param startColor The saved custom colour, so the editor starts on it.
 * @param startDarkBase The saved background choice.
 * @param onSave Called with the picked colour and background.
 * @param onCancel Closes the editor without saving.
 */
@Composable
private fun CustomThemeEditor(
    startColor: Int,
    startDarkBase: Boolean,
    onSave: (color: Int, darkBase: Boolean) -> Unit,
    onCancel: () -> Unit
) {
    // What the entrant has picked so far (only saved when they press Save)
    var pickedColor by remember { mutableStateOf(Color(startColor)) }
    var darkBase by remember { mutableStateOf(startDarkBase) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Live preview",
                style = MaterialTheme.typography.titleSmall
            )
            CustomThemePreview(
                mainColor = pickedColor,
                darkBase = darkBase
            )

            Text(
                text = "Main colour",
                style = MaterialTheme.typography.titleSmall
            )
            // Two rows of five colours
            for (rowOfColors in CustomSwatches.chunked(5)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (swatch in rowOfColors) {
                        ColorSwatch(
                            color = swatch,
                            selected = swatch == pickedColor,
                            onClick = { pickedColor = swatch }
                        )
                    }
                }
            }

            Text(
                text = "Background",
                style = MaterialTheme.typography.titleSmall
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = !darkBase,
                    onClick = { darkBase = false },
                    label = { Text("Light") }
                )
                FilterChip(
                    selected = darkBase,
                    onClick = { darkBase = true },
                    label = { Text("Dark") }
                )
            }

            // Cancel on the left of Save, both on the right side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onCancel) {
                    Text("Cancel")
                }
                Spacer(modifier = Modifier.width(8.dp))
                PillButton(
                    text = "Save Custom Theme",
                    onClick = { onSave(pickedColor.toArgb(), darkBase) },
                    icon = Icons.Filled.Check
                )
            }
        }
    }
}

/**
 * Small box showing what the custom theme will look like:
 * the picked background with a button in the picked colour.
 */
@Composable
private fun CustomThemePreview(
    mainColor: Color,
    darkBase: Boolean
) {
    val backgroundColor = if (darkBase) DarkBackground else Color.White
    val textColor = if (darkBase) DarkOnBackground else Color.Black
    // White text on dark colours, black text on light colours (same rule as Theme.kt)
    val textOnMain = if (mainColor.luminance() < 0.5f) Color.White else Color.Black

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(backgroundColor)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = if (darkBase) "Dark background" else "Light background",
                style = MaterialTheme.typography.bodyMedium,
                color = textColor
            )
            // A pretend button in the picked colour
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(mainColor)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Primary action",
                    style = MaterialTheme.typography.labelLarge,
                    color = textOnMain
                )
            }
        }
    }
}

/**
 * One colour circle in the custom editor. The picked one has a thick ring and a tick.
 */
@Composable
private fun ColorSwatch(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    val ringColor = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant
    val ringWidth = if (selected) 3.dp else 1.dp
    val tickColor = if (color.luminance() < 0.5f) Color.White else Color.Black

    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(color)
            .border(ringWidth, ringColor, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Selected",
                tint = tickColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * The colours shown as dots next to each theme option.
 *
 * @param theme The theme to preview.
 * @param customColor The saved custom colour (only used for the Custom theme).
 */
private fun previewColorsFor(
    theme: AppTheme,
    customColor: Int
): List<Color> {
    return when (theme) {
        AppTheme.SYSTEM -> listOf(Color.White, DarkBackground, PineconePurple)   // light or dark, purple buttons
        AppTheme.LIGHT -> listOf(Color.White, LavenderSurface, PineconePurple)
        AppTheme.DARK -> listOf(DarkBackground, DarkPrimary, Color.Black)
        AppTheme.PROTANOPIA -> listOf(ProtanPrimary, ProtanSecondary, ProtanNegative)
        AppTheme.DEUTERANOPIA -> listOf(DeutanPrimary, DeutanSecondary, DeutanNegative)
        AppTheme.TRITANOPIA -> listOf(TritanPrimary, TritanPositive, TritanNegative)
        AppTheme.CUSTOM -> listOf(Color(customColor))
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun ShowAppearanceScreenPreview() {
    MagpiepineconeTheme {
        var theme by remember { mutableStateOf(AppTheme.SYSTEM) }

        AppearanceScreen(
            currentTheme = theme,
            customColor = PineconePurple.toArgb(),
            customDarkBase = false,
            onSelectTheme = { theme = it },
            onSaveCustomTheme = { _, _ -> },
            onBack = {}
        )
    }
}