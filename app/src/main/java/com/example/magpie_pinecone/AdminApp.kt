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
import android.util.Log
import android.widget.Toast
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.UserClasses.UserDB
import com.example.magpie_pinecone.backend.adminClasses.AdminHandler
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.CampsiteDB
import com.example.magpie_pinecone.backend.deleteImageFromFirebase
import com.example.magpie_pinecone.backend.reviewClasses.Review
import com.example.magpie_pinecone.frontend.adminScreens.CampsiteBrowseScreen
import com.example.magpie_pinecone.frontend.adminScreens.CampsiteReviewsScreen
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.magpie_pinecone.frontend.adminScreens.EntrantViewScreen
import com.example.magpie_pinecone.frontend.adminScreens.OwnerViewScreen
import androidx.compose.runtime.DisposableEffect
import com.example.magpie_pinecone.backend.messageClasses.Message
import com.example.magpie_pinecone.backend.messageClasses.buildMessageLog
import com.example.magpie_pinecone.frontend.adminScreens.ImageBrowseScreen
import com.example.magpie_pinecone.frontend.adminScreens.MessageLogScreen
import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.backend.notificationClasses.buildNotificationLog
import com.example.magpie_pinecone.frontend.adminScreens.NotificationLogScreen
import com.example.magpie_pinecone.frontend.adminScreens.ProfileBrowseScreen
import com.example.magpie_pinecone.frontend.adminScreens.withoutImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AdminDestination(
    val route: String
) {
    HOME("adminHome"),
    CAMPSITES("browseCampsites"),
    PROFILES("browseProfiles"),
    IMAGES("browseImages"),
    NOTIFICATION_LOG("browseNotifications"),
    MESSAGE_LOG("browseMessages"),
    CAMPSITE_REVIEWS("adminCampsiteReviews")
}

/**
 * Which app the admin is using: their admin dashboard, or acting as an entrant or owner.
 */
enum class AdminViewMode {
    ADMIN,
    ENTRANT,
    OWNER
}

/**
 * Responsible for managing the overall flow of the screens that an Admin user sees and interacts with.
 * Stores persistent information pertaining to Admin screens.
 */
