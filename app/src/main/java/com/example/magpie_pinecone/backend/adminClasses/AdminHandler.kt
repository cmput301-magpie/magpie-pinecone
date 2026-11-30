package com.example.magpie_pinecone.backend.adminClasses

import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.backend.notificationClasses.NotificationDB
import android.util.Log
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.UserClasses.UserDB
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.CampsiteDB
import com.example.magpie_pinecone.backend.deleteImageFromFirebase
import com.google.firebase.firestore.FirebaseFirestore
import com.example.magpie_pinecone.backend.reviewClasses.Review
import com.example.magpie_pinecone.backend.reviewClasses.ReviewDB
import com.example.magpie_pinecone.backend.messageClasses.Message
import com.example.magpie_pinecone.backend.messageClasses.MessageDB
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.magpie_pinecone.backend.lotteryClasses.LotteryDB
import com.example.magpie_pinecone.backend.reservationClasses.ReservationDB

/**
 * Provides actions for admins when interacting with the app.
 * Abstracts the functionalities of the admin user for admin screens to use.
 * Delegates database calls to other database classes to prevent duplicate code
 * and makes refactoring easier.
 *
 * @constructor Creates an AdminHandler.
 */
class AdminHandler {
    private val db = FirebaseFirestore.getInstance()
    private val campsitesCollection = db.collection("campsites")
    private val usersCollection = db.collection("users")

    private val reviewDB = ReviewDB()
    private val userDB = UserDB()
    private val campsiteDB = CampsiteDB()
    private val messageDB = MessageDB()
    private val lotteryDB = LotteryDB()
    private val reservationDB = ReservationDB()

    private val notificationDB = NotificationDB()
    private val adminScope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    /**
     * Gets a list of all users in the database
     */
    fun browseProfiles(
        onResult: (List<User>) -> Unit
    ) {
        usersCollection.get()
            .addOnSuccessListener { snapshot ->

                val users = snapshot.documents.mapNotNull { document ->
                    document.toObject(User::class.java)
                }

                onResult(users)
            }
    }

    /**
     * Removes a user and cleans up everything linked to them (US 03.02.01, US 03.07.01).
     * As an entrant: they leave every lottery waitlist, and their active reservations are
     * cancelled with the days given back to the campsite.
     * As an owner: their lotteries are deleted and their campsites are removed from the app.
     * Admins can be both (US 03.11.01), so every step always runs; a step with nothing to do does nothing.
     */
    fun removeProfile(
        user: User,
        onDeleted: () -> Unit = {}
    ) {
        // Entrant side: leave every waitlist so they can't be drawn as a winner
        lotteryDB.removeEntrantFromAllWaitlists(user.id)

        // Cancel their active reservations and free up those days
        reservationDB.cancelActiveReservations("entrantID", user.id) { reservation ->
            campsiteDB.releaseDates(reservation.campsiteID, reservation.startDate, reservation.endDate)
        }

        // Owner side: delete the lotteries they created
        lotteryDB.deleteLotteriesByOwner(user.id)

        // Remove every campsite they own (their own lotteries are already being deleted, so skip those)
        campsiteDB.getCampsitesByOwner(user.id) { campsites ->
            campsites.forEach { campsite ->
                removeCampsite(campsite, skipLotteriesOfOwner = user.id)
            }
        }

        userDB.deleteUser(user, onDeleted)
    }

    /**
     * Gets a list of all campsites in the database
     */
    fun browseCampsites(
        onResult: (List<Campsite>) -> Unit
    ) {
        campsiteDB.getAllCampsites(onResult)
    }

    /**
     * Removes a campsite and everything that depends on it (US 03.01.01).
     * It is taken out of every lottery (a lottery left with no campsites is deleted),
     * and its active reservations are cancelled.
     *
     * @param skipLotteriesOfOwner Lotteries of this owner are left alone. Used when that owner
     * is being removed, because their lotteries are deleted anyway.
     */
    fun removeCampsite(
        campsite: Campsite,
        skipLotteriesOfOwner: String = ""
    ) {
        campsiteDB.deleteCampsite(campsite)

        // Entrants can no longer see, join or win it
        lotteryDB.removeCampsiteFromAllLotteries(campsite.ID, skipLotteriesOfOwner)

        // Reservations for a campsite that no longer exists are cancelled
        reservationDB.cancelActiveReservations("campsiteID", campsite.ID)
    }
    /**
     * Gets the reviews of a campsite, newest first
     */
    fun browseReviews(
        campsiteID: String,
        onResult: (List<Review>) -> Unit
    ) {
        reviewDB.getReviewsByCampsite(campsiteID, onResult)
    }

