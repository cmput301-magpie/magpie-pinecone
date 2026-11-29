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
import com.example.magpie_pinecone.backend.messageClasses.MessageLogEntry
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * MessageLogScreen.kt contains all relevant functions for the admin's log of owner-to-entrant messages.
 *
 * Composable Functions:
 * MessageLogScreen displays every owner-to-entrant message, newest first (US 03.12.01).
 * MessageLogCard displays one message with its owner, entrant, campsite and time.
 * MessageLogScreenPreview displays a preview of MessageLogScreen for reference.
 */

/**
 * Shows the admin a log of every message campsite owners sent to entrants, newest first.
 * The list updates by itself as new messages are sent.
 *
 * @param entries The log entries, newest first.
 * @param onBack Returns to the admin dashboard.
 */
@Composable
fun MessageLogScreen(
    entries: List<MessageLogEntry>,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        PineconeTopBar(
            title = "Message Log",
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (entries.isEmpty()) {
            Text(
                text = "No owner messages yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(entries) { entry ->
                    MessageLogCard(
                        entry = entry
                    )
                }
            }
        }
    }
}

/**
 * One log entry: "Owner → Entrant" and the time on top,
 * the campsite in grey, and the message underneath.
 *
 * @param entry The log entry to show.
 */
@Composable
private fun MessageLogCard(
    entry: MessageLogEntry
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
            // Who sent it to who, with the time on the right
            Row {
                Text(
                    text = "${entry.ownerName} → ${entry.entrantName}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = timeFormat.format(entry.sentAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = entry.campsiteName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = entry.text,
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
fun MessageLogScreenPreview() {
    MagpiepineconeTheme {
        MessageLogScreen(
            entries = listOf(
                MessageLogEntry(
                    ownerName = "Campsite Owner",
                    entrantName = "Baby Gronk",
                    campsiteName = "Sample Campsite",
                    text = "Yes, there's firewood next to the fire pit.",
                    sentAt = Date()
                )
            ),
            onBack = { }
        )
    }
}