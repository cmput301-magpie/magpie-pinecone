package com.example.magpie_pinecone.backendTests.notificationClassesTests

import com.example.magpie_pinecone.backend.notificationClasses.Notification
import com.example.magpie_pinecone.backend.notificationClasses.NotificationLogEntry
import com.example.magpie_pinecone.backend.notificationClasses.buildNotificationLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.UUID

class NotificationLogEntryTests {

    // Sample users used by the buildNotificationLog tests
    private val userNames = mapOf(
        "owner123" to "Campsite Owner",
        "abc123" to "Baby Gronk",
        "def456" to "Rizz Person"
    )

    // One delivery of a send to one recipient
    private fun delivery(sendId: UUID, recipientId: String, sentAt: Date?, title: String = "Reminder") = Notification(
        sendId = sendId,
        senderId = "owner123",
        lotteryId = "lottery123",
        recipientId = recipientId,
        title = title,
        message = "Registration closes Friday.",
        sentAt = sentAt
    )

    @Test
    fun baseConstructors() {
        // Firestore needs every class object to have base constructors
        val entry = NotificationLogEntry()

        assertEquals("", entry.senderName)
        assertTrue(entry.recipientNames.isEmpty())
        assertEquals("", entry.title)
        assertEquals("", entry.message)
        assertNull(entry.sentAt)
    }

    @Test
    fun valuedConstructors() {
        val date = Date(0)
        val entry = NotificationLogEntry(
            senderName = "Campsite Owner",
            recipientNames = listOf("Baby Gronk"),
            title = "Reminder",
            message = "Registration closes Friday.",
            sentAt = date
        )

        // Every value passed in should be stored
        assertEquals("Campsite Owner", entry.senderName)
        assertEquals(listOf("Baby Gronk"), entry.recipientNames)
        assertEquals("Reminder", entry.title)
        assertEquals("Registration closes Friday.", entry.message)
        assertEquals(date, entry.sentAt)
    }

    @Test
    fun log_oneSendToTwoEntrants_isOneEntryWithBothRecipients() {
        val send = UUID.randomUUID()
        val log = buildNotificationLog(
            listOf(delivery(send, "abc123", Date(1000)), delivery(send, "def456", Date(1000))),
            userNames
        )

        // Each entry shows the sender, recipients, message and time
        assertEquals(1, log.size)
        assertEquals("Campsite Owner", log[0].senderName)
        assertEquals(listOf("Baby Gronk", "Rizz Person"), log[0].recipientNames)
        assertEquals("Reminder", log[0].title)
        assertEquals("Registration closes Friday.", log[0].message)
        assertEquals(Date(1000), log[0].sentAt)
    }

    @Test
    fun log_isNewestFirst() {
        val log = buildNotificationLog(
            listOf(
                delivery(UUID.randomUUID(), "abc123", Date(1000), title = "first"),
                delivery(UUID.randomUUID(), "abc123", Date(3000), title = "third"),
                delivery(UUID.randomUUID(), "abc123", Date(2000), title = "second")
            ),
            userNames
        )

        assertEquals(listOf("third", "second", "first"), log.map { it.title })
    }

    @Test
    fun log_justSent_withNoTimeYet_isAtTop() {
        // Firestore sets sentAt a moment after sending, so a brand new send has no time yet
        val log = buildNotificationLog(
            listOf(
                delivery(UUID.randomUUID(), "abc123", Date(1000), title = "older"),
                delivery(UUID.randomUUID(), "abc123", null, title = "new")
            ),
            userNames
        )

        assertEquals("new", log[0].title)
    }

    @Test
    fun log_unknownUser_showsFallbackName() {
        val log = buildNotificationLog(
            listOf(delivery(UUID.randomUUID(), "stranger999", Date(1000))),
            userNames
        )

        assertEquals(listOf("Unknown user"), log[0].recipientNames)
    }
}