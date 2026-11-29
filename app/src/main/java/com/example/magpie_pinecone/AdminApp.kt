package com.example.magpie_pinecone

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.magpie_pinecone.frontend.adminScreens.AdminHomeScreen
import com.example.magpie_pinecone.ui.components.ComingSoonScreen
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.magpie_pinecone.backend.adminClasses.AdminHandler
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.CampsiteDB
import com.example.magpie_pinecone.backend.reviewClasses.Review
import com.example.magpie_pinecone.frontend.adminScreens.CampsiteBrowseScreen
import com.example.magpie_pinecone.frontend.adminScreens.CampsiteReviewsScreen

enum class AdminDestination(
    val route: String
) {
    HOME("adminHome"),
    CAMPSITES("browseCampsites"),
    PROFILES("browseProfiles"),
    IMAGES("browseImages"),
    NOTIFICATION_LOG("browseNotifications"),
    MESSAGE_LOG("browseMessages"),
    USE_AS_ENTRANT("adminEntrantView"),
    USE_AS_OWNER("adminOwnerView"),
    CAMPSITE_REVIEWS("adminCampsiteReviews")
}

@Composable
fun AdminApp(androidId: String) {
    val navController = rememberNavController()

    val context = LocalContext.current
    val adminHandler = remember { AdminHandler() }
    val campsiteDB = remember { CampsiteDB() }

    var allCampsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var selectedCampsite by remember { mutableStateOf<Campsite?>(null) }  // Campsite whose reviews are open
    var campsiteReviews by remember { mutableStateOf<List<Review>>(emptyList()) }

    // Reloads a campsite's reviews and its average rating (used when opening the screen and after removing)
    fun refreshCampsiteReviews(campsiteID: String) {
        adminHandler.browseReviews(campsiteID) { campsiteReviews = it }
        campsiteDB.readCampsite(campsiteID) { freshCampsite ->
            if (freshCampsite != null) {
                selectedCampsite = freshCampsite
            }
        }
    }


    Scaffold { paddingValues ->
        NavHost(
            navController = navController,
            startDestination = AdminDestination.HOME.route,
            modifier = Modifier.fillMaxSize().padding(paddingValues)
        ) {
            composable(AdminDestination.HOME.route) {
                AdminHomeScreen(
                    onCampsiteBrowse = {
                        navController.navigate(AdminDestination.CAMPSITES.route)
                    },
                    onProfileBrowse = {
                        navController.navigate(AdminDestination.PROFILES.route)
                    },
                    onImageBrowse = {
                        navController.navigate(AdminDestination.IMAGES.route)
                    },
                    onNotificationLog = {
                        navController.navigate(AdminDestination.NOTIFICATION_LOG.route)
                    },
                    onMessageLog = {
                        navController.navigate(AdminDestination.MESSAGE_LOG.route)
                    },
                    onEntrantView = {
                        navController.navigate(AdminDestination.USE_AS_ENTRANT.route)
                    },
                    onOwnerView = {
                        navController.navigate(AdminDestination.USE_AS_OWNER.route)
                    }
                )
            }
            composable(AdminDestination.CAMPSITES.route) {
                // Load every campsite each time this screen is shown
                LaunchedEffect(Unit) {
                    adminHandler.browseCampsites { allCampsites = it }
                }

                CampsiteBrowseScreen(
                    campsites = allCampsites,
                    onBack = {
                        navController.popBackStack()
                    },
                    onCampsiteClick = { campsite ->
                        selectedCampsite = campsite
                        navController.navigate(AdminDestination.CAMPSITE_REVIEWS.route)
                    }
                )
            }
            composable(AdminDestination.CAMPSITE_REVIEWS.route) {
                val campsite = selectedCampsite

                if (campsite == null) {
                    // No campsite was picked, so go back to the list
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    // Runs each time this screen is shown
                    LaunchedEffect(campsite.ID) {
                        campsiteReviews = emptyList()  // Don't flash the previous campsite's reviews
                        refreshCampsiteReviews(campsite.ID)
                    }

                    CampsiteReviewsScreen(
                        campsite = campsite,
                        reviews = campsiteReviews,
                        onBack = {
                            navController.popBackStack()
                        },
                        onRemoveRating = { review ->
                            adminHandler.removeRating(review) { success ->
                                if (success) {
                                    refreshCampsiteReviews(campsite.ID)  // Show the new average
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Couldn't remove the rating. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onRemoveReview = { review ->
                            adminHandler.removeReview(review) { success ->
                                if (success) {
                                    refreshCampsiteReviews(campsite.ID)  // Review disappears from the list
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Couldn't remove the review. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    )
                }
            }

            composable(AdminDestination.PROFILES.route) {
                ComingSoonScreen(
                    title = "Browse Pinecone Profiles",
                    onBack = {
                        navController.popBackStack()
                    }
                )
                TODO("Create and link ProfileBrowseScreen")
            }
            composable(AdminDestination.IMAGES.route) {
                ComingSoonScreen(
                    title = "Browse Pinecone Images",
                    onBack = {
                        navController.popBackStack()
                    }
                )
                TODO("Create and link ImageBrowseScreen")
            }
            composable(AdminDestination.NOTIFICATION_LOG.route) {
                ComingSoonScreen(
                    title = "Notification Log",
                    onBack = {
                        navController.popBackStack()
                    }
                )
                TODO("Create and link NotificationLogScreen")
            }
            composable(AdminDestination.MESSAGE_LOG.route) {
                ComingSoonScreen(
                    title = "Message Log",
                    onBack = {
                        navController.popBackStack()
                    }
                )
                TODO("Create and link MessageLogScreen")
            }
            composable(AdminDestination.USE_AS_ENTRANT.route) {
                ComingSoonScreen(
                    title = "Entrant View",
                    onBack = {
                        navController.popBackStack()
                    }
                )
                TODO("Create and link EntrantViewScreen")
            }
            composable(AdminDestination.USE_AS_OWNER.route) {
                ComingSoonScreen(
                    title = "Owner View",
                    onBack = {
                        navController.popBackStack()
                    }
                )
                TODO("Create and link OwnerViewScreen")
            }
        }
    }
}