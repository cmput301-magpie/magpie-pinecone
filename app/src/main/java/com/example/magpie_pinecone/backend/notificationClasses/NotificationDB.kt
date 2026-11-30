package com.example.magpie_pinecone.backend.notificationClasses

import com.example.magpie_pinecone.backend.UserClasses.AccountType
import com.example.magpie_pinecone.backend.UserClasses.allowsNotifications
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import java.util.UUID
import android.util.Log
import com.google.firebase.firestore.ListenerRegistration

/*
 * NotificationDB.kt contains all relevant functions for storing and retrieving notifications.
 * Firestore transactions are used to check waitlist membership and notification
 * preferences before saving a delivery.
 * NotificationController handles the coordination of notification sending separately.
 *
 * Supports US 02.10.01 and US 02.10.02.
 */

/** The outcome of checking or saving one entrant's delivery. */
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
     * Retrieves all notification deliveries sent by the specified owner.
     *
     * @param ownerId The ID of the owner whose notifications are being retrieved.
     * @return The owner's notification deliveries.
     */
    suspend fun getSentNotifications(ownerId: String): List<Notification> {
        require(ownerId.isNotBlank() && '/' !in ownerId) {
            "A valid owner ID is required"
        }

        val snapshot = db.collection("notifications")
            .whereEqualTo("senderId", ownerId)
            .get(Source.SERVER)
            .await()

        return snapshot.documents.map(::toNotification)
    }

    /** Reads the entrant's deliveries from the server. Retrieval and mapping errors reach the caller. */
    suspend fun getReceivedNotifications(entrantId: String): List<Notification> {
        require(entrantId.isNotBlank() && '/' !in entrantId) {
            "A valid entrant ID is required"
        }

        val snapshot = db.collection("notifications")
            .whereEqualTo("recipientId", entrantId)
            .get(Source.SERVER)
            .await()

        return snapshot.documents.map(::toNotification)
    }

    private fun toNotification(document: DocumentSnapshot): Notification {
        return Notification(
            sendId = UUID.fromString(requireNotNull(document.getString("sendId"))),
            senderId = requireNotNull(document.getString("senderId")),
            lotteryId = requireNotNull(document.getString("lotteryId")),
            recipientId = requireNotNull(document.getString("recipientId")),
            title = document.getString("title") ?: "Notification",
            message = requireNotNull(document.getString("message")),

            /* The following code until delete notificaion was made with Cursor with prompt:
            * "when an owner did not make a lottery
            * but their campsite is in a lottery send them a notification where
            * they can accept or decline the lottery,
            * if they accept then show it as part of their lottery,
            * if they decline remove it from the lottery.
            * Build the notification off of the original class.", 2026-11-29
* */
            sentAt = document.getDate("sentAt"),
            type = document.getString("type") ?: Notification.BROADCAST,
            campsiteId = document.getString("campsiteId") ?: ""
        )
    }

    /**
     * Retrieves the lottery invitations sent to the specified owner.
     *
     * @param ownerId The ID of the owner whose campsite was added to another owner's lottery.
     * @return The owner's unanswered lottery invitations.
     */
    suspend fun getLotteryInvites(ownerId: String): List<Notification> {
        require(ownerId.isNotBlank() && '/' !in ownerId) {
            "A valid owner ID is required"
        }

        val snapshot = db.collection("notifications")
            .whereEqualTo("recipientId", ownerId)
            .get(Source.SERVER)
            .await()

        // Only invitations the owner hasn't accepted or declined yet
        return snapshot.documents
            .filter { it.getString("type") == Notification.LOTTERY_INVITE }
            .filter { it.getBoolean("answered") != true }
            .map(::toNotification)
    }
    /**
     * Saves a lottery invitation for the owner of a campsite in another owner's lottery.
     * Saving the same invitation again replaces it instead of creating a duplicate.
     *
     * @param notification The invitation, built with [Notification.lotteryInvite].
     */
    fun sendLotteryInvite(notification: Notification) {
        db.collection("notifications").document(notification.id)
            .set(
                mapOf(
                    "sendId" to notification.sendId.toString(),
                    "senderId" to notification.senderId,
                    "lotteryId" to notification.lotteryId,
                    "recipientId" to notification.recipientId,
                    "title" to notification.title,
                    "message" to notification.message,
                    "type" to notification.type,
                    "campsiteId" to notification.campsiteId,
                    "sentAt" to FieldValue.serverTimestamp()
                )
            )
    }

    /**
     * Deletes a notification, used once a lottery invitation has been accepted or declined.
     *
     * @param notification The notification to delete.
     */
    fun deleteNotification(notification: Notification) {
        db.collection("notifications").document(notification.id).delete()
    }

    /**
     * Marks a lottery invitation as answered once the owner accepts or declines it.
     * The invitation is kept instead of deleted, so it stays in the admin's notification log (US 03.08.01).
     *
     * @param notification The invitation that was answered.
     */
    fun markInviteAnswered(notification: Notification) {
        db.collection("notifications").document(notification.id)
            .update("answered", true)
            .addOnFailureListener { exception ->
                Log.e("NotificationDB", "Failed to mark invitation answered", exception)
            }
    }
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

    /**
     * Saves one lottery result (win or loss) to an entrant's inbox, if they allow notifications.
     * The ID is the same on a retry, so an entrant never gets the same result twice.
     * Supports US 01.03.01 and US 01.03.02.
     *
     * @param notification The win or loss notification for one entrant.
     * @param onResult Called with true if it was saved, or false if it was skipped or failed.
     */
    fun sendLotteryResult(
        notification: Notification,
        onResult: (Boolean) -> Unit = {}
    ) {
        val recipient = db.collection("users").document(notification.recipientId)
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
            // Firestore needs every read in a transaction to happen before any write
            val existing = transaction.get(delivery)
            val user = transaction.get(recipient)

            if (existing.exists()) {
                // Already sent to this entrant, so don't send it again
                false
            } else if (!allowsNotifications(user.get("accountType"), user.get("notifOptOut"))) {
                // The entrant turned notifications off
                false
            } else {
                transaction.set(delivery, fields + ("sentAt" to FieldValue.serverTimestamp()))
                true
            }
        }
            .addOnSuccessListener { saved -> onResult(saved) }
            .addOnFailureListener { e ->
                Log.e("NotificationDB", "Failed to send lottery result", e)
                onResult(false)
            }
    }

    /**
     * Watches every notification in the database, for the admin notification log.
     * [onResult] is called right away and again each time a notification is sent.
     * Documents that can't be read as a Notification are skipped instead of crashing the log.
     * Call remove() on the returned listener when the screen closes.
     * Supports US 03.08.01.
     */
    fun listenToAllNotifications(
        onResult: (List<Notification>) -> Unit
    ): ListenerRegistration {
        return db.collection("notifications")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e("NotificationDB", "Failed to read all notifications", error)
                    return@addSnapshotListener
                }

                val notifications = mutableListOf<Notification>()
                for (document in snapshot?.documents ?: emptyList()) {
                    // toNotification throws if a field is missing, so skip bad documents
                    try {
                        notifications.add(toNotification(document))
                    } catch (e: Exception) {
                        Log.e("NotificationDB", "Skipping unreadable notification ${document.id}", e)
                    }
                }

                onResult(notifications)
            }
    }
}