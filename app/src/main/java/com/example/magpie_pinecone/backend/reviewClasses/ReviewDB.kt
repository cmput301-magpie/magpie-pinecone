package com.example.magpie_pinecone.backend.reviewClasses

import android.util.Log
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Date

/**
 * Provides actions for managing a review in the Firestore reviews collection.
 * Used in Admin, Owner and Entrant workflows.
 */
class ReviewDB {
    private val db = FirebaseFirestore.getInstance()
    private val reviewCollection = db.collection("reviews")
    private val campsiteCollection = db.collection("campsites")

    /**
     * Saves [review] to the database and updates the campsite's average rating in one transaction.
     * If the entrant already reviewed this campsite, the old review is replaced and only the
     * difference in rating is added to the total. [onResult] receives true on success, false on failure.
     */
    fun submitReview(review: Review, onResult: (Boolean) -> Unit) {
        // Review must have a campsiteID and entrantID associated with it. Prevent submitting if either is missing!
        if (review.campsiteID.isEmpty() || review.entrantID.isEmpty()) {
            Log.e("ReviewDB", "Cannot submit review without campsite and entrant IDs")
            onResult(false)
            return
        }

        // Review IDs are in the format "[campsiteID]_[entrantID]" for easy reference
        // Each entrant can only have one review per campsite
        review.ID = "${review.campsiteID}_${review.entrantID}"
        review.createdAt = Date()  // Review created at current date

        val reviewDoc = reviewCollection.document(review.ID)
        val campsiteDoc = campsiteCollection.document(review.campsiteID)

        db.runTransaction { transaction ->
            val old = transaction.get(reviewDoc).toObject(Review::class.java)
            val campsite = transaction.get(campsiteDoc)

            var total = updatedRatingTotal(
                total = (campsite.getLong("ratingTotal") ?: 0L).toInt(),
                newRating = review.rating,
                oldRating = old?.rating
            )
            var count = updatedRatingCount(
                count = (campsite.getLong("ratingCount") ?: 0L).toInt(),
                // A review whose rating an admin removed (rating 0) isn't counted, so rating it again counts as new
                isNewReview = old == null || old.rating == 0
            )

            transaction.set(reviewDoc, review)
            transaction.update(
                campsiteDoc,
                mapOf(
                    "ratingTotal" to total,
                    "ratingCount" to count,
                    "rating" to averageRating(total, count)
                )
            )
            null
        }
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { e ->
                Log.e("ReviewDB", "Failed to submit review", e)
                onResult(false)
            }
    }

    /**
     * Fetches the reviews of a [campsiteID], newest first.
     */
    fun getReviewsByCampsite(campsiteID: String, onResult: (List<Review>) -> Unit) {
        reviewCollection
            .whereEqualTo("campsiteID", campsiteID)
            .get()
            .addOnSuccessListener { snapshot ->

                val reviews = snapshot.documents
                    .mapNotNull { it.toObject(Review::class.java) }
                    .sortedByDescending { it.createdAt }

                onResult(reviews)
            }
            .addOnFailureListener { e ->
                Log.e("ReviewDB", "Failed to read reviews", e)
                onResult(emptyList())
            }
    }

    /**
     * Fetches the review [entrantID] wrote for [campsiteID], or null if there isn't one.
     * Used to fill the form when the entrant edits their review.
     */
    fun getReview(campsiteID: String, entrantID: String, onResult: (Review?) -> Unit) {
        reviewCollection.document("${campsiteID}_$entrantID").get()
            .addOnSuccessListener { snapshot ->
                onResult(if (snapshot.exists()) snapshot.toObject(Review::class.java) else null)
            }
            .addOnFailureListener { e ->
                Log.e("ReviewDB", "Failed to read review", e)
                onResult(null)
            }
    }

