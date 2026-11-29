package com.example.magpie_pinecone.backend.notificationClasses

import com.example.magpie_pinecone.backend.UserClasses.AccountType
import com.example.magpie_pinecone.backend.UserClasses.allowsNotifications
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore

/** The outcome of checking or saving one entrant's delivery. */
/*
 * NotificationDB.kt contains all relevant functions for storing and retrieving notifications.
 * Firestore transactions are used to check waitlist membership and notification
 * preferences before saving a delivery.
 * NotificationController handles the coordination of notification sending separately.
 */
enum class DeliveryResult {
    Created,
    AlreadyDelivered,
    Ineligible
}

/**
 * Checks and stores individual waitlist notification deliveries in Firestore.
 * Firestore security rules must independently verify the caller's identity and permissions.
 */
class NotificationDB(
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    /**
     * Saves a delivery if the sender owns the lottery and the entrant can receive it.
     * Reading membership and preference in the write transaction lets Firestore retry
     * if the entrant leaves or changes their preference before the delivery commits.
     *
     * @param notification The candidate delivery, using the same send ID on every retry.
     * @param onResult Called with the delivery outcome or the error that prevented the check or write.
     */
    fun createDeliveryIfEligible(
        notification: Notification,
        onResult: (Result<DeliveryResult>) -> Unit
    ) {
        val ids = listOf(notification.senderId, notification.lotteryId, notification.recipientId)
        if (ids.any { '/' in it }) {
            onResult(Result.failure(IllegalArgumentException("A document ID cannot contain a slash")))
            return
        }

        val users = db.collection("users")
        val lottery = db.collection("lotteries").document(notification.lotteryId)
        val membership = lottery.collection("waitlistEntrants").document(notification.recipientId)
        val delivery = db.collection("notifications").document(notification.id)
        val fields = mapOf(
            "sendId" to notification.sendId.toString(),
            "senderId" to notification.senderId,
            "lotteryId" to notification.lotteryId,
            "recipientId" to notification.recipientId,
            "title" to notification.title,
            "message" to notification.message
        )

        db.runTransaction { transaction ->
            val sender = transaction.get(users.document(notification.senderId))
            val ownerId = transaction.get(lottery).get("ownerId")
            if (sender.get("accountType") != AccountType.Owner.name || ownerId != notification.senderId) {
                throw SecurityException("Only the lottery owner can send a waitlist notification")
            }

            // A completed delivery keeps its original time even if the entrant later opts out.
            val existing = transaction.get(delivery)
            if (existing.exists()) {
                check(fields.all { (key, value) -> existing.get(key) == value } &&
                        existing.getTimestamp("sentAt") != null) {
                    "A different or incomplete delivery already exists with this ID"
                }
                return@runTransaction DeliveryResult.AlreadyDelivered
            }

            if (!transaction.get(membership).exists()) {
                return@runTransaction DeliveryResult.Ineligible
            }
            val recipient = transaction.get(users.document(notification.recipientId))
            if (!allowsNotifications(recipient.get("accountType"), recipient.get("notifOptOut"))) {
                return@runTransaction DeliveryResult.Ineligible
            }

            transaction.set(delivery, fields + ("sentAt" to FieldValue.serverTimestamp()))
            DeliveryResult.Created
        }
            .addOnSuccessListener { onResult(Result.success(it)) }
            .addOnFailureListener { onResult(Result.failure(it)) }
    }
}