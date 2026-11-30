package com.example.magpie_pinecone.backend.adminClasses

import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData

/*
 * AdminImageItem.kt contains the helpers the admin uses to browse and remove uploaded images.
 *
 * Some of the following code is from Antigravity, with prompt:
 *     "Generate a helper interface to hold campsite and profile images,
 *     and make data classes that use that interface to hold images.
 *     Also make helper functions to update the images list of campsites and users."
 */

/**
 * Represents an uploaded image shown on the admin's image screen, tagged with where it came from.
 */
sealed interface AdminImageItem {
    val key: String
    val image: ImageData
    val label: String
    val sourceType: String

    data class CampsiteImage(
        val campsite: Campsite,
        val index: Int,
        override val image: ImageData
    ) : AdminImageItem {
        override val key: String = "campsite_${campsite.ID}_${index}_${image.url ?: image.localUri}"
        override val label: String = campsite.name.ifBlank { "Unnamed campsite" }
        override val sourceType: String = "Campsite Image"
    }

    data class ProfileImageItem(
        val user: User,
        val index: Int,
        override val image: ImageData
    ) : AdminImageItem {
        override val key: String = "profile_${user.id}_${index}_${image.url ?: image.localUri}"
        override val label: String = user.name.ifBlank { "Unnamed user" }
        override val sourceType: String = "Profile Image"
    }
}

/**
 * Whether an image has something that can be shown (a saved URL or a local file).
 */
private fun ImageData.hasDisplayableSource(): Boolean =
    localUri != null || !url.isNullOrBlank()

/**
 * Collects all uploaded campsite and profile images into one list for the admin.
 */
internal fun collectAdminImages(
    campsites: List<Campsite>,
    profiles: List<User>
): List<AdminImageItem> {
    val campsiteItems = campsites.flatMap { campsite ->
        campsite.images.mapIndexedNotNull { index, image ->
            if (image.hasDisplayableSource()) {
                AdminImageItem.CampsiteImage(campsite = campsite, index = index, image = image)
            } else {
                null
            }
        }
    }

    val profileItems = profiles.mapIndexedNotNull { index, user ->
        val image = user.imageData
        if (image != null && image.hasDisplayableSource()) {
            AdminImageItem.ProfileImageItem(user = user, index = index, image = image)
        } else {
            null
        }
    }

    return campsiteItems + profileItems
}

/**
 * Returns a copy of this [Campsite] with [image] removed from its image list.
 * Images are matched by URL when there is one, because the same picture can be
 * loaded again with a slightly different aspect ratio.
 */
internal fun Campsite.withoutImage(image: ImageData): Campsite {
    val updatedImages = images.filterNot { stored ->
        if (!image.url.isNullOrBlank()) stored.url == image.url else stored == image
    }.toMutableList()

    return Campsite(
        ID = ID,
        name = name,
        location = location,
        maxOccupancy = maxOccupancy,
        price = price,
        rating = rating,
        images = updatedImages,
        rulesAndPolicy = rulesAndPolicy,
        availableDates = availableDates.toMutableList(),
        bookedDates = bookedDates.toMutableList(),
        ownerId = ownerId,
        description = description,
        mapLocation = mapLocation,
        tags = tags,
        ratingTotal = ratingTotal,
        ratingCount = ratingCount
    )
}

/**
 * Returns a copy of this [User] with [User.imageData] cleared to null.
 */
internal fun User.withoutImage(): User = User(
    id = id,
    name = name,
    email = email,
    phoneNumber = phoneNumber,
    accountType = accountType,
    rulesAccepted = rulesAccepted,
    imageData = null
)