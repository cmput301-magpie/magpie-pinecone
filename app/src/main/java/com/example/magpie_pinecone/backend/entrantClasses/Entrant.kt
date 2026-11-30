package com.example.magpie_pinecone.backend.entrantClasses

import com.example.magpie_pinecone.backend.UserClasses.AccountType
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.reservationClasses.Reservation
import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData

/**
 * Encapsulates the Firestore document id, personal information, reservations, settings
 * and role associated with an entrant user of the application.
 * Used in Entrant, Admin, and Owner workflows.
 * Inherited from User class.
 *
 * @property activeReservations This entrant’s active reservations.
 * @property pastReservations This entrant’s past reservations.
 * @property notifOptOut Whether this entrant has opted out of notifications.
 * @constructor Creates an Entrant class.
 */
class Entrant (
    id: String = "",
    name: String = "",
    email: String = "",
    phoneNumber: String = "",
    var activeReservations: MutableList<Reservation> = mutableListOf<Reservation>(),
    var pastReservations: MutableList<Reservation> = mutableListOf<Reservation>(),
    var notifOptOut: Boolean = false,
): User(id, name, email, phoneNumber, accountType = AccountType.Entrant) {
}