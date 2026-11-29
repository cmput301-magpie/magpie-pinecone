package com.example.magpie_pinecone.frontend.ownerScreens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.notificationClasses.NotificationSendState
import com.example.magpie_pinecone.ui.components.PillButton
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme

/*
 * SendNotificationScreen.kt contains all relevant functions for displaying
 * the screen to send a notification to a lottery's waitlist (US 02.10.01).
 * Notification sending is handled separately by NotificationController.
 *
 * Composable Functions:
 * SendNotificationScreen displays the notification title, description and send button.
 * RecipientPreview displays an expandable list of waitlisted entrants.
 * ShowSendNotificationScreenPreview displays a preview for reference.
 */

/**
 * Allows an owner to compose a notification for a lottery's waitlist.
 *
 * @param campsiteName The name of the campsite or campsites in the lottery.
 * @param lotteryDates The formatted lottery date range.
 * @param recipientNames The current waitlist preview, or null if unavailable.
 * @param title The notification title.
 * @param description The notification description.
 * @param sendState The current state of the notification send operation.
 * @param onTitleChange Updates the notification title.
 * @param onDescriptionChange Updates the notification description.
 * @param onSend Submits the notification.
 * @param onRetry Retries unresolved deliveries from the same send.
 * @param onBack Returns to the previous screen.
 */
@Composable
fun SendNotificationScreen(
    campsiteName: String,
    lotteryDates: String,
    recipientNames: List<String>?,
    title: String,
    description: String,
    sendState: NotificationSendState,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onSend: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val isSending =
        sendState is NotificationSendState.LoadingWaitlist ||
                sendState is NotificationSendState.Sending

    // Keep the original message unchanged during delivery and retries.
    val canEdit =
        sendState is NotificationSendState.Idle ||
                sendState is NotificationSendState.InvalidInput

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PineconeTopBar(
            title = "Send Notification",
            onBack = if (isSending) null else onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Lottery for $campsiteName",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = lotteryDates,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            RecipientPreview(recipientNames)

            Spacer(modifier = Modifier.height(24.dp))

            Text(
                text = "Title",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                placeholder = {
                    Text("Title of notification")
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                singleLine = true,
                readOnly = !canEdit
            )

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Description",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                placeholder = {
                    Text("Description of the notification")
                },
                textStyle = MaterialTheme.typography.bodyLarge,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                shape = RoundedCornerShape(4.dp),
                readOnly = !canEdit
            )

            Spacer(modifier = Modifier.height(16.dp))

            when (sendState) {
                is NotificationSendState.InvalidInput -> {
                    Text(
                        text = sendState.reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                is NotificationSendState.Sending -> {
                    val progress = sendState.progress

                    Text(
                        text = "${progress.delivered} sent, " +
                                "${progress.ineligible} skipped, " +
                                "${progress.remaining} remaining",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                is NotificationSendState.Complete -> {
                    val progress = sendState.progress

                    Text(
                        text = when {
                            progress.total == 0 ->
                                "There are no entrants on this waitlist."

                            progress.delivered == 0 ->
                                "No eligible entrants received this notification."

                            else ->
                                "Notification sent to ${progress.delivered} entrant(s)."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )

                    if (progress.ineligible > 0) {
                        Text(
                            text = "${progress.ineligible} entrant(s) skipped.",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                is NotificationSendState.Interrupted -> {
                    Text(
                        text = "Sending was interrupted. Retry to complete the notification.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )

                    sendState.progress?.let { progress ->
                        Text(
                            text = "${progress.delivered} sent, " +
                                    "${progress.ineligible} skipped, " +
                                    "${progress.remaining} remaining",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                else -> Unit
            }
        }

        // Match the circular send button in the Figma design.
        Column(
            modifier = Modifier.padding(vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            when (sendState) {
                NotificationSendState.LoadingWaitlist,
                is NotificationSendState.Sending -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(32.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Sending notification...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                is NotificationSendState.Interrupted -> {
                    PillButton(
                        text = "Retry",
                        onClick = onRetry
                    )
                }

                is NotificationSendState.Complete -> {
                    PillButton(
                        text = "Done",
                        onClick = onBack
                    )
                }

                else -> {
                    Button(
                        onClick = onSend,
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Send,
                            contentDescription = "Send notification",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Displays a preview of the selected lottery's waitlisted entrants.
 * Actual eligibility is checked again when the notification is delivered.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecipientPreview(recipientNames: List<String>?) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Text(
        text = "Sending to:",
        style = MaterialTheme.typography.bodyMedium
    )

    Spacer(modifier = Modifier.height(8.dp))

    if (recipientNames == null) {
        Text(
            text = "Waitlist preview unavailable.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    if (recipientNames.isEmpty()) {
        Text(
            text = "No entrants on the waitlist.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val visibleRecipients =
        if (expanded) recipientNames else recipientNames.take(5)

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        visibleRecipients.forEach { name ->
            Surface(
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant
                )
            ) {
                Text(
                    text = name.ifBlank { "Unnamed entrant" },
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(
                        horizontal = 12.dp,
                        vertical = 6.dp
                    )
                )
            }
        }
    }

    if (recipientNames.size > 5) {
        TextButton(
            onClick = { expanded = !expanded },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = if (expanded) {
                    "Show less"
                } else {
                    "Show all ${recipientNames.size} entrants"
                }
            )

            Icon(
                imageVector = if (expanded) {
                    Icons.Filled.ArrowDropUp
                } else {
                    Icons.Filled.ArrowDropDown
                },
                contentDescription = null
            )
        }
    }

    Text(
        text = "Only eligible entrants will receive the notification.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp)
    )
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun ShowSendNotificationScreenPreview() {
    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    MagpiepineconeTheme {
        SendNotificationScreen(
            campsiteName = "Cool campsite",
            lotteryDates = "10/20/2026 - 10/25/2026",
            recipientNames = listOf(
                "Sample Entrant 1",
                "Sample Entrant 2",
                "Sample Entrant 3",
                "Sample Entrant 4",
                "Sample Entrant 5",
                "Sample Entrant 6"
            ),
            title = title,
            description = description,
            sendState = NotificationSendState.Idle,
            onTitleChange = { title = it },
            onDescriptionChange = { description = it },
            onSend = {},
            onRetry = {},
            onBack = {}
        )
    }
}