    /**
     * Removes the star rating from [review] but keeps its written comment.
     * The rating is taken out of the campsite's average in the same transaction.
     * A rating of 0 means "no rating" (real ratings are 1 to 5).
     * [onResult] receives true on success, false on failure.
     */
    fun removeRating(review: Review, onResult: (Boolean) -> Unit) {
        val reviewDoc = reviewCollection.document(review.ID)
        val campsiteDoc = campsiteCollection.document(review.campsiteID)

        db.runTransaction { transaction ->
            // Firestore needs every read in a transaction to happen before any write
            val current = transaction.get(reviewDoc).toObject(Review::class.java)
            val campsite = transaction.get(campsiteDoc)

            // Only remove it if the review still exists and still has a rating
            if (current != null && current.rating > 0) {
                val total = ratingTotalAfterRemoval(
                    total = (campsite.getLong("ratingTotal") ?: 0L).toInt(),
                    removedRating = current.rating
                )
                val count = ratingCountAfterRemoval(
                    count = (campsite.getLong("ratingCount") ?: 0L).toInt()
                )

                transaction.update(reviewDoc, "rating", 0)
                transaction.update(
                    campsiteDoc,
                    mapOf(
                        "ratingTotal" to total,
                        "ratingCount" to count,
                        "rating" to averageRating(total, count)
                    )
                )
            }
            null
        }
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { e ->
                Log.e("ReviewDB", "Failed to remove rating", e)
                onResult(false)
            }
    }

    /**
     * Deletes [review] completely. If it still had a rating, that rating is also
     * taken out of the campsite's average in the same transaction.
     * [onResult] receives true on success, false on failure.
     */
    fun removeReview(review: Review, onResult: (Boolean) -> Unit) {
        val reviewDoc = reviewCollection.document(review.ID)
        val campsiteDoc = campsiteCollection.document(review.campsiteID)

        db.runTransaction { transaction ->
            // Firestore needs every read in a transaction to happen before any write
            val current = transaction.get(reviewDoc).toObject(Review::class.java)
            val campsite = transaction.get(campsiteDoc)

            // Only do something if the review still exists
            if (current != null) {
                // Only change the average if the rating wasn't already removed
                if (current.rating > 0) {
                    val total = ratingTotalAfterRemoval(
                        total = (campsite.getLong("ratingTotal") ?: 0L).toInt(),
                        removedRating = current.rating
                    )
                    val count = ratingCountAfterRemoval(
                        count = (campsite.getLong("ratingCount") ?: 0L).toInt()
                    )

                    transaction.update(
                        campsiteDoc,
                        mapOf(
                            "ratingTotal" to total,
                            "ratingCount" to count,
                            "rating" to averageRating(total, count)
                        )
                    )
                }
                transaction.delete(reviewDoc)
            }
            null
        }
            .addOnSuccessListener { onResult(true) }
            .addOnFailureListener { e ->
                Log.e("ReviewDB", "Failed to remove review", e)
                onResult(false)
            }
    }
}

/**
 * Creates the document ID of a review for easy readability. There is one review per entrant
 * per campsite, so posting again edits the existing review instead of adding a second one.
 */
internal fun reviewDocumentId(campsiteID: String, entrantID: String): String {
    return "${campsiteID}_$entrantID"
}

/**
 * The new sum of all review ratings after a review is posted.
 * A new review ([oldRating] is null) adds its rating. An edited review swaps its old rating
 * for the new one.
 */
internal fun updatedRatingTotal(total: Int, newRating: Int, oldRating: Int?): Int {
    return total + newRating - (oldRating ?: 0)
}

/**
 * The new number of reviews after a review is posted.
 * Only a brand new review raises the count; editing a review leaves it the same.
 */
internal fun updatedRatingCount(count: Int, isNewReview: Boolean): Int {
    return if (isNewReview) count + 1 else count
}

/**
 * The average rating, or 0.0 when there are no reviews (avoids dividing by zero).
 */
internal fun averageRating(total: Int, count: Int): Double {
    return if (count == 0) 0.0 else total.toDouble() / count
}

/**
 * The new sum of all review ratings after an admin removes a rating.
 */
internal fun ratingTotalAfterRemoval(total: Int, removedRating: Int): Int {
    return total - removedRating
}

/**
 * The new number of ratings after an admin removes one. Never goes below 0.
 */
internal fun ratingCountAfterRemoval(count: Int): Int {
    return if (count > 0) count - 1 else 0
}
