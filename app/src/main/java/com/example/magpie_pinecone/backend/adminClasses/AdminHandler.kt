package com.example.magpie_pinecone.backend.adminClasses

import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.backend.notificationClasses.NotificationDB
import android.util.Log
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.UserClasses.UserDB
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.CampsiteDB
import com.google.firebase.firestore.FirebaseFirestore
import com.example.magpie_pinecone.backend.reviewClasses.Review
import com.example.magpie_pinecone.backend.reviewClasses.ReviewDB
import com.example.magpie_pinecone.backend.messageClasses.Message
import com.example.magpie_pinecone.backend.messageClasses.MessageDB
import com.google.firebase.firestore.ListenerRegistration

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

    private val notificationDB = NotificationDB()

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
     * Remove a user from the database
     */
    fun removeProfile(
        user: User,
        onDeleted: () -> Unit = {}
    ) {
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
     * Remove a campsite from the database
     */
    fun removeCampsite(campsite: Campsite) {
        campsiteDB.deleteCampsite(campsite)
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

    fun browseImages(): List<String> {
        TODO("Get a list of all images in the database")
    }

    fun removeImage(imageUrl: String) {
        TODO("Remove an image from the database")
    }
}