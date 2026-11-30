package com.example.magpie_pinecone.uiTests.ownerScreensTests

import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.magpie_pinecone.backend.notificationClasses.NotificationController
import com.example.magpie_pinecone.frontend.ownerScreens.SendNotificationScreen
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import kotlinx.coroutines.launch
import org.junit.Rule
import org.junit.Test

class SendNotificationScreenTests {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun send_showsValidationUntilBothFieldsAreFilled() {
        val controller = NotificationController(
            loadWaitlist = { _, _ -> emptyList() },
            deliver = { error("Empty waitlist should have no deliveries") },
            loadSentNotifications = { emptyList() }
        )
        composeTestRule.setContent {
            var title by remember { mutableStateOf("") }
            var description by remember { mutableStateOf("") }
            val state by controller.state.collectAsState()
            val scope = rememberCoroutineScope()
            MagpiepineconeTheme {
                SendNotificationScreen(
                    campsiteName = "Lakeview",
                    lotteryDates = "June 1–7",
                    recipientNames = emptyList(),
                    title = title,
                    description = description,
                    sendState = state,
                    onTitleChange = { title = it },
                    onDescriptionChange = { description = it },
                    onSend = { scope.launch { controller.send("owner1", "lottery1", title, description) } },
                    onRetry = {},
                    onBack = {}
                )
            }
        }

        val send = composeTestRule.onNodeWithContentDescription("Send notification")
        send.performClick()
        composeTestRule.onNodeWithText("Enter a notification title").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Title of notification").performScrollTo().performTextInput("Reminder")
        send.performClick()
        composeTestRule.onNodeWithText("Enter a notification description").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Description of the notification").performScrollTo().performTextInput("Check dates.")
        send.performClick()
        composeTestRule.onNodeWithText("There are no entrants on this waitlist.").performScrollTo().assertIsDisplayed()
    }
}
