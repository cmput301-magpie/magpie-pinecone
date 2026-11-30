package com.example.magpie_pinecone.uiTests.entrantScreensTests

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.magpie_pinecone.frontend.entrantScreens.SettingsScreen
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

// OpenAI, Codex, "Update SettingsScreenTests for the current screen API", 2026-11-30
class SettingsScreenTests {

    @get:Rule
    val composeTestRule = createComposeRule()   // Shows a screen on the emulator so we can test it

    // Remember which rows were pressed
    private var profilePressed = false
    private var reservationsPressed = false
    private var policyPressed = false
    private var notificationsCount = 0
    private var comingSoonCount = 0

    private fun showSettingsScreen() {
        composeTestRule.setContent {
            MagpiepineconeTheme {
                SettingsScreen(
                    onProfile = { profilePressed = true },
                    onViewReservations = { reservationsPressed = true },
                    onAppPolicy = { policyPressed = true },
                    onNotifications = { notificationsCount++ },
                    onComingSoon = { comingSoonCount++ },
                    curUser = null
                )
            }
        }
    }

    @Test
    fun showsAllRows() {
        showSettingsScreen()

        // Every menu row from Figma should be on screen
        composeTestRule.onNodeWithText("Settings").assertIsDisplayed()
        composeTestRule.onNodeWithText("Profile").assertIsDisplayed()
        composeTestRule.onNodeWithText("View Reservations").assertIsDisplayed()
        composeTestRule.onNodeWithText("Notifications").assertIsDisplayed()
        composeTestRule.onNodeWithText("App Policy and Guidelines").assertIsDisplayed()
        composeTestRule.onNodeWithText("Messages").assertIsDisplayed()
    }

    @Test
    fun profileRow_callsOnProfile() {
        showSettingsScreen()

        composeTestRule.onNodeWithText("Profile").performClick()
        assertTrue(profilePressed)
    }

    @Test
    fun reservationsAndPolicyRows_callTheirFunctions() {
        showSettingsScreen()

        composeTestRule.onNodeWithText("View Reservations").performClick()
        composeTestRule.onNodeWithText("App Policy and Guidelines").performClick()

        // Each row should call its own function
        assertTrue(reservationsPressed)
        assertTrue(policyPressed)
    }

    @Test
    fun notificationsAndMessages_callTheirOwnFunctions() {
        showSettingsScreen()

        composeTestRule.onNodeWithText("Notifications").performClick()
        assertEquals(1, notificationsCount)
        assertEquals(0, comingSoonCount)

        composeTestRule.onNodeWithText("Messages").performClick()

        assertEquals(1, notificationsCount)
        assertEquals(1, comingSoonCount)
    }
}