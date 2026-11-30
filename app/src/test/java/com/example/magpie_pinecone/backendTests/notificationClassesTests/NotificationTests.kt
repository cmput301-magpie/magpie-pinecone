package com.example.magpie_pinecone.backendTests.notificationClassesTests

import com.example.magpie_pinecone.backend.notificationClasses.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.UUID

class NotificationTests {

    private val sendId = UUID.randomUUID()
    private val notification = Notification(sendId, "owner1", "lottery1", "entrant1", "Reminder", "Check the dates.")

    @Test
    fun newBroadcast_storesFieldsAndAwaitsServerTime() {
        assertEquals(sendId, notification.sendId)
        assertEquals("owner1", notification.senderId)
        assertEquals("lottery1", notification.lotteryId)
        assertEquals("entrant1", notification.recipientId)
        assertEquals("Reminder", notification.title)
        assertEquals("Check the dates.", notification.message)
        assertEquals(Notification.BROADCAST, notification.type)
        assertNull(notification.sentAt)
    }

    @Test
    fun blankRequiredFields_areRejected() {
        assertThrows(IllegalArgumentException::class.java) { notification.copy(senderId = " ") }
        assertThrows(IllegalArgumentException::class.java) { notification.copy(lotteryId = "") }
        assertThrows(IllegalArgumentException::class.java) { notification.copy(recipientId = " ") }
        assertThrows(IllegalArgumentException::class.java) { notification.copy(title = "") }
        assertThrows(IllegalArgumentException::class.java) { notification.copy(message = " ") }
    }

    @Test
    fun deliveryId_dependsOnSendAndRecipient() {
        assertEquals("${sendId}_entrant1", notification.id)
        assertEquals(notification.id, notification.copy(message = "Updated text").id)
        assertNotEquals(notification.id, notification.copy(recipientId = "entrant2").id)
        assertNotEquals(notification.id, notification.copy(sendId = UUID.randomUUID()).id)
    }
}
