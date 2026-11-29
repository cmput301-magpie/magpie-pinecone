package com.example.magpie_pinecone.backend.notificationClasses

import com.example.magpie_pinecone.backend.lotteryClasses.LotteryDB
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import java.util.UUID
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.UserClasses.UserDB

/*
 * NotificationController.kt contains all relevant functions for coordinating
 * notification delivery and retrieving sent notification history.
 * History can cover one lottery or all of the owner's lotteries.
 * It maintains the state of notification sending and handles retries.
 * Notification deliveries are grouped by send ID before being displayed.
 * Application logic is kept here to separate it from the UI and database
 * classes, following the MVC architecture.
 *
 * Supports US 02.10.01 and US 02.10.02.
 */

/**
 * Stores the confirmed results for one waitlist notification.
 *
 * @property total The number of entrants in the original waitlist snapshot.
 * @property delivered The number of deliveries confirmed by the repository.
 * @property ineligible The number of entrants excluded by the repository.
 */
data class DeliveryProgress(
    val total: Int,
    val delivered: Int,
    val ineligible: Int
) {
    val remaining: Int get() = total - delivered - ineligible
}

/** The current state of the owner's notification send action. */
sealed interface NotificationSendState {
    object Idle : NotificationSendState
    data class InvalidInput(val reason: String) : NotificationSendState
    object LoadingWaitlist : NotificationSendState
    data class Sending(val progress: DeliveryProgress) : NotificationSendState
    data class Complete(val progress: DeliveryProgress) : NotificationSendState

    /** [progress] is null if the waitlist could not be loaded. */
    data class Interrupted(
        val progress: DeliveryProgress?,
        val cause: Exception
    ) : NotificationSendState
}

/**
 * Stores the state of the owner's notification history.
 *
 * @property lotteryId The selected lottery, or null for the owner's combined history.
 * @property notifications The notifications grouped by send ID.
 * @property isLoading Whether the history is being retrieved.
 * @property errorMessage An error message if retrieval failed.
 */
