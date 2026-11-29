package com.example.magpie_pinecone.backendTests.messageClassesTests

import com.example.magpie_pinecone.backend.messageClasses.Message
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.util.Date

class MessageTests {

    @Test
    fun baseConstructors() {
        // Firestore needs every class object to have base constructors
        val before = Date()
        val message = Message()
        val after = Date()

        assertEquals("", message.id)
        assertEquals("", message.reservationID)
        assertEquals("", message.campsiteID)
        assertEquals("", message.senderID)
        assertEquals("", message.senderName)
        assertEquals("", message.recipientID)
        assertEquals("", message.text)

        // Default date is "now", so it should fall between before and after
        assertFalse(message.sentAt.before(before))
        assertFalse(message.sentAt.after(after))
    }

    @Test
    fun valuedConstructors() {
        val date = Date(0)
        val message = Message(
            id = "abc123",
            reservationID = "res123",
            campsiteID = "camp123",
            senderID = "entrant123",
            senderName = "Baby Gronk",
            recipientID = "owner123",
            text = "Is there firewood?",
            sentAt = date
        )

        // Every value passed in should be stored
        assertEquals("abc123", message.id)
        assertEquals("res123", message.reservationID)
        assertEquals("camp123", message.campsiteID)
        assertEquals("entrant123", message.senderID)
        assertEquals("Baby Gronk", message.senderName)
        assertEquals("owner123", message.recipientID)
        assertEquals("Is there firewood?", message.text)
        assertEquals(date, message.sentAt)
    }

    @Test
    fun twoMessages_doNotShare() {
        val first = Message()
        val second = Message()

        // Changing one message must not change the other
        first.text = "Hello"
        assertNotEquals(first.text, second.text)
    }
}