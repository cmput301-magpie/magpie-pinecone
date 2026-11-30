package com.example.magpie_pinecone.backendTests.sharedDataClassesTests

import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test

class ImageDataTests {

    @Test
    fun baseConstructors() {
        val image = ImageData()   // Firestore needs every class object to have base constructors

        assertNull(image.url)
        assertEquals(1f, image.aspectRatio, 0f)   // last number is the allowed difference for floats
        assertNull(image.localUri)
    }

    @Test
    fun valuedConstructors() {
        val image = ImageData(url = "https://example.com/gronk.jpg", aspectRatio = 1.5f)

        assertEquals("https://example.com/gronk.jpg", image.url)
        assertEquals(1.5f, image.aspectRatio, 0f)
    }

    @Test
    fun zeroAspectRatio_isRejected() {
        // A picture can't have 0 width or height
        assertThrows(IllegalArgumentException::class.java) {
            ImageData(aspectRatio = 0f)
        }
    }

    @Test
    fun negativeAspectRatio_isRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            ImageData(aspectRatio = -1f)
        }
    }

    @Test
    fun twoImages_sameUrl_areEqual() {
        // Deleting an image finds it in the list by comparing, so same URL means same image
        val a = ImageData(url = "https://example.com/gronk.jpg")
        val b = ImageData(url = "https://example.com/gronk.jpg")

        assertEquals(a, b)
    }

    @Test
    fun twoImages_differentUrl_areNotEqual() {
        val a = ImageData(url = "https://example.com/gronk1.jpg")
        val b = ImageData(url = "https://example.com/gronk2.jpg")

        assertNotEquals(a, b)
    }
}