package com.example.magpie_pinecone.frontend.userScreens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.messageClasses.Message
import com.example.magpie_pinecone.ui.components.PineconeTextField
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import com.example.magpie_pinecone.ui.theme.PineconePurple
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * ConversationScreen.kt contains all relevant functions for a conversation between an entrant and a campsite owner.
 *
 * Composable Functions:
 * ConversationScreen displays the messages of one reservation, oldest first, with a box to type and send a message.
 * MessageBubble displays one message: purple on the right if you sent it, grey on the left if you received it.
 * ShowConversationScreenPreview displays a preview of ConversationScreen for reference.
 */

/**
 * Displays a conversation, oldest message at the top and newest at the bottom.
 * Works for both entrants and owners, since it only needs to know who "you" are.
 *
 * @param title Shown in the top bar (the campsite's name).
 * @param currentUserID The id of the person using the app, to tell which messages are theirs.
 * @param messages The messages in this conversation, oldest first.
 * @param onSend Called with the typed text when the user presses send.
 * @param onBack Returns to the previous screen.
 */
@Composable
fun ConversationScreen(
    title: String,
    currentUserID: String,
    messages: List<Message>,
    onSend: (text: String) -> Unit,
    onBack: () -> Unit
) {
    var newMessage by remember { mutableStateOf("") }   // What the user is typing
    val listState = rememberLazyListState()

    // Scroll down to the newest message whenever one is added
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()   // Pushes the text box up above the keyboard
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp
            )
    ) {
        PineconeTopBar(
            title = title,
            onBack = onBack
        )

        if (messages.isEmpty()) {
            // weight(1f) fills the empty space, keeping the text box at the bottom
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No messages yet. Say hi!",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { message ->
                    MessageBubble(
                        message = message,
                        isMine = message.senderID == currentUserID
                    )
                }
            }
        }

        // Text box and send button at the bottom
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PineconeTextField(
                value = newMessage,
                onValueChange = { newMessage = it },
                label = "Message",
                modifier = Modifier.weight(1f),
                singleLine = false
            )
            IconButton(
                onClick = {
                    onSend(newMessage.trim())
                    newMessage = ""   // Clear the box after sending
                },
                enabled = newMessage.isNotBlank()
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send"
                )
            }
        }
    }
}

/**
 * One message. Your own messages are purple on the right,
 * the other person's are grey on the left with their name.
 *
 * @param message The message to show.
 * @param isMine Whether the person using the app sent this message.
 */
@Composable
private fun MessageBubble(
    message: Message,
    isMine: Boolean
) {
    val timeFormat = remember { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
    ) {
        Text(
            text = message.text,
            style = MaterialTheme.typography.bodyMedium,
            color = if (isMine) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
                .widthIn(max = 280.dp)   // Long messages wrap instead of filling the whole row
                .background(
                    color = if (isMine) PineconePurple else MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(16.dp)
                )
                .padding(
                    horizontal = 12.dp,
                    vertical = 8.dp
                )
        )

        // Small grey time under the bubble (with the sender's name for received messages)
        Text(
            text = if (isMine) {
                timeFormat.format(message.sentAt)
            } else {
                "${message.senderName} · ${timeFormat.format(message.sentAt)}"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun ShowConversationScreenPreview() {
    MagpiepineconeTheme {
        ConversationScreen(
            title = "Sample Campsite",
            currentUserID = "abc123",
            messages = listOf(
                Message(
                    senderID = "abc123",
                    senderName = "Baby Gronk",
                    text = "Hi! Is there firewood at the campsite?",
                    sentAt = Date()
                ),
                Message(
                    senderID = "owner456",
                    senderName = "Campsite Owner",
                    text = "Yes, there's a pile next to the fire pit.",
                    sentAt = Date()
                )
            ),
            onSend = { },
            onBack = { }
        )
    }
}