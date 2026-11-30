package com.example.magpie_pinecone

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.CampsiteDB
import com.example.magpie_pinecone.backend.lotteryClasses.Lottery
import com.example.magpie_pinecone.backend.lotteryClasses.LotteryDB
import com.example.magpie_pinecone.backend.ownerClasses.OwnerHandler
import com.example.magpie_pinecone.frontend.ownerScreens.DatesBookedScreen
import com.example.magpie_pinecone.frontend.ownerScreens.EditCampsiteScreen
import com.example.magpie_pinecone.frontend.ownerScreens.EditLotteryScreen
import com.example.magpie_pinecone.frontend.ownerScreens.OwnerHomeScreen
import com.example.magpie_pinecone.frontend.ownerScreens.ViewCampsiteScreen
import com.example.magpie_pinecone.frontend.ownerScreens.ViewReservationsScreen
import com.example.magpie_pinecone.frontend.ownerScreens.WaitingListScreen
import kotlinx.serialization.Serializable
import com.example.magpie_pinecone.backend.UserClasses.UserDB
import com.example.magpie_pinecone.backend.reservationClasses.Reservation
import com.example.magpie_pinecone.backend.reservationClasses.ReservationDB
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.toRoute
import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.backend.notificationClasses.NotificationController
import com.example.magpie_pinecone.backend.notificationClasses.NotificationDB
import com.example.magpie_pinecone.backend.notificationClasses.NotificationSendState
import com.example.magpie_pinecone.frontend.ownerScreens.CampsiteQRCodeScreen
import com.example.magpie_pinecone.frontend.ownerScreens.OwnerNotificationsScreen
import com.example.magpie_pinecone.frontend.ownerScreens.SendNotificationScreen
import com.example.magpie_pinecone.ui.components.ComingSoonScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.DisposableEffect
import com.example.magpie_pinecone.backend.messageClasses.Message
import com.example.magpie_pinecone.backend.messageClasses.MessageDB
import com.example.magpie_pinecone.frontend.userScreens.ConversationScreen
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext

/*
 * OwnerApp.kt contains all relevant functions for navigating between campsite owner screens.
 * Additionally, OwnerApp.kt stores persistent data for use across campsite owner screens.
 * Single-lottery and combined history use the same notification screen.
 * Notification delivery and history retrieval are coordinated by NotificationController.
 *
 * Composable Functions:
 * OwnerApp handles navigation and data persistence across owner screens.
 */

/**
 * The 4 tabs of the bottom navigation bar, matching Figma: Home, Search, Settings, Scan QR.
 * Only Home is built for owners so far; the others show a "Coming soon" screen.
 */
enum class OwnerDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME("ownerHome", "Home", Icons.Filled.Menu),
    SEARCH("ownerSearch", "Search", Icons.Filled.Search),
    SETTINGS("ownerSettings", "Settings", Icons.Filled.Settings),
    SCAN_QR("ownerScanQr", "Scan QR", Icons.Filled.QrCodeScanner),
}

// Objects to represent routes
@Serializable
object DatesBooked
@Serializable
object EditCampsite
@Serializable
object EditLottery
@Serializable
object ViewCampsite
@Serializable
object ViewReservations
@Serializable
object WaitingList
@Serializable
object OwnerNotifications
@Serializable
object AllOwnerNotifications
@Serializable
object ComposeOwnerNotification
@Serializable
object OwnerMessageEntrant
@Serializable
data class CampsiteQRCodeRoute(
    val campsiteID: String,
    val campsiteName: String
)

/**
 * Responsible for managing the overall flow of the screens that an Owner user sees and interacts with.
 * Stores persistent information pertaining to Owner screens.
 */
