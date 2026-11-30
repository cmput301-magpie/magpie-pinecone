package com.example.magpie_pinecone.uiTests.ownerScreensTests

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.frontend.ownerScreens.OwnerNotificationsScreen
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.text.DateFormat
import java.util.Date
import java.util.UUID

class OwnerNotificationsScreenTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sentAt = Date(1_800_000_000_000)
    private val notice = Notification(UUID.randomUUID(), "owner1", "lottery1", "entrant1", "Reminder", "Check dates.", sentAt)

    @Test
    fun lotteryHistory_expandsMessageAndOpensSend() {
        var sendPressed = false
        composeTestRule.setContent {
            MagpiepineconeTheme {
                OwnerNotificationsScreen(
                    campsiteName = "Lakeview",
                    notifications = listOf(notice),
                    isLoading = false,
                    errorMessage = null,
                    onRetry = {},
                    onSendNotification = { sendPressed = true },
                    onBack = {}
                )
            }
        }
        composeTestRule.onNodeWithText("Lakeview").assertIsDisplayed()
        composeTestRule.onNodeWithText(notice.message).assertDoesNotExist()
        composeTestRule.onNodeWithText(notice.title).performClick()
        composeTestRule.onNodeWithText(notice.message).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Send notification").performClick()
        assertTrue(sendPressed)
    }

    @Test
    fun combinedHistory_showsLotteryNamesAndTimesWithoutSendButton() {
        val later = Date(sentAt.time + 3_600_000)
        val second = notice.copy(sendId = UUID.randomUUID(), lotteryId = "lottery2", title = "Closure", sentAt = later)
        composeTestRule.setContent {
            MagpiepineconeTheme {
                OwnerNotificationsScreen(
                    notifications = listOf(second, notice),
                    lotteryNames = mapOf("lottery1" to "Lakeview", "lottery2" to "Riverbend"),
                    isLoading = false,
                    errorMessage = null,
                    onRetry = {},
                    onBack = {}
                )
            }
        }
        val formatter = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
        composeTestRule.onNodeWithText("Lakeview").assertIsDisplayed()
        composeTestRule.onNodeWithText("Riverbend").assertIsDisplayed()
        composeTestRule.onNodeWithText(formatter.format(sentAt)).assertIsDisplayed()
        composeTestRule.onNodeWithText(formatter.format(later)).assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Send notification").assertDoesNotExist()
    }
}
