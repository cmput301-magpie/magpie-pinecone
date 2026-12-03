package com.example.magpie_pinecone

import android.widget.Toast
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.UserClasses.UserDB
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.CampsiteDB
import com.example.magpie_pinecone.backend.entrantClasses.Entrant
import com.example.magpie_pinecone.backend.entrantClasses.EntrantHandler
import com.example.magpie_pinecone.backend.lotteryClasses.Lottery
import com.example.magpie_pinecone.backend.lotteryClasses.LotteryDB
import com.example.magpie_pinecone.backend.lotteryClasses.confirmedCampsites
import com.example.magpie_pinecone.backend.lotteryClasses.isBookingOpen
import com.example.magpie_pinecone.backend.lotteryClasses.isRegistrationOpen
import com.example.magpie_pinecone.backend.lotteryClasses.isWaitlistFull
import com.example.magpie_pinecone.backend.lotteryClasses.pickLotteryForCampsite
import com.example.magpie_pinecone.backend.messageClasses.Message
import com.example.magpie_pinecone.backend.messageClasses.MessageDB
import com.example.magpie_pinecone.backend.notificationClasses.EntrantNotificationController
import com.example.magpie_pinecone.backend.notificationClasses.NotificationDB
import com.example.magpie_pinecone.backend.notificationClasses.formatDateRange
import com.example.magpie_pinecone.backend.reservationClasses.Reservation
import com.example.magpie_pinecone.backend.reservationClasses.ReservationDB
import com.example.magpie_pinecone.backend.reviewClasses.Review
import com.example.magpie_pinecone.backend.reviewClasses.ReviewDB
import com.example.magpie_pinecone.frontend.entrantScreens.AppPolicyGuidelinesScreen
import com.example.magpie_pinecone.frontend.entrantScreens.AppearanceScreen
import com.example.magpie_pinecone.frontend.entrantScreens.CampsiteDetailsScreen
import com.example.magpie_pinecone.frontend.entrantScreens.CampsitePickerDialog
import com.example.magpie_pinecone.frontend.entrantScreens.CampsiteReserveScreen
import com.example.magpie_pinecone.frontend.entrantScreens.CampsiteResultScreen
import com.example.magpie_pinecone.frontend.entrantScreens.EditProfileScreen
import com.example.magpie_pinecone.frontend.entrantScreens.EntrantHomeScreen
import com.example.magpie_pinecone.frontend.entrantScreens.EntrantNotificationsScreen
import com.example.magpie_pinecone.frontend.entrantScreens.EntrantViewReservationsScreen
import com.example.magpie_pinecone.frontend.entrantScreens.NotificationSettingsScreen
import com.example.magpie_pinecone.frontend.entrantScreens.ProfileScreen
import com.example.magpie_pinecone.frontend.entrantScreens.ScanQRCodeScreen
import com.example.magpie_pinecone.frontend.entrantScreens.SearchCampsiteScreen
import com.example.magpie_pinecone.frontend.entrantScreens.SettingsScreen
import com.example.magpie_pinecone.frontend.entrantScreens.WriteReviewScreen
import com.example.magpie_pinecone.frontend.userScreens.ConversationScreen
import com.example.magpie_pinecone.ui.components.ComingSoonScreen
import com.example.magpie_pinecone.ui.theme.AppearanceSettings
import kotlinx.serialization.Serializable

/*
 * EntrantApp.kt contains all relevant functions for navigating between entrant screens.
 * Additionally, EntrantApp.kt stores persistent data for use across entrant screens.
 *
 * Composable Functions:
 * EntrantApp handles navigation and data persistence across entrant screens.
 */

/**
 * The 4 tabs of the bottom navigation bar, matching Figma: Home, Search, Settings, Scan QR.
 */
enum class EntrantDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("entrantHome", "Home", Icons.Filled.Menu),
    SEARCH("searchCampsite", "Search", Icons.Filled.Search),
    SETTINGS("entrantSettings", "Settings", Icons.Filled.Settings),
    SCAN_QR("entrantScanQr", "Scan QR", Icons.Filled.QrCodeScanner)
}

// Objects to represent routes
@Serializable
object AppPolicyGuidelines

@Serializable
object CampsiteDetails

