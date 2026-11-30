package com.example.magpie_pinecone.backendTests.adminClassesTests

import com.example.magpie_pinecone.backend.UserClasses.AccountType
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.adminClasses.AdminImageItem
import com.example.magpie_pinecone.backend.adminClasses.collectAdminImages
import com.example.magpie_pinecone.backend.adminClasses.withoutImage
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/*
The following tests were generated with Antigravity, with prompt:
    "Write unit tests in AdminHandlerTests for collectAdminImages, Campsite.withoutImage, and User.withoutImage."
 */

class AdminHandlerTests {

    @Test
    fun collectAdminImages_collectsCampsiteAndProfileImages() {
        val campsite = Campsite(
            ID = "site1",
            name = "Pine Ridge",
            images = mutableListOf(
                ImageData(url = "https://example.com/site1.jpg", aspectRatio = 16f / 9f),
                ImageData(url = "", aspectRatio = 1f)
            )
        )
        val userWithImage = User(
            id = "user1",
            name = "Baby Gronk",
            imageData = ImageData(url = "https://example.com/user1.jpg", aspectRatio = 1f)
        )
        val userWithoutImage = User(
            id = "user2",
            name = "No Avatar",
            imageData = null
        )

        val items = collectAdminImages(
            campsites = listOf(campsite),
            profiles = listOf(userWithImage, userWithoutImage)
        )

        assertEquals(2, items.size)

        val campsiteItem = items[0] as AdminImageItem.CampsiteImage
        assertEquals("site1", campsiteItem.campsite.ID)
        assertEquals("Pine Ridge", campsiteItem.label)
        assertEquals("Campsite Image", campsiteItem.sourceType)
        assertEquals("https://example.com/site1.jpg", campsiteItem.image.url)

        val profileItem = items[1] as AdminImageItem.ProfileImageItem
        assertEquals("user1", profileItem.user.id)
        assertEquals("Baby Gronk", profileItem.label)
        assertEquals("Profile Image", profileItem.sourceType)
        assertEquals("https://example.com/user1.jpg", profileItem.image.url)
    }

    @Test
    fun collectAdminImages_usesFallbackLabelsWhenBlank() {
        val campsite = Campsite(
            ID = "site1",
            name = " ",
            images = mutableListOf(ImageData(url = "https://example.com/site1.jpg"))
        )
        val user = User(
            id = "user1",
            name = "",
            imageData = ImageData(url = "https://example.com/user1.jpg")
        )

        val items = collectAdminImages(listOf(campsite), listOf(user))

        assertEquals("Unnamed campsite", items[0].label)
        assertEquals("Unnamed user", items[1].label)
    }

    @Test
    fun campsiteWithoutImage_removesTargetImageAndPreservesOthers() {
        val first = ImageData(url = "https://example.com/1.jpg", aspectRatio = 1.5f)
        val second = ImageData(url = "https://example.com/2.jpg", aspectRatio = 1.0f)
        val campsite = Campsite(
            ID = "site1",
            name = "Pine Ridge",
            location = "Alberta",
            maxOccupancy = 6,
            price = 45.0,
            images = mutableListOf(first, second)
        )

        val updated = campsite.withoutImage(first)

        assertEquals(listOf(second), updated.images)
        assertEquals("site1", updated.ID)
        assertEquals("Pine Ridge", updated.name)
        assertEquals("Alberta", updated.location)
        assertEquals(6, updated.maxOccupancy)
        assertEquals(45.0, updated.price, 0.001)
    }

    @Test
    fun campsiteWithoutImage_matchesByUrlWhenImageInstanceDiffers() {
        val stored = ImageData(url = "https://example.com/1.jpg", aspectRatio = 1.5f)
        val targetWithDifferentAspect = ImageData(url = "https://example.com/1.jpg", aspectRatio = 1.0f)
        val campsite = Campsite(
            ID = "site1",
            images = mutableListOf(stored)
        )

        val updated = campsite.withoutImage(targetWithDifferentAspect)

        assertTrue(updated.images.isEmpty())
    }

    @Test
    fun userWithoutImage_clearsImageDataAndPreservesFields() {
        val user = User(
            id = "user1",
            name = "Baby Gronk",
            email = "bg@example.com",
            phoneNumber = "555-1234",
            accountType = AccountType.Entrant,
            rulesAccepted = true,
            imageData = ImageData(url = "https://example.com/avatar.jpg")
        )

        val updated = user.withoutImage()

        assertNull(updated.imageData)
        assertEquals("user1", updated.id)
        assertEquals("Baby Gronk", updated.name)
        assertEquals("bg@example.com", updated.email)
        assertEquals("555-1234", updated.phoneNumber)
        assertEquals(AccountType.Entrant, updated.accountType)
        assertTrue(updated.rulesAccepted)
    }
}
