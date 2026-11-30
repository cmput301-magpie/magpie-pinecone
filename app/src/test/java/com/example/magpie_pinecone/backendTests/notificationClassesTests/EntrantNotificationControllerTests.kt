package com.example.magpie_pinecone.backendTests.notificationClassesTests

import com.example.magpie_pinecone.backend.notificationClasses.EntrantNotificationController
import com.example.magpie_pinecone.backend.notificationClasses.Notification
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.UUID

class EntrantNotificationControllerTests {

    @Test
    fun load_returnsEntrantNotificationsNewestFirst() = runBlocking {
        val older = Notification(UUID.randomUUID(), "owner1", "lottery1", "entrant1", "Reminder", "Check dates.", Date(1000))
        val newer = older.copy(sendId = UUID.randomUUID(), sentAt = Date(2000))
        val controller = EntrantNotificationController { entrant ->
            assertEquals("entrant1", entrant)
            listOf(older, newer)
        }
        controller.load("entrant1")

        val state = controller.state.value
        assertEquals(listOf(newer, older), state.notifications)
        assertFalse(state.isLoading)
        assertNull(state.errorMessage)
    }

    @Test
    fun failedLoad_thenRetryShowsLoadingAndEmptyInbox() = runBlocking {
        val response = CompletableDeferred<List<Notification>>()
        var reads = 0
        val controller = EntrantNotificationController {
            reads++
            if (reads == 1) error("Read failed")
            response.await()
        }
        controller.load("entrant1")
        assertFalse(controller.state.value.isLoading)
        assertEquals("Could not load notifications. Please try again.", controller.state.value.errorMessage)

        // Keep the retry pending so the loading state can be checked without a timer.
        val retry = launch(start = CoroutineStart.UNDISPATCHED) { controller.load("entrant1") }
        assertTrue(controller.state.value.isLoading)
        assertNull(controller.state.value.errorMessage)

        response.complete(emptyList())
        retry.join()
        assertTrue(controller.state.value.notifications.isEmpty())
        assertFalse(controller.state.value.isLoading)
        assertNull(controller.state.value.errorMessage)
    }
}
