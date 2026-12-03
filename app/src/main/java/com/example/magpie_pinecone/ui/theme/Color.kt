package com.example.magpie_pinecone.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Color.kt contains an assortment of colors for use across the app, for UI consistency.
 */

// ---------- Light mode colors ----------
// Colors sampled from the Figma mockup (may be slightly off)
val PineconePurple = Color(0xFF6155F5)   // header banner, Get Started, Enter lottery
val PillPurple = Color(0xFF6750A4)       // Edit Profile, Download CSV pills
val LavenderSurface = Color(0xFFF3EDF7)  // bottom nav bar, tab bar
val AvatarLavender = Color(0xFFEADDFF)   // profile avatar circle
val OutlineLavender = Color(0xFFCAC4D0)  // card outlines
val StarGold = Color(0xFFFFBB00)         // rating stars
val ReserveGreen = Color(0xFF34C759)     // Reserve button
val DeclineRed = Color(0xFFFF383C)       // Decline button
val LeaveRed = Color(0xFFE00F0F)         // Leave button

// ---------- Dark mode colors ----------
// Figma only shows light mode, so these are our own choices
val DarkPrimary = Color(0xFFC6C0FF)          // lighter purple so buttons stand out on dark
val DarkOnPrimary = Color(0xFF20108F)        // text/icons on top of DarkPrimary
val DarkSecondary = Color(0xFFD0BCFF)
val DarkOnSecondary = Color(0xFF381E72)
val DarkBackground = Color(0xFF1C1B1F)       // screen background
val DarkOnBackground = Color(0xFFE6E1E5)     // normal text on dark background
val DarkSurfaceContainer = Color(0xFF2B2930) // bottom nav bar color in dark mode
val DarkOutline = Color(0xFF49454F)
val DarkError = Color(0xFFFFB4AB)
val DarkOnError = Color(0xFF690005)

// ---------- Colour-blind theme colors ----------
// Based on the Okabe-Ito colour-blind-safe palette. "Positive" is used for actions like
// Reserve, and "Negative" for actions like Decline, so the two never rely on red vs green.

// Protanopia (red-weak): blue for main and positive actions, vermillion for negative ones
val ProtanPrimary = Color(0xFF0072B2)
val ProtanSecondary = Color(0xFF00517F)
val ProtanPositive = Color(0xFF0072B2)
val ProtanNegative = Color(0xFFD55E00)

// Deuteranopia (green-weak): bright blue for main and positive actions, deep orange for negative ones
val DeutanPrimary = Color(0xFF1A73E8)
val DeutanSecondary = Color(0xFF0B4FA8)
val DeutanPositive = Color(0xFF1A73E8)
val DeutanNegative = Color(0xFFE65100)

// Tritanopia (blue-yellow): pink for main actions, teal for positive, dark red for negative
val TritanPrimary = Color(0xFFD81B60)
val TritanSecondary = Color(0xFFA0144A)
val TritanPositive = Color(0xFF00796B)
val TritanNegative = Color(0xFFB71C1C)