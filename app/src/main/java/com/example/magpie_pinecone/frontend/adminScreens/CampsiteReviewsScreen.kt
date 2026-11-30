package com.example.magpie_pinecone.frontend.adminScreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.reviewClasses.Review
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.components.ReviewCard
import com.example.magpie_pinecone.ui.components.StarRating
import com.example.magpie_pinecone.ui.theme.DeclineRed
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import java.util.Date

/*
 * CampsiteReviewsScreen.kt contains all relevant functions for an admin moderating a campsite's reviews.
 *
 * Composable Functions:
 * CampsiteReviewsScreen displays a campsite's reviews with buttons to remove a rating or a whole review.
 * AdminReviewButtons displays the "Remove rating" and "Remove review" buttons under one review.
 * CampsiteReviewsScreenPreview displays a preview of CampsiteReviewsScreen for reference.
 */

/**
 * Shows an admin every review of a campsite, newest first.
 * The admin can remove a rating (US 03.09.01) or a whole review (US 03.10.01),
 * and is asked to confirm before anything is removed.
 *
 * @param campsite The campsite whose reviews are shown.
 * @param reviews The reviews of this campsite, newest first.
 * @param onBack Returns to the previous screen.
 * @param onRemoveRating Called after the admin confirms removing a review's rating.
 * @param onRemoveReview Called after the admin confirms removing a whole review.
 */
@Composable
fun CampsiteReviewsScreen(
    campsite: Campsite,
    reviews: List<Review>,
    onBack: () -> Unit,
    onRemoveRating: (Review) -> Unit,
    onRemoveReview: (Review) -> Unit
) {
    // The review waiting for the admin to confirm (null = no dialog showing)
    var ratingToRemove by remember { mutableStateOf<Review?>(null) }
    var reviewToRemove by remember { mutableStateOf<Review?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        PineconeTopBar(
            title = campsite.name.ifBlank { "Unnamed campsite" },
            onBack = onBack
        )

        // Average rating, so the admin can see it change after removing a rating
        StarRating(
            rating = campsite.rating,
            ratingCount = campsite.ratingCount
        )

        // Campsite details, so the admin can see what they are moderating (US 03.04.01)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Location: ${campsite.location.ifBlank { "Not given" }}",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            text = "Price: \$${String.format("%.2f", campsite.price)} per night  ·  Max ${campsite.maxOccupancy} guests",
            style = MaterialTheme.typography.bodyMedium
        )
        if (campsite.tags.isNotEmpty()) {
            Text(
                text = "Tags: ${campsite.tags.joinToString(", ")}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (campsite.description.isNotBlank()) {
            Text(
                text = campsite.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (reviews.isEmpty()) {
            Text(
                text = "No reviews yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(reviews) { review ->
                    ReviewCard(
                        reviewerName = review.entrantName,
                        date = review.createdAt,
                        rating = review.rating,
                        comment = review.comment,
                        trailingContent = {
                            AdminReviewButtons(
                                hasRating = review.rating > 0,
                                onRemoveRating = { ratingToRemove = review },
                                onRemoveReview = { reviewToRemove = review }
                            )
                        }
                    )
                }
            }
        }
    }

    // Ask the admin to confirm before removing a rating
    ratingToRemove?.let { toRemove ->
        AlertDialog(
            onDismissRequest = { ratingToRemove = null },
            title = { Text("Remove rating?") },
            text = { Text("This ${toRemove.rating}-star rating will no longer count towards the campsite's average. The written review stays.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveRating(toRemove)
                        ratingToRemove = null
                    }
                ) {
                    Text("Yes, remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { ratingToRemove = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Ask the admin to confirm before removing a whole review
    reviewToRemove?.let { toRemove ->
        AlertDialog(
            onDismissRequest = { reviewToRemove = null },
            title = { Text("Remove review?") },
            text = { Text("${toRemove.entrantName}'s review will be removed from this campsite. This can't be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRemoveReview(toRemove)
                        reviewToRemove = null
                    }
                ) {
                    Text("Yes, remove")
                }
            },
            dismissButton = {
                TextButton(onClick = { reviewToRemove = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * The red remove buttons under one review, lined up on the right.
 * "Remove rating" is hidden when the rating was already removed.
 *
 * @param hasRating Whether the review still has a star rating.
 * @param onRemoveRating Called when the admin presses "Remove rating".
 * @param onRemoveReview Called when the admin presses "Remove review".
 */
@Composable
private fun AdminReviewButtons(
    hasRating: Boolean,
    onRemoveRating: () -> Unit,
    onRemoveReview: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        if (hasRating) {
            TextButton(onClick = onRemoveRating) {
                Text(text = "Remove rating", color = DeclineRed)
            }
        }
        TextButton(onClick = onRemoveReview) {
            Text(text = "Remove review", color = DeclineRed)
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun CampsiteReviewsScreenPreview() {
    MagpiepineconeTheme {
        CampsiteReviewsScreen(
            campsite = Campsite(
                name = "Sample Campsite",
                rating = 3.0,
                ratingCount = 2
            ),
            reviews = listOf(
                Review(
                    entrantName = "Happy Person",
                    rating = 5,
                    comment = "This is the best campsite ever!",
                    createdAt = Date()
                ),
                Review(
                    entrantName = "Spam Person",
                    rating = 1,
                    comment = "Buy cheap stuff at my website!!!",
                    createdAt = Date()
                )
            ),
            onBack = { },
            onRemoveRating = { },
            onRemoveReview = { }
        )
    }
}