data class NotificationHistoryState(
    val lotteryId: String? = null,
    val notifications: List<Notification> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

/**
 * Coordinates notification delivery, retries and sent notification history.
 * Owner screens observe the controller's state and forward user actions.
 */
class NotificationController(
    private val loadWaitlist: suspend (lotteryId: String, ownerId: String) -> List<String>,
    private val deliver: suspend (Notification) -> DeliveryResult,
    private val loadSentNotifications: suspend (ownerId: String) -> List<Notification>
) {
    constructor(lotteries: LotteryDB, notifications: NotificationDB) : this(
        lotteries::getWaitlistEntrantIds,
        { notification ->
            suspendCancellableCoroutine<DeliveryResult> { continuation ->
                notifications.createDeliveryIfEligible(notification) { result ->
                    continuation.resumeWith(result)
                }
            }
        },
        notifications::getSentNotifications
    )

    private val operationLock = Mutex()

    private val currentState =
        MutableStateFlow<NotificationSendState>(NotificationSendState.Idle)
    val state = currentState.asStateFlow()

    private val currentHistory = MutableStateFlow(NotificationHistoryState(isLoading = true))
    val historyState = currentHistory.asStateFlow()

    private var historyRequestId = 0L
    private var broadcast: Broadcast? = null

    /** Stores the original notification and the entrants still awaiting a confirmed outcome. */
    private class Broadcast(
        val ownerId: String,
        val lotteryId: String,
        val title: String,
        val message: String
    ) {
        val sendId: UUID = UUID.randomUUID()
        var pending: MutableSet<String>? = null
        var delivered = 0
        var ineligible = 0

        fun progress(): DeliveryProgress? = pending?.let { remaining ->
            DeliveryProgress(
                total = remaining.size + delivered + ineligible,
                delivered = delivered,
                ineligible = ineligible
            )
        }
    }

    /**
     * Retrieves the names of entrants currently on the selected lottery's waitlist.
     * Actual notification eligibility is checked separately during delivery.
     *
     * @return The recipient names, or null if the preview could not be retrieved.
     */
    suspend fun getRecipientPreview(
        ownerId: String,
        lotteryId: String,
        userDB: UserDB
    ): List<String>? {
        return try {
            val entrantIds = loadWaitlist(lotteryId, ownerId)

            val users = suspendCancellableCoroutine<List<User>> { continuation ->
                userDB.readUsers(entrantIds) { result ->
                    continuation.resumeWith(Result.success(result))
                }
            }

            if (users.size == entrantIds.size) {
                users.map { it.name }
            } else {
                null
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            null
        }
    }

    /**
     * Retrieves sent notifications across all lotteries or for the selected lottery.
     * Deliveries belonging to the same send action are displayed only once.
     *
     * @param ownerId The owner whose notifications are being retrieved.
     * @param lotteryId An optional lottery ID to limit the history.
     */
    suspend fun loadHistory(ownerId: String, lotteryId: String? = null) {
        val requestId = ++historyRequestId

        currentHistory.value = NotificationHistoryState(
            lotteryId = lotteryId,
            isLoading = true
        )

        try {
            val notifications = loadSentNotifications(ownerId)
                .filter { lotteryId == null || it.lotteryId == lotteryId }
                .groupBy { it.sendId }
                .values
                .mapNotNull { deliveries ->
                    deliveries.minByOrNull {
                        it.sentAt?.time ?: Long.MAX_VALUE
                    }
                }
                .sortedByDescending {
                    it.sentAt?.time ?: Long.MIN_VALUE
                }

            currentCoroutineContext().ensureActive()

            // Ignore an older request if another lottery was selected.
            if (requestId == historyRequestId) {
                currentHistory.value = NotificationHistoryState(
                    lotteryId = lotteryId,
                    notifications = notifications
                )
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (requestId == historyRequestId) {
                currentHistory.value = NotificationHistoryState(
                    lotteryId = lotteryId,
                    errorMessage = "Failed to load notifications. Please try again."
                )
            }
        }
    }

    /**
     * Starts one send action. A repeated submission uses the existing action until
     * the owner explicitly calls [reset] to compose another notification.
     *
     * @param ownerId The owner sending the notification.
     * @param lotteryId The selected lottery.
     * @param title The notification title.
     * @param message The notification description.
     */
    suspend fun send(
        ownerId: String,
        lotteryId: String,
        title: String,
        message: String
    ) = whenAvailable {
        if (broadcast != null) return@whenAvailable

        val reason = when {
            ownerId.isBlank() || '/' in ownerId -> "A valid owner ID is required"
            lotteryId.isBlank() || '/' in lotteryId -> "Select a lottery before sending"
            title.isBlank() -> "Enter a notification title"
            message.isBlank() -> "Enter a notification description"
            else -> null
        }
        if (reason != null) {
            currentState.value = NotificationSendState.InvalidInput(reason)
            return@whenAvailable
        }

        val request = Broadcast(ownerId, lotteryId, title.trim(), message.trim())
        broadcast = request
        runBroadcast(request)
    }

    /** Retries an interrupted send with its original send ID and unresolved recipients. */
    suspend fun retry() = whenAvailable {
        if (currentState.value is NotificationSendState.Interrupted) {
            broadcast?.let { runBroadcast(it) }
        }
    }

    /** Clears a completed or interrupted send when the owner explicitly starts a new draft. */
    fun reset() = whenAvailable {
        broadcast = null
        currentState.value = NotificationSendState.Idle
    }

    private suspend fun runBroadcast(request: Broadcast) {
        try {
            val pending = request.pending ?: run {
                currentState.value = NotificationSendState.LoadingWaitlist
                loadWaitlist(request.lotteryId, request.ownerId)
                    .toMutableSet()
                    .also { request.pending = it }
            }

            var firstFailure: Exception? = null
            for (recipientId in pending.toList()) {
                currentCoroutineContext().ensureActive()
                currentState.value = NotificationSendState.Sending(checkNotNull(request.progress()))

                val notification = Notification(
                    sendId = request.sendId,
                    senderId = request.ownerId,
                    lotteryId = request.lotteryId,
                    recipientId = recipientId,
                    title = request.title,
                    message = request.message
                )

                try {
                    when (deliver(notification)) {
                        DeliveryResult.Created, DeliveryResult.AlreadyDelivered -> request.delivered++
                        DeliveryResult.Ineligible -> request.ineligible++
                    }
                    pending.remove(recipientId)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (error: Exception) {
                    // Keep this ID for retry and continue delivering to the other entrants.
                    if (firstFailure == null) firstFailure = error
                }
            }

            val progress = checkNotNull(request.progress())
            currentState.value = if (firstFailure == null) {
                NotificationSendState.Complete(progress)
            } else {
                NotificationSendState.Interrupted(progress, firstFailure)
            }
        } catch (cancelled: CancellationException) {
            currentState.value = NotificationSendState.Interrupted(request.progress(), cancelled)
            throw cancelled
        } catch (error: Exception) {
            currentState.value = NotificationSendState.Interrupted(request.progress(), error)
        }
    }

    // Ignore a second button press while a send or retry is already running.
    private inline fun whenAvailable(action: () -> Unit) {
        if (!operationLock.tryLock()) return
        try {
            action()
        } finally {
            operationLock.unlock()
        }
    }
}