@Composable
fun AdminApp(androidId: String, onProfileDeleted: () -> Unit = {}) {
    val navController = rememberNavController()

    // Which app is showing. rememberSaveable keeps it when the phone rotates.
    var viewMode by rememberSaveable { mutableStateOf(AdminViewMode.ADMIN) }

    val context = LocalContext.current
    val adminHandler = remember { AdminHandler() }
    val campsiteDB = remember { CampsiteDB() }
    val userDB = remember { UserDB() }
    val coroutineScope = rememberCoroutineScope()

    var allCampsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var selectedCampsite by remember { mutableStateOf<Campsite?>(null) }  // Campsite whose reviews are open
    var campsiteReviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var profiles by remember { mutableStateOf<List<User>>(emptyList()) }

    // Reloads a campsite's reviews and its average rating (used when opening the screen and after removing)
    fun refreshCampsiteReviews(campsiteID: String) {
        adminHandler.browseReviews(campsiteID) { campsiteReviews = it }
        campsiteDB.readCampsite(campsiteID) { freshCampsite ->
            if (freshCampsite != null) {
                selectedCampsite = freshCampsite
            }
        }
    }

    // Show the admin dashboard, or the entrant/owner app when the admin is acting as one
    when (viewMode) {
        AdminViewMode.ENTRANT -> {
            EntrantViewScreen(
                androidId = androidId,
                onBackToAdmin = { viewMode = AdminViewMode.ADMIN },
                onProfileDeleted = onProfileDeleted
            )
        }

        AdminViewMode.OWNER -> {
            OwnerViewScreen(
                androidId = androidId,
                onBackToAdmin = { viewMode = AdminViewMode.ADMIN }
            )
        }

        AdminViewMode.ADMIN -> {
            Scaffold { paddingValues ->
                NavHost(
                    navController = navController,
                    startDestination = AdminDestination.HOME.route,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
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
                                viewMode = AdminViewMode.ENTRANT
                            },
                            onOwnerView = {
                                viewMode = AdminViewMode.OWNER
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
                            },
                            onDeleteCampsite = { campsite ->
                                adminHandler.removeCampsite(campsite)
                                adminHandler.browseCampsites { allCampsites = it }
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
                                campsiteReviews =
                                    emptyList()  // Don't flash the previous campsite's reviews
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
                        // Load every profile each time this screen is shown
                        LaunchedEffect(Unit) {
                            adminHandler.browseProfiles { profiles = it }
                        }

                        ProfileBrowseScreen(
                            profiles = profiles,
                            onBack = {
                                navController.popBackStack()
                            },
                            onProfileDelete = { profile ->
                                adminHandler.removeProfile(profile)
                                adminHandler.browseProfiles { profiles = it }
                            }
                        )
                    }
                    composable(AdminDestination.IMAGES.route) {
                        LaunchedEffect(Unit) {
                            adminHandler.browseCampsites { allCampsites = it }
                            adminHandler.browseProfiles { profiles = it }
                        }

                        ImageBrowseScreen(
                            onBack = {
                                navController.popBackStack()
                            },
                            campsites = allCampsites,
                            profiles = profiles,
                            onDeleteCampsiteImage = { campsite, image ->
                                val imageUrl = image.url
                                val updatedCampsite = campsite.withoutImage(image)
                                allCampsites = allCampsites.map {
                                    if ((campsite.ID.isNotEmpty() && it.ID == campsite.ID) || it === campsite) {
                                        updatedCampsite
                                    } else {
                                        it
                                    }
                                }
                                coroutineScope.launch {
                                    if (!imageUrl.isNullOrBlank()) {
                                        withContext(Dispatchers.IO) {
                                            deleteImageFromFirebase(imageUrl)
                                        }.onFailure { exception ->
                                            Log.e("AdminApp", "Failed to delete campsite image from storage", exception)
                                        }
                                    }
                                    campsiteDB.updateCampsite(updatedCampsite)
                                }
                            },
                            onDeleteProfileImage = { user ->
                                val imageUrl = user.imageData?.url
                                val updatedUser = user.withoutImage()
                                profiles = profiles.map {
                                    if ((user.id.isNotEmpty() && it.id == user.id) || it === user) {
                                        updatedUser
                                    } else {
                                        it
                                    }
                                }
                                coroutineScope.launch {
                                    if (!imageUrl.isNullOrBlank()) {
                                        withContext(Dispatchers.IO) {
                                            deleteImageFromFirebase(imageUrl)
                                        }.onFailure { exception ->
                                            Log.e("AdminApp", "Failed to delete profile image from storage", exception)
                                        }
                                    }
                                    userDB.updateUser(updatedUser)
                                }
                            }
                        )
                    }
                    composable(AdminDestination.NOTIFICATION_LOG.route) {
                        var allNotifications by remember { mutableStateOf<List<Notification>>(emptyList()) }
                        var notificationUserNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

                        // Load every user once, so the log can show names instead of IDs
                        LaunchedEffect(Unit) {
                            adminHandler.browseProfiles { users ->
                                notificationUserNames = users.associate { it.id to it.name }
                            }
                        }

                        // Listen for new notifications while this screen is open, and stop when it closes
                        DisposableEffect(Unit) {
                            val listener = adminHandler.browseNotifications { notifications ->
                                allNotifications = notifications
                            }
                            onDispose {
                                listener.remove()
                            }
                        }

                        // Only rebuild the log when the notifications or names change
                        val logEntries = remember(allNotifications, notificationUserNames) {
                            buildNotificationLog(allNotifications, notificationUserNames)
                        }

                        NotificationLogScreen(
                            entries = logEntries,
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(AdminDestination.MESSAGE_LOG.route) {
                        var allMessages by remember { mutableStateOf<List<Message>>(emptyList()) }
                        var campsitesByID by remember { mutableStateOf<Map<String, Campsite>>(emptyMap()) }
                        var userNames by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

                        // Load every campsite and user once, so the log can show names
                        LaunchedEffect(Unit) {
                            adminHandler.browseCampsites { campsites ->
                                campsitesByID = campsites.associateBy { it.ID }
                            }
                            adminHandler.browseProfiles { users ->
                                userNames = users.associate { it.id to it.name }
                            }
                        }

                        // Listen for new messages while this screen is open, and stop when it closes
                        DisposableEffect(Unit) {
                            val listener = adminHandler.browseMessages { messages ->
                                allMessages = messages
                            }
                            onDispose {
                                listener.remove()
                            }
                        }

                        // Only rebuild the log when the messages, campsites or names change
                        val logEntries = remember(allMessages, campsitesByID, userNames) {
                            buildMessageLog(allMessages, campsitesByID, userNames)
                        }

                        MessageLogScreen(
                            entries = logEntries,
                            onBack = {
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}