@Composable
fun OwnerApp(androidId: String) {
    val navController = rememberNavController()
    val campsiteDB = remember { CampsiteDB() }
    val lotteryDB = remember { LotteryDB() }
    val ownerHandler = remember { OwnerHandler() }
    val reservationDB = remember { ReservationDB() }

    // null = creating a new campsite, not null = editing existing campsite
    var campsiteToEdit by remember { mutableStateOf<Campsite?>(null) }
    var campsiteToView by remember { mutableStateOf<Campsite?>(null) }
    var campsiteForDates by remember { mutableStateOf<Campsite?>(null) }
    var campsiteReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var campsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }
    var allCampsites by remember { mutableStateOf<List<Campsite>>(emptyList()) }

    // Reservation Variables
    var activeReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var pastReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var cancelledReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }

    val userDB = remember { UserDB() }
    val context = LocalContext.current
    val messageDB = remember { MessageDB() }

    // Message Variables: the reservation whose conversation is open, the entrant's name, and the owner's name
    var reservationToMessage by remember { mutableStateOf<Reservation?>(null) }
    var messageTitle by remember { mutableStateOf("") }
    var ownerName by remember { mutableStateOf("") }

    // Load the owner's name once, so messages show who sent them
    LaunchedEffect(Unit) {
        userDB.readUser(androidId) { user ->
            ownerName = user?.name ?: ""
        }
    }
    // IDs of the entrants on the waitlist being viewed, and the users loaded from them
    var waitlistIds by remember { mutableStateOf<List<String>>(emptyList()) }
    var waitlistEntrants by remember { mutableStateOf<List<User>>(emptyList()) }
    var lotteryToEdit by remember { mutableStateOf<Lottery?>(null) }
    var lotteryToView by remember { mutableStateOf<Lottery?>(null) }
    var lotteries by remember { mutableStateOf<List<Lottery>>(emptyList()) }
    // Other owners' lotteries this owner accepted, and the invitations still waiting for an answer
    var acceptedLotteries by remember { mutableStateOf<List<Lottery>>(emptyList()) }
    var lotteryInvites by remember { mutableStateOf<List<Notification>>(emptyList()) }

    // Notification variables
    val notificationDB = remember { NotificationDB() }
    val notificationController = remember(androidId) {
        NotificationController(lotteryDB, notificationDB)
    }
    val notificationScope = rememberCoroutineScope()

    val sendState by notificationController.state.collectAsState()
    val historyState by notificationController.historyState.collectAsState()

    var lotteryToNotify by remember { mutableStateOf<Lottery?>(null) }
    var historyRefresh by remember { mutableStateOf(0) }

    // Tracking the current screen on top of the back stack.
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val onNotificationScreen =
        currentDestination?.hasRoute<OwnerNotifications>() == true ||
                currentDestination?.hasRoute<AllOwnerNotifications>() == true ||
                currentDestination?.hasRoute<ComposeOwnerNotification>() == true

    // Prevent leaving the composition screen during an active or interrupted send.
    val notificationNavigationLocked =
        currentDestination?.hasRoute<ComposeOwnerNotification>() == true &&
                (
                        sendState is NotificationSendState.LoadingWaitlist ||
                                sendState is NotificationSendState.Sending ||
                                sendState is NotificationSendState.Interrupted
                        )

    // NavigationSuiteScaffold picks an appropriate nav layout for the screen size.
    // Screen is vertical (i.e. phone screen) -> bottom navbar
    // Screen is horizontal (i.e. tablet screen) -> sidebar
    NavigationSuiteScaffold(
        // Always show the normal bottom bar, like Figma
        // Hide the nav bar on the chat screen, so the keyboard and text box have room
        layoutType = if (currentDestination?.hasRoute(OwnerMessageEntrant::class) == true) {
            NavigationSuiteType.None
        } else {
            NavigationSuiteType.NavigationBar
        },
        navigationSuiteItems = {
            OwnerDestination.entries.forEach { destination ->
                item(
                    icon = {
                        Icon(
                            imageVector = destination.icon,
                            contentDescription = null
                        )
                    },
                    label = { Text(destination.label) },
                    selected = currentDestination?.hierarchy
                        ?.any { it.route == destination.route } == true ||
                            (
                                    destination == OwnerDestination.HOME &&
                                            onNotificationScreen
                                    ),
                    enabled = !notificationNavigationLocked,
                    onClick = {
                        if (!notificationNavigationLocked) {
                            navController.navigate(destination.route) {
                                popUpTo(
                                    navController.graph.findStartDestination().id
                                ) {
                                    saveState = true
                                }

                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    ) {
        // Area where the screen of the current route is displayed.
        NavHost(
            navController = navController,
            startDestination = OwnerDestination.HOME.route
        ) {
            composable(OwnerDestination.HOME.route) {
                // Runs every time the home screen is shown
                LaunchedEffect(Unit) {
                    lotteryDB.getLotteriesByOwner(
                        ownerId = androidId
                    ) { ownerLotteries ->
                        lotteries = ownerLotteries

                        // Draw winners for any lottery whose registration period has ended
                        ownerLotteries.forEach {
                            lotteryDB.drawWinnersIfReady(it)
                        }
                    }

                    campsiteDB.getCampsitesByOwner(
                        ownerId = androidId
                    ) {
                        campsites = it
                    }
                    campsiteDB.getAllCampsites { allCampsites = it }
                    lotteryDB.getAcceptedLotteriesByOwner(androidId) { acceptedLotteries = it }
                }

                OwnerHomeScreen(
                    lotteries = lotteries,
                    campsites = campsites,
                    allCampsites = allCampsites,
                    onEditLottery = { lottery ->
                        lotteryToEdit = lottery
                        navController.navigate(route = EditLottery)
                    },
                    onCreateLottery = {
                        lotteryToEdit = null
                        navController.navigate(route = EditLottery)
                    },
                    onViewWaitlist = { lottery ->
                        lotteryToView = lottery
                        navController.navigate(route = WaitingList)
                    },
                    onCreateCampsite = {
                        campsiteToEdit = null
                        navController.navigate(route = EditCampsite)
                    },
                    onEditCampsite = { campsite ->
                        campsiteToEdit = campsite
                        navController.navigate(route = EditCampsite)
                    },
                    onPreviewCampsite = { campsite ->
                        campsiteToView = campsite
                        navController.navigate(route = ViewCampsite)
                    },
                    onDatesBooked = { campsite ->
                        campsiteForDates = campsite
                        campsiteReservations = emptyList()
                        navController.navigate(route = DatesBooked)
                    },
                    onViewReservations = {
                        navController.navigate(route = ViewReservations)
                    },
                    onQRCode = { campsite ->
                        navController.navigate(
                            CampsiteQRCodeRoute(
                                campsiteID = campsite.ID,
                                campsiteName = campsite.name
                            )
                        )
                    },
                    onViewAllNotifications = {
                        navController.navigate(AllOwnerNotifications) { launchSingleTop = true }
                    },
                    onViewNotifications = { lottery ->
                        lotteryToNotify = lottery
                        navController.navigate(route = OwnerNotifications) {
                            launchSingleTop = true
                        }
                    },
                    acceptedLotteries = acceptedLotteries
                )
            }

            composable<DatesBooked> {
                val campsite = campsiteForDates

                if (campsite == null) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    LaunchedEffect(campsite.ID) {
                        reservationDB.getActiveReservationsByCampsite(
                            campsite.ID
                        ) {
                            campsiteReservations = it
                        }
                    }

                    DatesBookedScreen(
                        campsite = campsite,
                        reservations = campsiteReservations,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable<EditCampsite> {
                val existing = campsiteToEdit
                val isEdit = existing != null

                // remember so the same object is used across recompositions
                val campsite = remember {
                    existing ?: Campsite()
                }

                EditCampsiteScreen(
                    ownerId = androidId,
                    isEdit = isEdit,
                    campsite = campsite,
                    onBack = { navController.popBackStack() },
                    onSubmit = { submitted ->
                        if (isEdit) {
                            ownerHandler.updateCampsiteDetails(
                                campsiteDB,
                                submitted
                            )
                        } else {
                            ownerHandler.registerCampsite(
                                campsiteDB,
                                submitted
                            )
                        }

                        // Navigate directly back to home page, ensuring campsite list gets reloaded
                        // This avoids scenario where if campsite was edited from the ViewCampsiteScreen,
                        // submitting here would pop back to the ViewCampsiteScreen, which holds the
                        // old version of the campsite (unedited)
                        navController.popBackStack(
                            OwnerDestination.HOME.route,
                            inclusive = false
                        )
                    }
                )
            }

            composable<EditLottery> {
                val existing = lotteryToEdit
                val lottery = remember { existing ?: Lottery() }

                EditLotteryScreen(
                    isEdit = existing != null,
                    lottery = lottery,
                    availableCampsites = campsites,
                    allCampsites = allCampsites,
                    onBack = { navController.popBackStack() },
                    onSubmit = { submitted ->
                        if (existing != null) {
                            ownerHandler.updateLottery(
                                lotteryDB,
                                submitted
                            )
                        } else {
                            ownerHandler.createLottery(
                                lotteryDB,
                                submitted
                            )
                        }

                        /* The following invite was made with Cursor with prompt:
                        * "when an owner did not make a lottery
                        * but their campsite is in a lottery send them a notification where
                        * they can accept or decline the lottery,
                        * if they accept then show it as part of their lottery,
                        * if they decline remove it from the lottery.
                        * Build the notification off of the original class.", 2026-11-29
                        * */

                        // Invite the owners of other owners' campsites in this lottery, skipping owners who already accepted
                        if (submitted.id.isNotBlank()) {
                            submitted.campsites
                                .filter { it.ownerId.isNotBlank() && it.ownerId != androidId && it.ownerId !in submitted.acceptedOwnerIds }
                                .forEach { campsite ->
                                    notificationDB.sendLotteryInvite(
                                        Notification.lotteryInvite(
                                            senderId = androidId,
                                            lotteryId = submitted.id,
                                            recipientId = campsite.ownerId,
                                            campsiteId = campsite.ID,
                                            campsiteName = campsite.name
                                        )
                                    )
                                }
                        }

                        navController.popBackStack(
                            OwnerDestination.HOME.route,
                            inclusive = false
                        )
                    },
                    ownerId = androidId,
                )
            }

            composable<ViewCampsite> {
                val campsite = campsiteToView

                if (campsite == null) {
                    // Nothing selected, go back
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    ViewCampsiteScreen(
                        campsite = campsite,
                        onBack = { navController.popBackStack() },
                        onEdit = {
                            campsiteToEdit = campsite
                            navController.navigate(route = EditCampsite)
                        },
                        canEdit = campsite.ownerId == androidId
                    )
                }
            }

            composable<ViewReservations> {
                // Grab all three lists everytime view reservations is loaded
                LaunchedEffect(Unit) {
                    // Active: leave out any that were cancelled or rejected
                    reservationDB.getActiveReservationsByOwner(
                        ownerID = androidId
                    ) { loaded ->
                        activeReservations = loaded.filter {
                            !it.isCancelled
                        }
                    }

                    // Past: leave out cancelled ones (they have their own tab), newest first
                    reservationDB.getPastReservationsByOwner(
                        ownerID = androidId
                    ) { loaded ->
                        pastReservations = loaded
                            .filter { !it.isCancelled }
                            .sortedByDescending { it.endDate }
                    }

                    // Cancelled: includes reservations the owner rejected
                    reservationDB.getCancelledReservationsByOwner(
                        ownerID = androidId
                    ) { loaded ->
                        cancelledReservations = loaded
                    }
                }

                ViewReservationsScreen(
                    activeReservations = activeReservations,
                    pastReservations = pastReservations,
                    cancelledReservations = cancelledReservations,
                    campsiteDB = campsiteDB,
                    onReject = { reservation ->
                        // Mark it cancelled in the database
                        ownerHandler.rejectReservation(
                            reservationDB,
                            reservation
                        )

                        // Give the rejected reservation's days back to the campsite's calendar
                        campsiteDB.releaseDates(reservation.campsiteID, reservation.startDate, reservation.endDate)
                        // Move it from the Active tab to the Cancelled tab right away
                        activeReservations = activeReservations - reservation
                        cancelledReservations = cancelledReservations + reservation
                    },
                    onMessage = { reservation, entrantName ->
                        reservationToMessage = reservation
                        messageTitle = entrantName ?: "Message entrant"
                        navController.navigate(OwnerMessageEntrant)
                    },
                    onBack = { navController.popBackStack() }
                )
            }

            composable<OwnerMessageEntrant> {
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
                        title = messageTitle,
                        currentUserID = androidId,
                        messages = messages,
                        onSend = { text ->
                            // sendMessage sends it only to this reservation's entrant
                            messageDB.sendMessage(
                                reservation = reservation,
                                senderID = androidId,
                                senderName = ownerName,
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

            composable<WaitingList> {
                val lottery = lotteryToView

                if (lottery == null) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    var entrants by remember {
                        mutableStateOf<List<User>>(emptyList())
                    }

                    LaunchedEffect(lottery.id) {
                        lotteryDB.viewEntrants(lottery.id) {
                            entrants = it
                        }
                    }

                    WaitingListScreen(
                        entrants = entrants,
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            composable<AllOwnerNotifications> {
                LaunchedEffect(androidId, historyRefresh) {
                    notificationController.loadHistory(androidId)
                }

                /* The following invitation launch effect was made with Cursor with prompt:
                * "when an owner did not make a lottery
                * but their campsite is in a lottery send them a notification where
                * they can accept or decline the lottery,
                * if they accept then show it as part of their lottery,
                * if they decline remove it from the lottery.
                * Build the notification off of the original class.", 2026-11-29
                * */

                // Lottery invitations sent to this owner
                LaunchedEffect(androidId, historyRefresh) {
                    lotteryInvites = try {
                        notificationDB.getLotteryInvites(androidId)
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (error: Exception) {
                        emptyList()
                    }
                }
                val combinedHistory = historyState.lotteryId == null
                val lotteryNames = remember(lotteries) {
                    lotteries.associate { it.id to notificationLotteryName(it) }
                }
                OwnerNotificationsScreen(
                    lotteryNames = lotteryNames,
                    notifications = if (combinedHistory) historyState.notifications else emptyList(),
                    isLoading = !combinedHistory || historyState.isLoading,
                    errorMessage = if (combinedHistory) historyState.errorMessage else null,
                    onRetry = { historyRefresh++ },
                    onBack = { navController.popBackStack() },
                    invites = lotteryInvites,
                    onAcceptInvite = { invite ->
                        lotteryDB.acceptLotteryInvite(invite.lotteryId, androidId)
                        notificationDB.markInviteAnswered(invite)   // Keep it for the admin's log
                        lotteryInvites = lotteryInvites - invite
                    },
                    onDeclineInvite = { invite ->
                        lotteryDB.declineLotteryInvite(invite.lotteryId, invite.campsiteId)
                        notificationDB.markInviteAnswered(invite)   // Keep it for the admin's log
                        lotteryInvites = lotteryInvites - invite
                    }
                )
            }

            composable<OwnerNotifications> {
                val lottery = lotteryToNotify

                if (lottery == null) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    LaunchedEffect(lottery.id, historyRefresh) {
                        notificationController.loadHistory(
                            ownerId = androidId,
                            lotteryId = lottery.id
                        )
                    }

                    // Do not display history belonging to another lottery.
                    val matchingHistory =
                        historyState.lotteryId == lottery.id

                    OwnerNotificationsScreen(
                        campsiteName = notificationLotteryName(lottery),
                        lotteryEndDate = lottery.registrationEndDate,
                        notifications = if (matchingHistory) {
                            historyState.notifications
                        } else {
                            emptyList()
                        },
                        isLoading =
                            !matchingHistory || historyState.isLoading,
                        errorMessage = if (matchingHistory) {
                            historyState.errorMessage
                        } else {
                            null
                        },
                        onRetry = {
                            historyRefresh++
                        },
                        onSendNotification = {
                            notificationController.reset()

                            navController.navigate(
                                route = ComposeOwnerNotification
                            ) {
                                launchSingleTop = true
                            }
                        },
                        onBack = {
                            navController.popBackStack()
                        }
                    )
                }
            }

            composable<ComposeOwnerNotification> {
                val lottery = lotteryToNotify

                if (lottery == null) {
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    var title by rememberSaveable(lottery.id) {
                        mutableStateOf("")
                    }

                    var description by rememberSaveable(lottery.id) {
                        mutableStateOf("")
                    }

                    var recipientNames by remember(lottery.id) {
                        mutableStateOf<List<String>?>(null)
                    }

                    var showDiscardDialog by remember {
                        mutableStateOf(false)
                    }

                    LaunchedEffect(lottery.id) {
                        recipientNames =
                            notificationController.getRecipientPreview(
                                ownerId = androidId,
                                lotteryId = lottery.id,
                                userDB = userDB
                            )
                    }

                    // Refresh the notification history when returning to it.
                    val closeComposer: () -> Unit = {
                        historyRefresh++
                        navController.popBackStack()
                    }

                    val onBack: () -> Unit = {
                        when (notificationController.state.value) {
                            NotificationSendState.LoadingWaitlist,
                            is NotificationSendState.Sending -> Unit

                            is NotificationSendState.Interrupted -> {
                                showDiscardDialog = true
                            }

                            else -> closeComposer()
                        }
                    }

                    // Apply the same navigation rules to Android's Back button.
                    BackHandler {
                        onBack()
                    }

                    SendNotificationScreen(
                        campsiteName = notificationLotteryName(lottery),
                        lotteryDates =
                            "${formatNotificationLotteryDate(lottery.registrationStartDate)} - " +
                                    formatNotificationLotteryDate(lottery.registrationEndDate),
                        recipientNames = recipientNames,
                        title = title,
                        description = description,
                        sendState = sendState,
                        onTitleChange = {
                            title = it
                        },
                        onDescriptionChange = {
                            description = it
                        },
                        onSend = {
                            notificationScope.launch(
                                start = CoroutineStart.UNDISPATCHED
                            ) {
                                notificationController.send(
                                    ownerId = androidId,
                                    lotteryId = lottery.id,
                                    title = title,
                                    message = description
                                )
                            }
                        },
                        onRetry = {
                            notificationScope.launch(
                                start = CoroutineStart.UNDISPATCHED
                            ) {
                                notificationController.retry()
                            }
                        },
                        onBack = onBack
                    )

                    if (showDiscardDialog) {
                        AlertDialog(
                            onDismissRequest = {
                                showDiscardDialog = false
                            },
                            title = {
                                Text("Leave notification?")
                            },
                            text = {
                                Text(
                                    "Some deliveries may be incomplete. " +
                                            "Notifications already sent cannot be undone."
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        showDiscardDialog = false
                                        notificationController.reset()
                                        closeComposer()
                                    }
                                ) {
                                    Text("Leave")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        showDiscardDialog = false
                                    }
                                ) {
                                    Text("Stay")
                                }
                            }
                        )
                    }
                }
            }

            composable<CampsiteQRCodeRoute> { backStackEntry ->
                val args: CampsiteQRCodeRoute = backStackEntry.toRoute()

                CampsiteQRCodeScreen(
                    args.campsiteID,
                    args.campsiteName,
                    onBack = { navController.popBackStack() }
                )
            }

            // Tabs that are not built for owners yet
            composable(OwnerDestination.SEARCH.route) {
                ComingSoonScreen(title = "Search")
            }

            composable(OwnerDestination.SETTINGS.route) {
                ComingSoonScreen(title = "Settings")
            }

            composable(OwnerDestination.SCAN_QR.route) {
                ComingSoonScreen(title = "Scan QR")
            }
        }
    }
}

/**
 * Uses the campsite names to identify the selected lottery.
 */
private fun notificationLotteryName(lottery: Lottery): String {
    return lottery.campsites
        .map { it.name.ifBlank { "Unnamed campsite" } }
        .joinToString(", ")
        .ifBlank { "Unnamed lottery" }
}

/**
 * Formats lottery dates for the notification composition screen.
 */
private fun formatNotificationLotteryDate(date: Date?): String {
    return date?.let {
        SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()).format(it)
    } ?: "TBD"
}