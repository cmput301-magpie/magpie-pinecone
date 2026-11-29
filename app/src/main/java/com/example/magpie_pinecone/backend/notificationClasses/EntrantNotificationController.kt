package com.example.magpie_pinecone.backend.notificationClasses

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/*
 * EntrantNotificationController.kt retrieves and orders an entrant's inbox for display.
 * NotificationDB supplies the deliveries and the screen observes the read-only state.
 */

/** The loading, error or delivery state of the inbox. */
class EntrantInboxState(
    val notifications: List<Notification> = emptyList(),
    val isLoading: Boolean = false,
    val errorMessage: String? = null
)

class EntrantNotificationController(
    private val getReceivedNotifications: suspend (String) -> List<Notification>
) {
    private val currentState = MutableStateFlow(EntrantInboxState(isLoading = true))
    val state = currentState.asStateFlow()

    /** A request can replace only its own loading state, even if a later retry finishes first. */
    suspend fun load(entrantId: String) {
        val loading = EntrantInboxState(isLoading = true)
        currentState.value = loading
        try {
            val notifications = getReceivedNotifications(entrantId)
                .sortedWith(compareByDescending<Notification> { it.sentAt }.thenBy { it.id })
            currentCoroutineContext().ensureActive()
            currentState.compareAndSet(loading, EntrantInboxState(notifications = notifications))
        } catch (cancelled: CancellationException) {
            currentState.compareAndSet(loading, EntrantInboxState())
            throw cancelled
        } catch (error: Exception) {
            currentState.compareAndSet(
                loading,
                EntrantInboxState(errorMessage = "Could not load notifications. Please try again.")
            )
        }
    }
}
