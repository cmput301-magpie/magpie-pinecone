package com.example.magpie_pinecone.backend.notificationClasses

import java.util.Date
import java.util.UUID


/*
 * Notification.kt contains the data model for individual notification deliveries.
 * Notifications store IDs instead of complete objects to avoid duplicating data.
 * Each delivery uses a deterministic ID to prevent duplicates when retrying.
 */

/**
 * Stores one entrant's delivery of an owner's waitlist notification.
 *
 * @property sendId The ID shared by all deliveries from one send action.
 * @property senderId The ID of the owner who sent the notification.
 * @property lotteryId The ID of the lottery whose waitlist was selected.
 * @property recipientId The ID of the entrant receiving this delivery.
 * @property title The title entered by the owner.
 * @property message The description entered by the owner.
 * @property sentAt The server-assigned time, available after persistence.
 */
data class Notification(
    val sendId: UUID,
    val senderId: String,
    val lotteryId: String,
    val recipientId: String,
    val title: String,
    val message: String,
    val sentAt: Date? = null
) {
    init {
        require(senderId.isNotBlank()) { "Sender ID is required" }
        require(lotteryId.isNotBlank()) { "Lottery ID is required" }
        require(recipientId.isNotBlank()) { "Recipient ID is required" }
        require(title.isNotBlank()) { "Notification title is required" }
        require(message.isNotBlank()) { "Notification message is required" }
    }

    /** Retrying the same send for the same entrant targets the same document. */
    val id: String
        get() = "${sendId}_${recipientId}"
}