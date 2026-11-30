package com.example.magpie_pinecone.backendTests.campsiteClassesTests

import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.google.firebase.firestore.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import org.junit.Assert.assertFalse

class CampsiteTests {

    @Test
    fun baseConstructors() {
        val campsite = Campsite()   // Firestore needs every class object to have base constructors

        assertEquals("", campsite.ID)
        assertEquals("", campsite.name)
        assertEquals("", campsite.location)
        assertEquals(0, campsite.maxOccupancy)
        assertEquals(0.0, campsite.price, 0.0)    // last number is the allowed difference for doubles
        assertEquals(0.0, campsite.rating, 0.0)
        assertTrue(campsite.images.isEmpty())
        assertEquals("", campsite.rulesAndPolicy)
        assertEquals(90, campsite.availableDates.size)   // a new campsite starts with the next 90 days available
        //        assertTrue(campsite.bookedDates.isEmpty())
        assertEquals("", campsite.ownerId)
        assertEquals("", campsite.description)
        assertNull(campsite.mapLocation)
        assertTrue(campsite.tags.isEmpty())
        assertEquals(0, campsite.ratingTotal)
        assertEquals(0, campsite.ratingCount)
    }

    @Test
    fun valuedConstructors() {
        val day1 = Date(1_800_000_000_000)   // fixed dates so the test always gives the same result
        val day2 = Date(1_800_086_400_000)   // 1 day after day1
        val location = GeoPoint(53.5461, -113.4938)   // Edmonton

        val campsite = Campsite(
            ID = "campsite123",
            name = "Lakeview",
            location = "Jasper, AB",
            maxOccupancy = 6,
            price = 45.50,
            rating = 4.5,
            images = mutableListOf(),
            rulesAndPolicy = "No campfires after 11pm",
            availableDates = mutableListOf(day1),
            bookedDates = mutableListOf(day2),
            ownerId = "abc123",
            description = "Quiet spot by the lake",
            mapLocation = location,
            tags = listOf("lake", "pet friendly"),
            ratingTotal = 9,
            ratingCount = 2
        )

        assertEquals("campsite123", campsite.ID)
        assertEquals("Lakeview", campsite.name)
        assertEquals("Jasper, AB", campsite.location)
        assertEquals(6, campsite.maxOccupancy)
        assertEquals(45.50, campsite.price, 0.0)
        assertEquals(4.5, campsite.rating, 0.0)
        assertTrue(campsite.images.isEmpty())
        assertEquals("No campfires after 11pm", campsite.rulesAndPolicy)
        assertEquals(listOf(day1), campsite.availableDates)
        assertEquals(listOf(day2), campsite.bookedDates)
        assertEquals("abc123", campsite.ownerId)
        assertEquals("Quiet spot by the lake", campsite.description)
        assertEquals(location, campsite.mapLocation)
        assertEquals(listOf("lake", "pet friendly"), campsite.tags)
        assertEquals(9, campsite.ratingTotal)
        assertEquals(2, campsite.ratingCount)
    }

    @Test
    fun campsite_fieldsCanBeUpdated() {
        val campsite = Campsite()

        // All fields are "var", so the owner can update campsite details later
        campsite.ID = "xyz789"
        campsite.name = "Hilltop"
        campsite.location = "Banff, AB"
        campsite.maxOccupancy = 4
        campsite.price = 30.0
        campsite.rating = 3.8
        campsite.images = mutableListOf()
        campsite.rulesAndPolicy = "No pets"
        campsite.ownerId = "owner789"
        campsite.description = "Great view"
        campsite.tags = listOf("mountain")

        assertEquals("xyz789", campsite.ID)
        assertEquals("Hilltop", campsite.name)
        assertEquals("Banff, AB", campsite.location)
        assertEquals(4, campsite.maxOccupancy)
        assertEquals(30.0, campsite.price, 0.0)
        assertEquals(3.8, campsite.rating, 0.0)
        assertTrue(campsite.images.isEmpty())
        assertEquals("No pets", campsite.rulesAndPolicy)
        assertEquals("owner789", campsite.ownerId)
        assertEquals("Great view", campsite.description)
        assertEquals(listOf("mountain"), campsite.tags)
    }

    @Test
    fun campsite_dateCanMoveToBooked() {
        val day1 = Date(1_800_000_000_000)
        val day2 = Date(1_800_086_400_000)
        val campsite = Campsite(availableDates = mutableListOf(day1, day2))

        // Someone books day1, so it moves from available to booked
        campsite.availableDates = (campsite.availableDates - day1).toMutableList()
        campsite.bookedDates = (campsite.bookedDates + day1).toMutableList()

        assertEquals(listOf(day2), campsite.availableDates)
        assertEquals(listOf(day1), campsite.bookedDates)
    }

    @Test
    fun twoCampsites_doNotShareData() {
        val a = Campsite(ID = "a")
        val b = Campsite(ID = "b")

        // Changing a should not change b
        a.name = "Changed Name"
        a.tags = listOf("forest")
        a.availableDates = mutableListOf(Date())

        assertEquals("", b.name)
        assertTrue(b.tags.isEmpty())
        assertEquals(90, b.availableDates.size)   // b keeps its own 90 days
    }

    @Test
    fun addAvailableDates_calledTwice_noDuplicates() {
        val campsite = Campsite()   // starts with the next 90 days
        campsite.addAvailableDates()

        // The same days aren't added a second time
        assertEquals(90, campsite.availableDates.size)
    }

    @Test
    fun addAvailableDates_skipsBookedDays() {
        val today = Campsite().availableDates[0]   // today at midnight, the same way the class makes it

        // A campsite with today already booked (not empty, so the constructor doesn't add days)
        val campsite = Campsite(availableDates = mutableListOf(), bookedDates = mutableListOf(today))
        campsite.addAvailableDates()

        // Today is booked, so only the other 89 days become available
        assertEquals(89, campsite.availableDates.size)
        assertFalse(campsite.availableDates.contains(today))
    }
}