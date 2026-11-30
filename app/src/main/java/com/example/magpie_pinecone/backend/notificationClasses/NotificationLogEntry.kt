package com.example.magpie_pinecone.backend.notificationClasses

import java.util.Date

/*
 * NotificationLogEntry.kt builds the admin's log of every notification sent in the app.
 * One send (for example, an owner messaging a whole waitlist) is saved as one document per
 * recipient, so documents with the same send ID are grouped into one log entry.
 *
 * Supports US 03.08.01.
 */

/**
 * One row of the admin notification log: one send, with names filled in.
 *
 * @property senderName The name of the user who sent the notification.
 * @property recipientNames The names of everyone who received it, in alphabetical order.
 * @property title The notification's title.
 * @property message The notification's message.
 * @property sentAt When it was sent, or null if Firestore hasn't set the time yet.
 * @constructor Creates a NotificationLogEntry class
 */
class NotificationLogEntry(
    var senderName: String = "",
    var recipientNames: List<String> = emptyList(),
    var title: String = "",
    var message: String = "",
    var sentAt: Date? = null
)

/**
 * Builds the admin notification log from every notification document.
 * Documents from the same send are grouped into one entry, and the newest send comes first.
 *
 * @param notifications Every notification document in the database (one per recipient).
 * @param userNames Every user's name, by user ID.
 */
internal fun buildNotificationLog(
    notifications: List<Notification>,
    userNames: Map<String, String>
): List<NotificationLogEntry> {
    val entries = mutableListOf<NotificationLogEntry>()

    // All deliveries from one send share the same sendId
    val sends = notifications.groupBy { it.sendId }

    for (deliveries in sends.values) {
        val first = deliveries[0]

        // Everyone who got this send, by name (or a fallback if the user was deleted)
        val recipientNames = deliveries
            .map { userNames[it.recipientId] ?: "Unknown user" }
            .sorted()

        // The earliest time any delivery was saved is when the send happened
        val sentAt = deliveries.mapNotNull { it.sentAt }.minOrNull()

        entries.add(
            NotificationLogEntry(
                senderName = userNames[first.senderId] ?: "Unknown user",
                recipientNames = recipientNames,
                title = first.title,
                message = first.message,
                sentAt = sentAt
            )
        )
    }

    // Newest first. A send with no time yet was just sent, so it goes at the very top.
    return entries.sortedByDescending { it.sentAt?.time ?: Long.MAX_VALUE }
}