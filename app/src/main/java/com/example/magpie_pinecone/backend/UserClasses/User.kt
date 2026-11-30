package com.example.magpie_pinecone.backend.UserClasses

import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData

enum class AccountType {
    Entrant,
    Owner,
    Admin
}

/**
 * Encapsulates the Firestore document id, personal information and general information
 * associated with a user of the application. Base class for entrants, owners and admins since they
 * share many of the same properties.
 *
 * @property id The ID of this user. The ID is automatically generated using the device ID of the device the user accesses the application through.
 * @property name The name of this user.
 * @property email The email address of this user.
 * @property phoneNumber The phone number of this user.
 * @property accountType The type of this user (entrant, owner, or admin).
 * @property rulesAccepted Whether this user has confirmed the campsite rules and policies.
 * @constructor Creates a user class.
 */
open class User(
    var id: String = "",
    var name: String = "",
    var email: String = "",
    var phoneNumber: String = "",
    var accountType: AccountType = AccountType.Entrant,
    var rulesAccepted: Boolean = false,
    var imageData: ImageData? = null
)