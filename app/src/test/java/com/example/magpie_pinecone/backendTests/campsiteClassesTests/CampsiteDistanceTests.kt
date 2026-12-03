package com.example.magpie_pinecone.backendTests.campsiteClassesTests

import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.campsitesWithinRadius
import com.example.magpie_pinecone.backend.campsiteClasses.distanceKm
import com.google.firebase.firestore.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CampsiteDistanceTests {

    // The "entrant" stands in Edmonton for all of these tests
    private val edmontonLat = 53.5461
    private val edmontonLng = -113.4938

    @Test
    fun distanceKm_samePointIsZero() {
        val distance = distanceKm(edmontonLat, edmontonLng, edmontonLat, edmontonLng)

        assertEquals(0.0, distance, 0.001)   // last number is the allowed difference for doubles
    }

    @Test
    fun distanceKm_edmontonToCalgary() {
        // Edmonton to Calgary is about 280 km in a straight line
        val distance = distanceKm(edmontonLat, edmontonLng, 51.0447, -114.0719)

        assertTrue(distance > 270 && distance < 290)
    }

    @Test
    fun campsitesWithinRadius_keepsOnlyCloseCampsites() {
        val close = Campsite(ID = "abc123", name = "Elk Island", mapLocation = GeoPoint(53.6, -112.9))     // about 40 km away
        val far = Campsite(ID = "xyz789", name = "Jasper", mapLocation = GeoPoint(52.8737, -118.0814))    // about 315 km away

        val result = campsitesWithinRadius(listOf(close, far), edmontonLat, edmontonLng, 100.0)

        // Only the close campsite is inside a 100 km circle
        assertEquals(1, result.size)
        assertEquals("abc123", result[0].campsite.ID)
    }

    @Test
    fun campsitesWithinRadius_skipsCampsitesWithNoPin() {
        val noPin = Campsite(ID = "abc123", name = "Baby Gronk Camp")   // mapLocation is null

        val result = campsitesWithinRadius(listOf(noPin), edmontonLat, edmontonLng, 500.0)

        // A campsite with no pin can't be measured, so it is left out
        assertTrue(result.isEmpty())
    }

    @Test
    fun campsitesWithinRadius_closestComesFirst() {
        val far = Campsite(ID = "xyz789", mapLocation = GeoPoint(52.8737, -118.0814))   // Jasper
        val close = Campsite(ID = "abc123", mapLocation = GeoPoint(53.6, -112.9))       // Elk Island

        val result = campsitesWithinRadius(listOf(far, close), edmontonLat, edmontonLng, 500.0)

        // Even though Jasper was first in the list, Elk Island is closer so it comes first
        assertEquals("abc123", result[0].campsite.ID)
        assertEquals("xyz789", result[1].campsite.ID)
    }
}