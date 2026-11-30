package com.example.magpie_pinecone.frontend.adminScreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.notificationClasses.NotificationLogEntry
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * NotificationLogScreen.kt contains all relevant functions for the admin's log of every notification.
 *
 * Composable Functions:
 * NotificationLogScreen displays every notification sent in the app, newest first (US 03.08.01).
 * NotificationLogCard displays one send with its sender, recipients, message and time.
 * NotificationLogScreenPreview displays a preview of NotificationLogScreen for reference.
 */

/**
 * Shows the admin a log of every notification sent in the app, newest first.
 * The list updates by itself as new notifications are sent.
 *
 * @param entries The log entries, newest first.
 * @param onBack Returns to the admin dashboard.
 */
@Composable
fun NotificationLogScreen(
    entries: List<NotificationLogEntry>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        PineconeTopBar(
            title = "Notification Log",
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (entries.isEmpty()) {
            Text(
                text = "No notifications yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(entries) { entry ->
                    NotificationLogCard(
                        entry = entry
                    )
                }
            }
        }
    }
}

/**
 * One log entry: sender and time on top, recipients in grey,
 * then the title in bold and the message.
 *
 * @param entry The log entry to show.
 */
@Composable
private fun NotificationLogCard(
    entry: NotificationLogEntry
) {
    val timeFormat = remember { SimpleDateFormat("MMM d, yyyy h:mm a", Locale.getDefault()) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Who sent it, with the time on the right
            Row {
                Text(
                    text = "From: ${entry.senderName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    // Firestore sets the time a moment after sending, so it can briefly be missing
                    text = entry.sentAt?.let { timeFormat.format(it) } ?: "Sending...",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Everyone who received it
            Text(
                text = "To: ${entry.recipientNames.joinToString(", ")}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = entry.message,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun NotificationLogScreenPreview() {
    MagpiepineconeTheme {
        NotificationLogScreen(
            entries = listOf(
                NotificationLogEntry(
                    senderName = "Campsite Owner",
                    recipientNames = listOf("Baby Gronk", "Rizz Person"),
                    title = "Registration reminder",
                    message = "Registration for the campsite lottery closes on Friday evening.",
                    sentAt = Date()
                )
            ),
            onBack = { }
        )
    }
}