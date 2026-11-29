package com.example.magpie_pinecone.backend.messageClasses

import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import java.util.Date

/**
 * One row of the admin message log: an owner-to-entrant message with names filled in.
 *
 * @property ownerName The name of the campsite owner who sent the message.
 * @property entrantName The name of the entrant who received it.
 * @property campsiteName The name of the campsite the message is about.
 * @property text The message content.
 * @property sentAt When the message was sent.
 * @constructor Creates a MessageLogEntry class
 */
class MessageLogEntry(
    var ownerName: String = "",
    var entrantName: String = "",
    var campsiteName: String = "",
    var text: String = "",
    var sentAt: Date = Date()
)

/**
 * Builds the admin message log from every message in the database.
 * Only messages sent by a campsite's owner to an entrant are kept,
 * and the newest message comes first.
 *
 * @param messages Every message in the database.
 * @param campsites Every campsite, by campsite ID (used to find each campsite's owner and name).
 * @param userNames Every user's name, by user ID.
 */
internal fun buildMessageLog(
    messages: List<Message>,
    campsites: Map<String, Campsite>,
    userNames: Map<String, String>
): List<MessageLogEntry> {
    val entries = mutableListOf<MessageLogEntry>()

    for (message in messages) {
        val campsite = campsites[message.campsiteID]

        // Skip messages whose campsite no longer exists, since we can't tell who the owner is
        if (campsite == null) {
            continue
        }

        // Skip messages the entrant sent; only owner-to-entrant messages go in the log
        if (message.senderID != campsite.ownerId) {
            continue
        }

        entries.add(
            MessageLogEntry(
                // Use the name saved on the message, or look it up if it's missing
                ownerName = message.senderName.ifBlank {
                    userNames[message.senderID] ?: "Unknown owner"
                },
                entrantName = userNames[message.recipientID] ?: "Unknown entrant",
                campsiteName = campsite.name.ifBlank { "Unnamed campsite" },
                text = message.text,
                sentAt = message.sentAt
            )
        )
    }

    // Newest message at the top of the log
    return entries.sortedByDescending { it.sentAt }
}