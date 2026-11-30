package com.example.magpie_pinecone.backend.messageClasses

import android.util.Log
import com.example.magpie_pinecone.backend.reservationClasses.Reservation
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.util.Date

/**
 * Provides actions for managing messages in Firestore messages collection.
 * Used in Entrant and Owner workflows.
 */
class MessageDB {
    private val db = FirebaseFirestore.getInstance()
    private val messageCollection = db.collection("messages")

    /**
     * Sends a message from [senderID] about [reservation] to the other person on the reservation.
     * Only the reservation's entrant or the campsite's owner can send messages.
     * [onResult] receives true on success, false on failure.
     */
    fun sendMessage(
        reservation: Reservation,
        senderID: String,
        senderName: String,
        text: String,
        onResult: (Boolean) -> Unit = {}
    ) {
        // Only the two people on this reservation can message each other
        if (!canMessage(reservation, senderID)) {
            Log.e("MessageDB", "User is not part of this reservation")
            onResult(false)
            return
        }

        // Don't save empty messages
        if (text.isBlank()) {
            onResult(false)
            return
        }

        // Firestore makes a new unique ID for the message
        val document = messageCollection.document()

        val message = Message(
            id = document.id,
            reservationID = reservation.ID,
            campsiteID = reservation.campsiteID,
            senderID = senderID,
            senderName = senderName,
            recipientID = recipientFor(reservation, senderID),
            text = text.trim(),
            sentAt = Date()
        )

        document.set(message)
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { e ->
                Log.e("MessageDB", "Failed to send message", e)
                onResult(false)
            }
    }

    /**
     * Watches the conversation of a [reservationID]. [onResult] is called with every message,
     * oldest first, right away and again each time a new message is sent.
     * Call remove() on the returned listener when the screen closes, to stop watching.
     */
    fun listenToConversation(
        reservationID: String,
        onResult: (List<Message>) -> Unit
    ): ListenerRegistration {
        // Only filter by reservation in Firestore. Also sorting by sentAt there needs a
        // composite index, so we sort here in Kotlin instead
        return messageCollection
            .whereEqualTo("reservationID", reservationID)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("MessageDB", "Failed to read messages", error)
                    return@addSnapshotListener
                }

                val messages = snapshot?.documents
                    ?.mapNotNull { it.toObject(Message::class.java) }
                    ?: emptyList()

                onResult(oldestFirst(messages))
            }
    }

    /**
     * Watches every message in the database. [onResult] is called right away
     * and again each time any message is sent. Used by the admin message log.
     * Call remove() on the returned listener when the screen closes, to stop watching.
     */
    fun listenToAllMessages(
        onResult: (List<Message>) -> Unit
    ): ListenerRegistration {
        return messageCollection
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("MessageDB", "Failed to read all messages", error)
                    return@addSnapshotListener
                }

                val messages = snapshot?.documents
                    ?.mapNotNull { it.toObject(Message::class.java) }
                    ?: emptyList()

                onResult(messages)
            }
    }

}

/**
 * Whether [userID] is allowed to send messages about [reservation].
 * Only the entrant who made the reservation and the campsite's owner can.
 */
internal fun canMessage(reservation: Reservation, userID: String): Boolean {
    if (userID.isEmpty()) {
        return false
    }
    return userID == reservation.entrantID || userID == reservation.ownerID
}

/**
 * The person a message goes to: the owner if the entrant sent it, otherwise the entrant.
 */
internal fun recipientFor(reservation: Reservation, senderID: String): String {
    return if (senderID == reservation.entrantID) {
        reservation.ownerID
    } else {
        reservation.entrantID
    }
}

/**
 * Sorts messages so the oldest is first, the order they show in a conversation.
 */
internal fun oldestFirst(messages: List<Message>): List<Message> {
    return messages.sortedBy { it.sentAt }
}