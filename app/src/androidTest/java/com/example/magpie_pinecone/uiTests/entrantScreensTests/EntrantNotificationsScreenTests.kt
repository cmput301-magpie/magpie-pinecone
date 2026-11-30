package com.example.magpie_pinecone.uiTests.entrantScreensTests

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.magpie_pinecone.backend.notificationClasses.EntrantInboxState
import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.frontend.entrantScreens.EntrantNotificationsScreen
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.UUID

class EntrantNotificationsScreenTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun showInbox(notifications: List<Notification>) {
        composeTestRule.setContent {
            MagpiepineconeTheme {
                EntrantNotificationsScreen(EntrantInboxState(notifications), onRetry = {}, onBack = {})
            }
        }
    }

    @Test
    fun emptyInbox_showsEmptyMessage() {
        showInbox(emptyList())
        composeTestRule.onNodeWithText("No notifications yet.").assertIsDisplayed()
    }

    @Test
    fun tappingCard_expandsAndCollapsesDescription() {
        val message = "Registration closes Friday.\nCheck your dates.\nContact the owner if needed."
        showInbox(listOf(Notification(UUID.randomUUID(), "owner1", "lottery1", "entrant1", "Reminder", message)))

        val description = composeTestRule.onNodeWithText(message, useUnmergedTree = true)
        val previewHeight = description.fetchSemanticsNode().boundsInRoot.height
        composeTestRule.onNodeWithContentDescription("Expand notification").performClick()
        assertTrue(description.fetchSemanticsNode().boundsInRoot.height > previewHeight)

        composeTestRule.onNodeWithContentDescription("Collapse notification").performClick()
        assertEquals(previewHeight, description.fetchSemanticsNode().boundsInRoot.height)
        composeTestRule.onNodeWithContentDescription("Expand notification").assertIsDisplayed()
    }
}
