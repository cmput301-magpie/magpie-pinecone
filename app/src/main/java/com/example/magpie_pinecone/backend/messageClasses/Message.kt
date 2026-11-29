package com.example.magpie_pinecone.backend.messageClasses

import java.util.Date

/**
 * Stores the data associated with a message between an entrant and a campsite owner.
 * Every message belongs to one reservation, so each reservation has its own conversation.
 *
 * @property id The unique id of this message.
 * @property reservationID The id of the reservation this conversation is about.
 * @property campsiteID The id of the campsite of that reservation.
 * @property senderID The id of the user who sent this message (entrant or owner).
 * @property senderName The sender's name when the message was sent.
 * @property recipientID The id of the user this message was sent to.
 * @property text The message content.
 * @property sentAt When this message was sent.
 * @constructor Creates a Message class
 */
class Message(
    var id: String = "",
    var reservationID: String = "",
    var campsiteID: String = "",
    var senderID: String = "",
    var senderName: String = "",
    var recipientID: String = "",
    var text: String = "",
    var sentAt: Date = Date()
)