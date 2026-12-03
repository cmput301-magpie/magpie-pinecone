package com.example.magpie_pinecone.backend.campsiteClasses

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * CampsiteDistance.kt has the math for the "campsites near me" map (WOW factor).
 *
 * NearbyCampsite pairs a campsite with how far away it is.
 * distanceKm finds the distance between two points on Earth.
 * campsitesWithinRadius keeps only the campsites inside a circle, closest first.
 */

/**
 * A campsite together with how far it is from the entrant.
 *
 * @property campsite The campsite.
 * @property distanceKm How far away it is, in kilometres.
 */
data class NearbyCampsite(
    val campsite: Campsite,
    val distanceKm: Double
)

/**
 * Straight-line distance between two points on Earth, in km (the "haversine" formula).
 */
fun distanceKm(
    lat1: Double,
    lng1: Double,
    lat2: Double,
    lng2: Double
): Double {
    val earthRadiusKm = 6371.0

    // How far apart the points are, in radians
    val latDifference = Math.toRadians(lat2 - lat1)
    val lngDifference = Math.toRadians(lng2 - lng1)

    val a = sin(latDifference / 2) * sin(latDifference / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(lngDifference / 2) * sin(lngDifference / 2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))

    return earthRadiusKm * c
}

/**
 * Keeps only the campsites within [radiusKm] of the centre point, closest first.
 * Campsites without a map pin are skipped.
 */
fun campsitesWithinRadius(
    campsites: List<Campsite>,
    centerLat: Double,
    centerLng: Double,
    radiusKm: Double
): List<NearbyCampsite> {
    val nearby = mutableListOf<NearbyCampsite>()

    for (campsite in campsites) {
        val point = campsite.mapLocation ?: continue   // No pin, so we can't measure it

        val distance = distanceKm(centerLat, centerLng, point.latitude, point.longitude)
        if (distance <= radiusKm) {
            nearby.add(NearbyCampsite(campsite, distance))
        }
    }

    // Closest campsite first
    return nearby.sortedBy { it.distanceKm }
}