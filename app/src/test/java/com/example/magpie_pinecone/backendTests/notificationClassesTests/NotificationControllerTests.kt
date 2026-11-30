package com.example.magpie_pinecone.backendTests.notificationClassesTests

import com.example.magpie_pinecone.backend.notificationClasses.DeliveryProgress
import com.example.magpie_pinecone.backend.notificationClasses.DeliveryResult
import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.backend.notificationClasses.NotificationController
import com.example.magpie_pinecone.backend.notificationClasses.NotificationSendState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Date
import java.util.UUID

class NotificationControllerTests {

    @Test
    fun send_deliversOncePerEntrantAndIgnoresRepeatedSubmit() = runBlocking {
        val deliveries = mutableListOf<Notification>()
        val controller = NotificationController(
            loadWaitlist = { lottery, owner ->
                assertEquals("lottery1", lottery)
                assertEquals("owner1", owner)
                listOf("entrant1", "entrant1", "entrant2")
            },
            deliver = {
                deliveries.add(it)
                DeliveryResult.Created
            },
            loadSentNotifications = { emptyList() }
        )

        controller.send("owner1", "lottery1", " Reminder ", " Check the dates. ")
        controller.send("owner1", "lottery1", "Reminder", "Check the dates.")

        assertEquals(listOf("entrant1", "entrant2"), deliveries.map { it.recipientId })
        for (delivery in deliveries) {
            assertEquals("owner1", delivery.senderId)
            assertEquals("lottery1", delivery.lotteryId)
            assertEquals("Reminder", delivery.title)
            assertEquals("Check the dates.", delivery.message)
            assertEquals(deliveries.first().sendId, delivery.sendId)
        }
        assertEquals(NotificationSendState.Complete(DeliveryProgress(2, 2, 0)), controller.state.value)
    }

    @Test
    fun emptyWaitlist_finishesWithoutDeliveries() = runBlocking {
        val controller = NotificationController(
            loadWaitlist = { _, _ -> emptyList() },
            deliver = { error("Empty waitlist should have no deliveries") },
            loadSentNotifications = { emptyList() }
        )
        controller.send("owner1", "lottery1", "Reminder", "Check the dates.")

        assertEquals(NotificationSendState.Complete(DeliveryProgress(0, 0, 0)), controller.state.value)
    }

    @Test
    fun interruptedSend_retriesOnlyUnconfirmedDeliveryWithOriginalId() = runBlocking {
        val attempts = mutableListOf<Notification>()
        val waitlist = mutableListOf("entrant1", "optedOut", "entrant2")
        val failure = IllegalStateException("Delivery acknowledgement lost")
        var reads = 0
        val controller = NotificationController(
            loadWaitlist = { _, _ ->
                reads++
                waitlist.toList()
            },
            deliver = { notification ->
                attempts.add(notification)
                when {
                    notification.recipientId == "optedOut" -> DeliveryResult.Ineligible
                    notification.recipientId == "entrant1" && attempts.size == 1 -> throw failure
                    notification.recipientId == "entrant1" -> DeliveryResult.AlreadyDelivered
                    else -> DeliveryResult.Created
                }
            },
            loadSentNotifications = { emptyList() }
        )
        controller.send("owner1", "lottery1", "Reminder", "Check the dates.")

        assertEquals(NotificationSendState.Interrupted(DeliveryProgress(3, 1, 1), failure), controller.state.value)
        waitlist.add("lateEntrant")
        controller.retry()

        assertEquals(1, reads)
        assertEquals(listOf("entrant1", "optedOut", "entrant2", "entrant1"), attempts.map { it.recipientId })
        assertEquals(attempts.first(), attempts.last())
        assertEquals(NotificationSendState.Complete(DeliveryProgress(3, 2, 1)), controller.state.value)
    }

    @Test
    fun invalidDraft_rejectsBlankTitleAndDescriptionBeforeLoadingWaitlist() = runBlocking {
        val controller = NotificationController(
            loadWaitlist = { _, _ -> error("Invalid draft should not load the waitlist") },
            deliver = { error("Invalid draft should not send") },
            loadSentNotifications = { emptyList() }
        )
        controller.send("owner1", "lottery1", " ", "Check the dates.")
        assertEquals(NotificationSendState.InvalidInput("Enter a notification title"), controller.state.value)

        controller.send("owner1", "lottery1", "Reminder", " ")
        assertEquals(NotificationSendState.InvalidInput("Enter a notification description"), controller.state.value)
    }

    @Test
    fun history_filtersByLotteryAndGroupsCombinedHistoryNewestFirst() = runBlocking {
        val first = Notification(UUID.randomUUID(), "owner1", "lottery1", "entrant1", "Reminder", "Check dates.", Date(1000))
        val laterDelivery = first.copy(recipientId = "entrant2", sentAt = Date(3000))
        val otherLottery = first.copy(sendId = UUID.randomUUID(), lotteryId = "lottery2", sentAt = Date(2000))
        val controller = NotificationController(
            loadWaitlist = { _, _ -> emptyList() },
            deliver = { error("Loading history should not send") },
            loadSentNotifications = { owner ->
                assertEquals("owner1", owner)
                listOf(laterDelivery, first, otherLottery)
            }
        )

        controller.loadHistory("owner1", "lottery1")
        assertEquals("lottery1", controller.historyState.value.lotteryId)
        assertEquals(listOf(first), controller.historyState.value.notifications)

        controller.loadHistory("owner1")
        assertNull(controller.historyState.value.lotteryId)
        assertEquals(listOf(otherLottery, first), controller.historyState.value.notifications)
    }
}
