package com.example.magpie_pinecone.backendTests.messageClassesTests

import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.messageClasses.Message
import com.example.magpie_pinecone.backend.messageClasses.MessageLogEntry
import com.example.magpie_pinecone.backend.messageClasses.buildMessageLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class MessageLogEntryTests {

    // Sample data used by the buildMessageLog tests
    private val campsites = mapOf(
        "camp123" to Campsite(ID = "camp123", name = "Sample Campsite", ownerId = "owner123")
    )
    private val userNames = mapOf(
        "owner123" to "Campsite Owner",
        "entrant123" to "Baby Gronk"
    )

    // A message from the owner to the entrant
    private fun ownerMessage(text: String, sentAt: Date) = Message(
        campsiteID = "camp123",
        senderID = "owner123",
        senderName = "Campsite Owner",
        recipientID = "entrant123",
        text = text,
        sentAt = sentAt
    )

    @Test
    fun baseConstructors() {
        // Firestore needs every class object to have base constructors
        val entry = MessageLogEntry()

        assertEquals("", entry.ownerName)
        assertEquals("", entry.entrantName)
        assertEquals("", entry.campsiteName)
        assertEquals("", entry.text)
    }

    @Test
    fun valuedConstructors() {
        val date = Date(0)
        val entry = MessageLogEntry(
            ownerName = "Campsite Owner",
            entrantName = "Baby Gronk",
            campsiteName = "Sample Campsite",
            text = "Hello",
            sentAt = date
        )

        // Every value passed in should be stored
        assertEquals("Campsite Owner", entry.ownerName)
        assertEquals("Baby Gronk", entry.entrantName)
        assertEquals("Sample Campsite", entry.campsiteName)
        assertEquals("Hello", entry.text)
        assertEquals(date, entry.sentAt)
    }

    @Test
    fun log_ownerMessage_isLoggedWithNames() {
        val log = buildMessageLog(listOf(ownerMessage("Hello", Date())), campsites, userNames)

        // Each entry shows the owner, entrant, campsite and message
        assertEquals(1, log.size)
        assertEquals("Campsite Owner", log[0].ownerName)
        assertEquals("Baby Gronk", log[0].entrantName)
        assertEquals("Sample Campsite", log[0].campsiteName)
        assertEquals("Hello", log[0].text)
    }

    @Test
    fun log_entrantMessage_isNotLogged() {
        // Entrant-to-owner messages are not part of this log
        val entrantMessage = Message(
            campsiteID = "camp123",
            senderID = "entrant123",
            recipientID = "owner123",
            text = "Is there firewood?"
        )

        assertTrue(buildMessageLog(listOf(entrantMessage), campsites, userNames).isEmpty())
    }

    @Test
    fun log_deletedCampsite_isNotLogged() {
        // Without the campsite we can't tell who the owner is
        val message = ownerMessage("Hello", Date()).apply { campsiteID = "deleted999" }

        assertTrue(buildMessageLog(listOf(message), campsites, userNames).isEmpty())
    }

    @Test
    fun log_unknownEntrant_showsFallbackName() {
        val message = ownerMessage("Hello", Date()).apply { recipientID = "stranger999" }

        assertEquals("Unknown entrant", buildMessageLog(listOf(message), campsites, userNames)[0].entrantName)
    }

    @Test
    fun log_isNewestFirst() {
        // Messages arrive from Firestore in any order
        val log = buildMessageLog(
            listOf(
                ownerMessage("first", Date(1000)),
                ownerMessage("third", Date(3000)),
                ownerMessage("second", Date(2000))
            ),
            campsites,
            userNames
        )

        assertEquals(listOf("third", "second", "first"), log.map { it.text })
    }
}