@Serializable
object CampsiteReserve

@Serializable
object CampsiteResult

@Serializable
object Profile

@Serializable
object EntrantViewReservations

@Serializable
object EditProfile

@Serializable
object NotificationSettings

@Serializable
object Appearance

@Serializable
object EntrantNotifications

@Serializable
object ComingSoon

@Serializable
object WriteReview


@Serializable
object MessageOwner

/**
 * Responsible for managing the overall flow of the screens that an Entrant user sees and interacts with.
 * Stores persistent information pertaining to Entrant screens.
 */
@Composable
fun EntrantApp(androidId: String, onProfileDeleted: () -> Unit) {
    val navController = rememberNavController()

    val context = LocalContext.current

    var selectedCampsite by remember {
        mutableStateOf<Campsite?>(null)
    }

    // What the result screen should say (reserved or cancelled)
    var resultTitle by remember { mutableStateOf("Campsite Reserved") }
    var resultMessage by remember { mutableStateOf("") }
    var resultCampsite by remember { mutableStateOf<Campsite?>(null) }  // Campsite shown on the result screen
    var resultReservation by remember { mutableStateOf<Reservation?>(null) } // Reservation to be downloaded on result screen

    // The lottery the entrant is reserving from (used to check the booking period and to decline)
    var lotteryToReserve by remember { mutableStateOf<Lottery?>(null) }

    // Multiple-campsite lottery waiting for the entrant to pick a campsite (null = no dialog)
    var lotteryToPick by remember { mutableStateOf<Lottery?>(null) }
    var pickingToReserve by remember { mutableStateOf(false) }   // true = Reserve, false = Details

    var campsiteToReserve by remember {
        mutableStateOf<Campsite?>(null)
    }

    val userDB = remember { UserDB() }
    var curUser by remember {
        mutableStateOf<User?>(null)
    }

    var curEntrant by remember {
        mutableStateOf<Entrant?>(null)
    }

    var receiveNotifications by remember {
        mutableStateOf(true)
    }

    var savingNotificationPreference by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(Unit) {
        userDB.readUser(androidId) { fetchedUser ->
            curUser = fetchedUser
        }

        userDB.readEntrant(androidId) { fetchedEntrant ->
            curEntrant = fetchedEntrant

            // Load the saved notification preference
            if (fetchedEntrant != null) {
                receiveNotifications = !fetchedEntrant.notifOptOut
            }
        }
    }

    val campsiteDB = remember { CampsiteDB() }
    val lotteryDB = remember { LotteryDB() }
    val reservationDB = remember { ReservationDB() }
    val reviewDB = remember { ReviewDB() }
    val entrantHandler = remember { EntrantHandler() }
    val messageDB = remember { MessageDB() }

    // Message Variables: the reservation whose conversation is open, and its campsite's name
    var reservationToMessage by remember { mutableStateOf<Reservation?>(null) }
    var messageCampsiteName by remember { mutableStateOf("") }

    var lotteries by remember {
        mutableStateOf<List<Lottery>>(emptyList())
    }

    // Tracking the current screen on top of the back stack.
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    // Reservation Variables
    var activeReservations by remember {
        mutableStateOf<List<Reservation>>(emptyList())
    }

    // Review Variables for campsite on details screen
    var campsiteReviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var curEntrantReview by remember { mutableStateOf<Review?>(null) }  // The entrant's own review, if any
    var canReview by remember { mutableStateOf(false) }  // Whether the entrant has reserved the campsite

    // NavigationSuiteScaffold picks an appropriate nav layout for the screen size.
    // Screen is vertical (i.e. phone screen) -> bottom navbar
    // Screen is horizontal (i.e. tablet screen) -> sidebar
    // Figma shows no nav bar on the Campsite Details and Reserve screens.
    val hideNavBar =
        currentDestination?.hasRoute(CampsiteDetails::class) == true ||
                currentDestination?.hasRoute(CampsiteReserve::class) == true ||
                currentDestination?.hasRoute(WriteReview::class) == true ||
                currentDestination?.hasRoute(MessageOwner::class) == true
    NavigationSuiteScaffold(
        layoutType = if (hideNavBar) {
            NavigationSuiteType.None
        } else {
            NavigationSuiteType.NavigationBar
        },
        navigationSuiteItems = {
            EntrantDestination.entries.forEach { destination ->
                item(
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null
                        )
                    },
                    label = {
                        Text(destination.label)
                    },
                    selected = currentDestination?.hierarchy
                        ?.any { it.route == destination.route } == true ||
                            (destination == EntrantDestination.HOME &&
                                    currentDestination?.hasRoute(EntrantNotifications::class) == true) ||
                            (destination == EntrantDestination.SETTINGS &&
                                    (currentDestination?.hasRoute(NotificationSettings::class) == true || currentDestination?.hasRoute(Appearance::class) == true)),
                    onClick = {
                        navController.navigate(destination.route) {
                            popUpTo(EntrantDestination.HOME.route) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    }
                )
            }
        }
    ) {
        NavHost(
            navController = navController,
            startDestination = EntrantDestination.HOME.route
        ) {
            composable(EntrantDestination.HOME.route) {
                // Runs every time the home screen is shown
                LaunchedEffect(Unit) {
                    lotteryDB.getLotteriesByEntrant(
                        entrantId = androidId
                    ) {
                        lotteries = it
                    }
                }

                EntrantHomeScreen(
                    lotteryDB = lotteryDB,
                    onMyReservations = {
                        navController.navigate(
                            route = EntrantViewReservations
                        )
                    },
                    onNotifications = {
                        navController.navigate(EntrantNotifications) { launchSingleTop = true }
                    },
                    curEntrant = curEntrant,
                    onLotteryDetails = { lottery ->
                        // Only campsites whose owners agreed to the lottery (US 02.04.08)
                        val campsites = confirmedCampsites(lottery)

                        if (campsites.size > 1) {
                            // Let the entrant see every campsite in the lottery and pick one
                            pickingToReserve = false
                            lotteryToPick = lottery
                        } else if (campsites.size == 1) {
                            selectedCampsite = campsites[0]
                            navController.navigate(CampsiteDetails)
                        }
                    },
                    onReserveLottery = { lottery ->
                        val campsites = confirmedCampsites(lottery)

                        if (!isBookingOpen(lottery)) {
                            // Winners can only reserve during the booking period (US 02.04.04)
                            Toast.makeText(
                                context,
                                "You can only reserve during the booking period: " +
                                        formatDateRange(lottery.bookingStartDate, lottery.bookingEndDate),
                                Toast.LENGTH_LONG
                            ).show()
                        } else if (campsites.size > 1) {
                            // Winner of a multiple-campsite lottery picks which campsite (US 01.04.02)
                            pickingToReserve = true
                            lotteryToPick = lottery
                        } else if (campsites.size == 1) {
                            lotteryToReserve = lottery
                            campsiteToReserve = campsites[0]
                            navController.navigate(CampsiteReserve)
                        }
                    },
                    onLeaveLottery = { lottery ->
                        if (curEntrant != null) {
                            lotteryDB.removeEntrant(
                                lottery,
                                curEntrant!!
                            )

                        }
                    }
                )
                // Campsite picker for multiple-campsite lotteries
                val pickLottery = lotteryToPick
                if (pickLottery != null) {
                    CampsitePickerDialog(
                        title = if (pickingToReserve) "Which campsite do you want to reserve?" else "Campsites in this lottery",
                        campsites = confirmedCampsites(pickLottery),
                        onCampsitePicked = { campsite ->
                            lotteryToPick = null
                            if (pickingToReserve) {
                                lotteryToReserve = pickLottery
                                campsiteToReserve = campsite
                                navController.navigate(CampsiteReserve)
                            } else {
                                selectedCampsite = campsite
                                navController.navigate(CampsiteDetails)
                            }
                        },
                        onDismiss = { lotteryToPick = null }
                    )
                }
            }

            composable<EntrantNotifications> {
                key(androidId) {
                    val controller = remember {
                        EntrantNotificationController(NotificationDB()::getReceivedNotifications)
                    }
                    val inbox by controller.state.collectAsState()
                    var attempt by remember { mutableStateOf(0) }

                    LaunchedEffect(attempt) {
                        controller.load(androidId)
                    }
                    EntrantNotificationsScreen(
                        state = inbox,
                        onRetry = { attempt++ },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable<AppPolicyGuidelines> {
                AppPolicyGuidelinesScreen {
                    navController.popBackStack()
                }
            }

            composable(EntrantDestination.SEARCH.route) {
                SearchCampsiteScreen(
                    navController = navController,
                    onCampsiteClick = { campsite ->
                        selectedCampsite = campsite
                        navController.navigate(CampsiteDetails)
                    }
                )
            }

            composable<CampsiteDetails> {
                val campsite = selectedCampsite

                if (campsite == null) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    var lottery by remember {
                        mutableStateOf<Lottery?>(null)
                    }
                    var waitlistCount by remember {
                        mutableStateOf<Int?>(null)  // null = not loaded yet or unknown
                    }

                    LaunchedEffect(campsite) {
                        // Search every lottery, not just the campsite owner's, so a lottery
                        // shared between owners is found from any of its campsites (US 02.04.08)
                        lotteryDB.getAllLotteries {
                            // Only lotteries where this campsite's owner has agreed to take part (US 02.04.08)
                            val agreed = it.filter { lottery ->
                                confirmedCampsites(lottery).any { c -> c.ID == campsite.ID }
                            }
                            lottery = pickLotteryForCampsite(agreed, campsite.ID)
                        }
                    }

                    // Once the lottery is loaded, count the lottery waitlist
                    LaunchedEffect(lottery?.id) {
                        waitlistCount = null
                        val currentLottery = lottery
                        if (currentLottery != null) {
                            lotteryDB.getWaitlistCount(currentLottery.id) { waitlistCount = it }
                        }
                    }

                    // Runs each time the CampsiteDetails screen is shown, updating reviews and rating avg
                    LaunchedEffect(campsite.ID) {
                        campsiteReviews = emptyList()  // Don't flash the previous campsite's reviews
                        curEntrantReview = null
                        canReview = false

                        reviewDB.getReviewsByCampsite(campsite.ID) { campsiteReviews = it }
                        reviewDB.getReview(campsite.ID, androidId) { curEntrantReview = it }
                        reservationDB.hasReservedCampsite(androidId, campsite.ID) { canReview = it }

                        // Re-read the campsite so the new average rating shows
                        campsiteDB.readCampsite(campsite.ID) { freshCampsite ->
                            if (freshCampsite != null && selectedCampsite?.ID == freshCampsite.ID) {
                                selectedCampsite = freshCampsite
                            }
                        }
                    }
                    // Only call it full when the count is known, so the button isn't disabled by mistake
                    val count = waitlistCount
                    val waitlistFull = count != null &&
                            lottery?.let { isWaitlistFull(count, it.waitlistCapacity) } == true

                    // No lottery yet keeps the normal button, which then shows the "no lottery" message
                    val registrationOpen = lottery?.let { isRegistrationOpen(it) } ?: true

                    CampsiteDetailsScreen(
                        campsite = campsite,
                        isWinner = false,
                        onReserve = {
                            campsiteToReserve = campsite   // The reserve screen reads this campsite
                            navController.navigate(CampsiteReserve)
                        },
                        onBack = {
                            if (!navController.popBackStack()) {
                                navController.navigate(
                                    EntrantDestination.SEARCH.route
                                )
                            }
                        },
                        onSubmit = {
                            val currentLottery = lottery

                            if (currentLottery != null) {
                                userDB.readEntrant(androidId) { entrant ->
                                    if (entrant != null) {
                                        entrantHandler.joinWaitlist(
                                            currentLottery,
                                            lotteryDB,
                                            entrant
                                        ) { joined ->
                                            if (joined) {
                                                navController.popBackStack(
                                                    EntrantDestination.HOME.route,
                                                    inclusive = false
                                                )
                                            } else {
                                                // Fail to join, stay on the screen and notify entrant.
                                                Toast.makeText(
                                                    context,
                                                    "Couldn't join this lottery. Registration may be closed or the waitlist full.",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                                // The waitlist might have added more entrants after
                                                // the screen loaded, so we count the waitlist again.
                                                lotteryDB.getWaitlistCount(currentLottery.id) {
                                                    waitlistCount = it
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    "This campsite doesn't have a lottery to enter yet.",
                                    Toast.LENGTH_LONG
                                ).show()
                            }
                        },
                        reviews = campsiteReviews,
                        canReview = canReview,
                        hasReviewed = curEntrantReview != null,
                        onWriteReview = {
                            navController.navigate(WriteReview)
                        },
                        waitlistFull = waitlistFull,
                        registrationOpen = registrationOpen
                    )
                }
            }

            composable<CampsiteReserve> {
                CampsiteReserveScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    onDecline = {
                        val lotteryToDecline = lotteryToReserve

                        if (lotteryToDecline == null) {
                            navController.popBackStack()
                        } else {
                            lotteryDB.declineWin(lotteryToDecline.id, androidId) { success ->
                                if (success) {
                                    // Back to home, where the card now says the entrant declined
                                    navController.popBackStack(
                                        EntrantDestination.HOME.route,
                                        inclusive = false
                                    )
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Couldn't decline. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    },
                    onUserAcceptedRules = {
                        userDB.setRulesAccepted(
                            androidId,
                            true
                        )
                    },
                    campsiteId = campsiteToReserve?.ID ?: "",
                    onReserved = { startDate, endDate ->
                        val campsiteForReservation = campsiteToReserve

                        val lotteryForReservation = lotteryToReserve

                        if (lotteryForReservation != null && !isBookingOpen(lotteryForReservation)) {
                            Toast.makeText(
                                context,
                                "The booking period for this lottery has ended.",
                                Toast.LENGTH_LONG
                            ).show()
                        } else if (campsiteForReservation != null) {
                            entrantHandler.reserveCampsite(
                                reservationDB = reservationDB,
                                campsite = campsiteForReservation,
                                entrantId = androidId,
                                startDate = startDate,
                                endDate = endDate,
                                returnReservation = { resultReservation = it },
                            ) { success ->
                                if (success) {
                                    campsiteDB.bookDates(campsiteForReservation.ID, startDate, endDate)
                                    resultCampsite = campsiteForReservation   // Show this campsite on the result screen
                                    resultTitle = "Campsite Reserved"
                                    resultMessage =
                                        "Your reservation was placed successfully!"

                                    navController.navigate(CampsiteResult)
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Could not reserve those dates. They may already be booked.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    }
                )
            }

            composable<WriteReview> {
                val campsite = selectedCampsite
                val entrant = curEntrant

                if (campsite == null || entrant == null) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    WriteReviewScreen(
                        campsiteName = campsite.name.ifBlank { "Unnamed campsite" },
                        initialRating = curEntrantReview?.rating ?: 0,
                        initialComment = curEntrantReview?.comment ?: "",
                        isEdit = curEntrantReview != null,
                        onBack = { navController.popBackStack() },
                        onSubmit = { rating, comment ->
                            entrantHandler.postReview(
                                reservationDB = reservationDB,
                                reviewDB = reviewDB,
                                campsite = campsite,
                                entrant = entrant,
                                rating = rating,
                                comment = comment
                            ) { success ->
                                if (success) {
                                    navController.popBackStack()   // Details screen reloads on return
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Couldn't post your review. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        }
                    )
                }
            }

            composable<CampsiteResult> {
                CampsiteResultScreen(
                    onBack = {
                        navController.popBackStack()
                    },
                    title = resultTitle,
                    message = resultMessage,
                    campsite = resultCampsite,
                    reservation = resultReservation
                )
            }

            composable<EntrantViewReservations> {
                // Grab active reservations every time view reservations is loaded
                LaunchedEffect(Unit) {
                    reservationDB.getActiveReservationsByEntrant(
                        entrantID = androidId
                    ) {
                        activeReservations = it
                    }
                }

                EntrantViewReservationsScreen(
                    activeReservations = activeReservations,
                    campsiteDB = campsiteDB,
                    onCancelled = { cancelledCampsite ->
                        resultCampsite = cancelledCampsite   // Show the cancelled campsite on the result screen
                        resultTitle = "Campsite Cancelled"
                        resultMessage =
                            "Your reservation was cancelled."

                        navController.navigate(CampsiteResult)
                    },
                    returnReservation = { resultReservation = it },
                    onMessageOwner = { reservation, campsite ->
                        reservationToMessage = reservation
                        messageCampsiteName = campsite?.name ?: "Message owner"
                        navController.navigate(MessageOwner)
                    },
                    onBack = {navController.popBackStack()}
                )
            }


            composable<MessageOwner> {
                val reservation = reservationToMessage

                if (reservation == null) {
                    // No reservation was picked, so go back
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    var messages by remember { mutableStateOf<List<Message>>(emptyList()) }

                    // Listen for new messages while this screen is open, and stop when it closes
                    DisposableEffect(reservation.ID) {
                        val listener = messageDB.listenToConversation(reservation.ID) { loaded ->
                            messages = loaded
                        }
                        onDispose {
                            listener.remove()
                        }
                    }

                    ConversationScreen(
                        title = messageCampsiteName,
                        currentUserID = androidId,
                        messages = messages,
                        onSend = { text ->
                            messageDB.sendMessage(
                                reservation = reservation,
                                senderID = androidId,
                                senderName = curUser?.name ?: "",
                                text = text
                            ) { success ->
                                // The listener shows the new message, so we only handle failure here
                                if (!success) {
                                    Toast.makeText(
                                        context,
                                        "Couldn't send your message. Please try again.",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable<Profile> {
                ProfileScreen(
                    navController,
                    curUser = curUser,
                    onProfileDeleted = {
                        curUser?.let { user ->
                            userDB.deleteUser(user) {
                                onProfileDeleted()
                            }
                        }
                    }
                )
            }

            composable<EditProfile> {
                EditProfileScreen(
                    navController,
                    curUser,
                    onUpdateProfile = {
                        userDB.updateUser(it)
                    }
                )
            }

            // Settings tab
            composable(EntrantDestination.SETTINGS.route) {
                SettingsScreen(
                    onProfile = {
                        navController.navigate(Profile)
                    },
                    onViewReservations = {
                        navController.navigate(
                            EntrantViewReservations
                        )
                    },
                    onAppPolicy = {
                        navController.navigate(
                            AppPolicyGuidelines
                        )
                    },
                    onNotifications = {
                        navController.navigate(NotificationSettings)
                    },
                    onAppearance = {
                        navController.navigate(Appearance)
                    },
                    onComingSoon = {
                        navController.navigate(ComingSoon)
                    },
                    curUser = curUser
                )
            }

            // Appearance (theme) settings, opened from Settings
            composable<Appearance> {
                AppearanceScreen(
                    currentTheme = AppearanceSettings.theme,
                    customColor = AppearanceSettings.customColor,
                    customDarkBase = AppearanceSettings.customDarkBase,
                    onSelectTheme = { theme ->
                        AppearanceSettings.selectTheme(context, theme)
                    },
                    onSaveCustomTheme = { color, darkBase ->
                        AppearanceSettings.saveCustomTheme(context, color, darkBase)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<NotificationSettings> {
                NotificationSettingsScreen(
                    receiveNotifications = receiveNotifications,
                    onNotificationChange = { enabled ->
                        if (curEntrant == null) {
                            Toast.makeText(
                                context,
                                "Could not load notification settings.",
                                Toast.LENGTH_SHORT
                            ).show()
                        } else if (!savingNotificationPreference) {
                            savingNotificationPreference = true

                            // Update the switch only after Firestore confirms the change
                            userDB.setNotifOptOut(androidId, !enabled) { success ->
                                savingNotificationPreference = false

                                if (success) {
                                    receiveNotifications = enabled
                                    curEntrant?.notifOptOut = !enabled
                                } else {
                                    Toast.makeText(
                                        context,
                                        "Could not save notification settings.",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        }
                    },
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            // Scan QR tab (US 01.12.01)
            composable(EntrantDestination.SCAN_QR.route) {
                ScanQRCodeScreen(
                    onBack = {navController.popBackStack()},
                    onScanSuccessful = {
                        campsiteDB.readCampsite(it, {
                            if (it != null) {
                                selectedCampsite = it
                                navController.navigate(CampsiteDetails)
                            } else {
                                Toast.makeText(context, "Invalid campsite ID", Toast.LENGTH_SHORT).show()
                            }
                        })
                    }
                )
            }

            // Screens that are not implemented yet
            composable<ComingSoon> {
                ComingSoonScreen(
                    title = "Coming soon",
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }
        }
    }
}