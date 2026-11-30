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
 * @property type The kind of notification: [BROADCAST] for waitlist messages, [LOTTERY_INVITE] for lottery invitations.
 * @property campsiteId The campsite a lottery invitation is about, or blank for broadcasts.
 */
data class Notification(
    val sendId: UUID,
    val senderId: String,
    val lotteryId: String,
    val recipientId: String,
    val title: String,
    val message: String,
    val sentAt: Date? = null,
    val type: String = BROADCAST,
    val campsiteId: String = ""
) {

    /* The following companion object was made with Cursor with prompt:
    * "when an owner did not make a lottery
    * but their campsite is in a lottery send them a notification where
    * they can accept or decline the lottery,
    * if they accept then show it as part of their lottery,
    * if they decline remove it from the lottery.
    * Build the notification off of the original class.", 2026-11-29
    * */
    companion object {
        const val BROADCAST = "Broadcast"
        const val LOTTERY_INVITE = "LotteryInvite"

        /**
         * Builds the invitation sent to an owner whose campsite was added to another owner's lottery.
         * The send ID comes from the lottery and campsite, so saving the lottery again cannot send a duplicate.
         */
        fun lotteryInvite(
            senderId: String,
            lotteryId: String,
            recipientId: String,
            campsiteId: String,
            campsiteName: String
        ): Notification {
            return Notification(
                sendId = UUID.nameUUIDFromBytes("${lotteryId}_${campsiteId}".toByteArray()),
                senderId = senderId,
                lotteryId = lotteryId,
                recipientId = recipientId,
                title = "Lottery invitation",
                message = "Your campsite \"${campsiteName.ifBlank { "Unnamed campsite" }}\" was added to another owner's lottery. " +
                        "Accept to show the lottery in My Lotteries, or decline to remove your campsite from it.",
                type = LOTTERY_INVITE,
                campsiteId = campsiteId
            )
        }
    }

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