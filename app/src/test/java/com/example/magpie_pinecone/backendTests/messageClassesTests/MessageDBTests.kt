package com.example.magpie_pinecone.backendTests.messageClassesTests

import com.example.magpie_pinecone.backend.messageClasses.Message
import com.example.magpie_pinecone.backend.messageClasses.canMessage
import com.example.magpie_pinecone.backend.messageClasses.oldestFirst
import com.example.magpie_pinecone.backend.messageClasses.recipientFor
import com.example.magpie_pinecone.backend.reservationClasses.Reservation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class MessageDBTests {

    // Sample reservation used by every test
    private val reservation = Reservation(
        ID = "res123",
        entrantID = "entrant123",
        ownerID = "owner123",
        campsiteID = "camp123"
    )

    @Test
    fun canMessage_entrantOnReservation_isAllowed() {
        assertTrue(canMessage(reservation, "entrant123"))
    }

    @Test
    fun canMessage_ownerOfCampsite_isAllowed() {
        assertTrue(canMessage(reservation, "owner123"))
    }

    @Test
    fun canMessage_otherUser_isNotAllowed() {
        // Entrants can only message owners of campsites they have a reservation for
        assertFalse(canMessage(reservation, "stranger999"))
    }

    @Test
    fun canMessage_emptyID_isNotAllowed() {
        assertFalse(canMessage(reservation, ""))
    }

    @Test
    fun recipient_entrantSends_goesToOwner() {
        assertEquals("owner123", recipientFor(reservation, "entrant123"))
    }

    @Test
    fun recipient_ownerSends_goesToEntrant() {
        assertEquals("entrant123", recipientFor(reservation, "owner123"))
    }

    @Test
    fun oldestFirst_putsMessagesInOrderSent() {
        // Messages arrive from Firestore in any order
        val newest = Message(text = "third", sentAt = Date(3000))
        val oldest = Message(text = "first", sentAt = Date(1000))
        val middle = Message(text = "second", sentAt = Date(2000))

        val sorted = oldestFirst(listOf(newest, oldest, middle))

        assertEquals(listOf("first", "second", "third"), sorted.map { it.text })
    }
}