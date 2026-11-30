package com.example.magpie_pinecone.backendTests.notificationClassesTests

import com.example.magpie_pinecone.backend.notificationClasses.Notification
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import java.util.UUID
import org.junit.Assert.assertTrue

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

    // ---------- Lottery invitations (US 02.04.08) ----------

    private val invite = Notification.lotteryInvite(
        senderId = "abc123",
        lotteryId = "lottery1",
        recipientId = "def456",
        campsiteId = "campsite123",
        campsiteName = "Gronk Campground"
    )

    @Test
    fun lotteryInvite_storesFields() {
        assertEquals("abc123", invite.senderId)
        assertEquals("lottery1", invite.lotteryId)
        assertEquals("def456", invite.recipientId)
        assertEquals("campsite123", invite.campsiteId)
        assertEquals(Notification.LOTTERY_INVITE, invite.type)
        assertEquals("Lottery invitation", invite.title)
        assertTrue(invite.message.contains("Gronk Campground"))
    }

    @Test
    fun lotteryInvite_sameLotteryAndCampsite_hasSameId() {
        // Saving the lottery again can't send a second copy of the invitation
        val again = Notification.lotteryInvite("abc123", "lottery1", "def456", "campsite123", "Gronk Campground")

        assertEquals(invite.id, again.id)
    }

    @Test
    fun lotteryInvite_differentCampsite_hasDifferentId() {
        val other = Notification.lotteryInvite("abc123", "lottery1", "def456", "campsite999", "Other Site")

        assertNotEquals(invite.sendId, other.sendId)
    }

    @Test
    fun lotteryInvite_blankName_saysUnnamed() {
        val blank = Notification.lotteryInvite("abc123", "lottery1", "def456", "campsite123", "")

        assertTrue(blank.message.contains("Unnamed campsite"))
    }

    @Test
    fun lotteryInvite_blankRecipient_isRejected() {
        // Every notification needs someone to send it to
        assertThrows(IllegalArgumentException::class.java) {
            Notification.lotteryInvite("abc123", "lottery1", "", "campsite123", "Gronk Campground")
        }
    }
}