    /**
     * Remove the star rating of a review that violates app policy.
     * The comment stays, but the rating no longer counts towards the campsite's average.
     */
    fun removeRating(
        review: Review,
        onResult: (Boolean) -> Unit
    ) {
        reviewDB.removeRating(review, onResult)
    }

    /**
     * Remove a review that violates app policy, along with its rating
     */
    fun removeReview(
        review: Review,
        onResult: (Boolean) -> Unit
    ) {
        reviewDB.removeReview(review, onResult)
    }

    /**
     * Watches every message in the database, for the admin message log.
     * Call remove() on the returned listener when the screen closes.
     */
    fun browseMessages(
        onResult: (List<Message>) -> Unit
    ): ListenerRegistration {
        return messageDB.listenToAllMessages(onResult)
    }

    /**
     * Watches every notification in the database, for the admin notification log.
     * Call remove() on the returned listener when the screen closes.
     */
    fun browseNotifications(
        onResult: (List<Notification>) -> Unit
    ): ListenerRegistration {
        return notificationDB.listenToAllNotifications(onResult)
    }

    /*
    The following functions browseImages and removeImage were generated with Antigravity, with prompt:
        "Implement browseImages and removeImage in AdminHandler to load campsite and user profile
        images and delete them from Firebase Storage and Firestore."
     */

    /**
     * Gets a list of all uploaded campsite and profile images in the database.
     */
    fun browseImages(
        onResult: (List<AdminImageItem>) -> Unit
    ) {
        var campsites: List<Campsite>? = null
        var profiles: List<User>? = null

        fun emitIfReady() {
            val loadedCampsites = campsites ?: return
            val loadedProfiles = profiles ?: return
            onResult(collectAdminImages(loadedCampsites, loadedProfiles))
        }

        campsitesCollection.get()
            .addOnSuccessListener { snapshot ->
                campsites = snapshot.documents.mapNotNull { document ->
                    document.toObject(Campsite::class.java)?.apply {
                        if (ID.isEmpty()) ID = document.id
                    }
                }
                emitIfReady()
            }
            .addOnFailureListener { exception ->
                Log.e("AdminHandler", "Failed to load campsites for images", exception)
                campsites = emptyList()
                emitIfReady()
            }

        usersCollection.get()
            .addOnSuccessListener { snapshot ->
                profiles = snapshot.documents.mapNotNull { document ->
                    document.toObject(User::class.java)?.apply {
                        if (id.isEmpty()) id = document.id
                    }
                }
                emitIfReady()
            }
            .addOnFailureListener { exception ->
                Log.e("AdminHandler", "Failed to load profiles for images", exception)
                profiles = emptyList()
                emitIfReady()
            }
    }

    /**
     * Removes an uploaded campsite or profile image from Firebase Storage and Firestore.
     */
    fun removeImage(
        imageItem: AdminImageItem,
        onRemoved: () -> Unit = {}
    ) {
        adminScope.launch {
            val imageUrl = imageItem.image.url
            if (!imageUrl.isNullOrBlank()) {
                deleteImageFromFirebase(imageUrl).onFailure { exception ->
                    Log.e("AdminHandler", "Failed to delete image from storage", exception)
                }
            }

            when (imageItem) {
                is AdminImageItem.CampsiteImage -> {
                    val campsiteId = imageItem.campsite.ID
                    if (campsiteId.isEmpty()) {
                        Log.e("AdminHandler", "Cannot remove image from campsite with empty ID")
                        withContext(Dispatchers.Main) { onRemoved() }
                        return@launch
                    }

                    val campsiteDoc = campsitesCollection.document(campsiteId)
                    db.runTransaction { transaction ->
                        val current = transaction.get(campsiteDoc).toObject(Campsite::class.java)
                        if (current != null) {
                            val updated = current.withoutImage(imageItem.image)
                            transaction.update(campsiteDoc, "images", updated.images)
                        }
                        null
                    }
                        .addOnSuccessListener { onRemoved() }
                        .addOnFailureListener { exception ->
                            Log.e("AdminHandler", "Failed to remove campsite image from Firestore", exception)
                            onRemoved()
                        }
                }

                is AdminImageItem.ProfileImageItem -> {
                    val userId = imageItem.user.id
                    if (userId.isEmpty()) {
                        Log.e("AdminHandler", "Cannot remove image from user with empty ID")
                        withContext(Dispatchers.Main) { onRemoved() }
                        return@launch
                    }

                    usersCollection.document(userId)
                        .update("imageData", null)
                        .addOnSuccessListener { onRemoved() }
                        .addOnFailureListener { exception ->
                            Log.e("AdminHandler", "Failed to remove profile image from Firestore", exception)
                            onRemoved()
                        }
                }
            }
        }
    }
}