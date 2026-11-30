package com.example.magpie_pinecone.frontend.ownerScreens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowDropUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.ui.components.PillButton
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.DeclineRed
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import com.example.magpie_pinecone.ui.theme.ReserveGreen
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/*
 * OwnerNotificationsScreen.kt contains all relevant functions for displaying
 * notifications sent by an owner for one lottery or across all lotteries.
 * Notification retrieval and grouping are handled by NotificationController.
 *
 * Composable Functions:
 * OwnerNotificationsScreen displays sent notifications and the add button.
 * SentNotificationCard displays an expandable notification and its date.
 * ShowOwnerNotificationsScreenPreview displays a preview for reference.
 */

/**
 * Displays sent broadcasts, optionally scoped to one lottery.
 *
 * @param campsiteName The selected lottery name, or null for combined history.
 * @param lotteryNames Names from the owner’s lotteries for the combined history cards.
 * @param lotteryEndDate The date the lottery ends.
 * @param notifications The notifications grouped by send ID.
 * @param isLoading Whether notifications are being retrieved.
 * @param errorMessage An error message if retrieval failed.
 * @param onRetry Retries retrieving notifications.
 * @param onSendNotification Opens the notification composition screen.
 * @param onBack Returns to the previous screen.
 * @param invites Lottery invitations sent to this owner, shown above the sent notifications.
 * @param onAcceptInvite Accepts the selected lottery invitation.
 * @param onDeclineInvite Declines the selected lottery invitation.
 */
@Composable
fun OwnerNotificationsScreen(
    campsiteName: String? = null,
    lotteryEndDate: Date? = null,
    notifications: List<Notification>,
    isLoading: Boolean,
    errorMessage: String?,
    onRetry: () -> Unit,
    onSendNotification: (() -> Unit)? = null,
    onBack: () -> Unit,
    lotteryNames: Map<String, String> = emptyMap(),
    invites: List<Notification> = emptyList(),
    onAcceptInvite: ((Notification) -> Unit)? = null,
    onDeclineInvite: ((Notification) -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PineconeTopBar(
            title = if (campsiteName == null) "All Notifications" else "Notifications",
            onBack = onBack
        )

        if (campsiteName != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp)
            ) {
                Text(
                    text = campsiteName,
                    style = MaterialTheme.typography.titleLarge
                )

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Lottery ends ${formatNotificationDate(lotteryEndDate)}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        PillButton(
                            text = "Retry",
                            onClick = onRetry
                        )
                    }
                }

                notifications.isEmpty() && invites.isEmpty() -> {
                    Text(
                        text = "No notifications sent yet.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(
                            top = 8.dp,
                            bottom = 8.dp
                        )
                    ) {
/* The following lottery invitation was made with Cursor with prompt:
* "when an owner did not make a lottery
* but their campsite is in a lottery send them a notification where
* they can accept or decline the lottery,
* if they accept then show it as part of their lottery,
* if they decline remove it from the lottery.
* Build the notification off of the original class.", 2026-11-29
* */
                        // Lottery invitations first, since they need an answer
                        items(
                            items = invites,
                            key = { "invite_${it.id}" }
                        ) { invite ->
                            SentNotificationCard(
                                notification = invite,
                                lotteryName = null,
                                onAccept = onAcceptInvite?.let { accept -> { accept(invite) } },
                                onDecline = onDeclineInvite?.let { decline -> { decline(invite) } }
                            )
                        }

                        items(
                            items = notifications,
                            key = { it.sendId.toString() }
                        ) { notification ->
                            SentNotificationCard(
                                notification = notification,
                                lotteryName = if (campsiteName == null) {
                                    lotteryNames[notification.lotteryId] ?: "Unavailable lottery (${notification.lotteryId})"
                                } else null
                            )
                        }
                    }
                }
            }
        }

        if (onSendNotification != null) {
            Button(
                onClick = onSendNotification,
                modifier = Modifier
                    .padding(vertical = 24.dp)
                    .size(64.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Send notification",
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

/**
 * Displays one sent notification with an expandable description.
 *
 * @param notification The notification displayed in this card.
 * @param lotteryName The lottery label shown in combined history.
 * @param onAccept Accepts a lottery invitation. The Accept button only shows when this is set.
 * @param onDecline Declines a lottery invitation. The Decline button only shows when this is set.
 */
@Composable
private fun SentNotificationCard(
    notification: Notification,
    lotteryName: String?,
    onAccept: (() -> Unit)? = null,
    onDecline: (() -> Unit)? = null
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Card(
        onClick = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.onSurface
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = notification.title,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f)
                )

                Text(
                    text = notification.sentAt?.let {
                        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(it)
                    } ?: "Time unavailable",
                    style = MaterialTheme.typography.bodyMedium
                )

                Icon(
                    imageVector = if (expanded) {
                        Icons.Filled.ArrowDropUp
                    } else {
                        Icons.Filled.ArrowDropDown
                    },
                    contentDescription = if (expanded) {
                        "Collapse notification"
                    } else {
                        "Expand notification"
                    }
                )
            }

            if (lotteryName != null) {
                Text(text = lotteryName, style = MaterialTheme.typography.bodyMedium)
            }
            if (expanded || lotteryName != null) {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = notification.message,
                    maxLines = if (expanded) Int.MAX_VALUE else 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            /* The following accept and decline was made with Cursor with prompt:
            * "when an owner did not make a lottery
            * but their campsite is in a lottery send them a notification where
            * they can accept or decline the lottery,
            * if they accept then show it as part of their lottery,
            * if they decline remove it from the lottery.
            * Build the notification off of the original class.", 2026-11-29
            * */
            // Accept and Decline buttons, only for lottery invitations
            if (onAccept != null || onDecline != null) {
                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (onAccept != null) {
                        PillButton(
                            text = "Accept",
                            onClick = onAccept,
                            containerColor = ReserveGreen,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (onDecline != null) {
                        PillButton(
                            text = "Decline",
                            onClick = onDecline,
                            containerColor = DeclineRed,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Formats dates consistently with the other owner screens.
 */
private fun formatNotificationDate(date: Date?): String {
    return date?.let {
        SimpleDateFormat("MM/dd/yyyy", Locale.US).format(it)
    } ?: "Unavailable"
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun ShowOwnerNotificationsScreenPreview() {
    MagpiepineconeTheme {
        OwnerNotificationsScreen(
            campsiteName = "Cool campsite",
            lotteryEndDate = Date(),
            notifications = listOf(
                Notification(
                    sendId = UUID.fromString(
                        "00000000-0000-0000-0000-000000000001"
                    ),
                    senderId = "owner1",
                    lotteryId = "lottery1",
                    recipientId = "entrant1",
                    title = "Lottery update",
                    message = "Registration for the lottery ends tomorrow.",
                    sentAt = Date()
                ),
                Notification(
                    sendId = UUID.fromString(
                        "00000000-0000-0000-0000-000000000002"
                    ),
                    senderId = "owner1",
                    lotteryId = "lottery1",
                    recipientId = "entrant1",
                    title = "Campsite information",
                    message = "Please review the campsite guidelines.",
                    sentAt = Date()
                )
            ),
            isLoading = false,
            errorMessage = null,
            onRetry = {},
            onSendNotification = {},
            onBack = {}
        )
    }
}