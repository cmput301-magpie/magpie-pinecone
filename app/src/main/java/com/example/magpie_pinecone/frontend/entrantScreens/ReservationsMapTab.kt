package com.example.magpie_pinecone.frontend.entrantScreens

import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.CampsiteDB
import com.example.magpie_pinecone.backend.reservationClasses.Reservation
import com.example.magpie_pinecone.backend.reservationClasses.ReservationDB
import com.example.magpie_pinecone.ui.components.DEFAULT_MAP_CENTER
import com.example.magpie_pinecone.ui.components.geoPointToLatLng
import com.example.magpie_pinecone.ui.components.pineconeMapProperties
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import java.text.SimpleDateFormat
import java.util.Locale

/*
 * ReservationsMapTab.kt shows the entrant's past and active reservations on a map (WOW factor: Reservation map).
 *
 * Composable Functions:
 * ReservationsMapTab displays one pin per reservation: solid for active, faded for past.
 */

/**
 * Map of the entrant's active and past reservations.
 *
 * @param campsiteDB Database used to look up each reservation's campsite.
 * @param modifier Size of the map (the reservations screen gives it the leftover space).
 */
@Composable
fun ReservationsMapTab(
    campsiteDB: CampsiteDB,
    modifier: Modifier = Modifier
) {
    val reservationDB = remember { ReservationDB() }
    // Android ID is the user's ID (same as the other reservation tabs)
    val context = LocalContext.current
    val androidId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)

    var activeReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var pastReservations by remember { mutableStateOf<List<Reservation>>(emptyList()) }
    var campsites by remember { mutableStateOf<Map<String, Campsite>>(emptyMap()) }   // by campsite ID
    var mapLoaded by remember { mutableStateOf(false) }

    // Load both kinds of reservations, leaving out cancelled ones
    LaunchedEffect(Unit) {
        reservationDB.getActiveReservationsByEntrant(androidId) { loaded ->
            activeReservations = loaded.filter { !it.isCancelled }
        }
        reservationDB.getPastReservationsByEntrant(androidId) { loaded ->
            pastReservations = loaded.filter { !it.isCancelled }
        }
    }

    val allReservations = activeReservations + pastReservations

    // Look up each campsite once, so we know where to put its pin
    LaunchedEffect(allReservations) {
        allReservations
            .map { it.campsiteID }
            .distinct()
            .filter { it !in campsites }
            .forEach { campsiteId ->
                campsiteDB.readCampsite(campsiteId) { campsite ->
                    if (campsite != null) {
                        campsites = campsites + (campsiteId to campsite)
                    }
                }
            }
    }

    // Spots we can actually pin (campsite loaded and has a map location)
    val pinnedPoints = allReservations.mapNotNull { reservation ->
        campsites[reservation.campsiteID]?.mapLocation?.let { geoPointToLatLng(it) }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_MAP_CENTER, 5f)
    }

    // Zoom so every pin fits on screen
    LaunchedEffect(mapLoaded, pinnedPoints.size) {
        if (mapLoaded && pinnedPoints.isNotEmpty()) {
            if (pinnedPoints.size == 1) {
                // Only one pin: just zoom in on it
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(pinnedPoints[0], 11f), 700)
            } else {
                val boundsBuilder = LatLngBounds.builder()
                for (point in pinnedPoints) {
                    boundsBuilder.include(point)
                }
                cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 80), 700)
            }
        }
    }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = if (pinnedPoints.isEmpty()) {
                "No reservations with a map location yet."
            } else {
                "Solid pins = active reservations, faded pins = past stays"
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(top = 8.dp, bottom = 16.dp)
                .clip(RoundedCornerShape(12.dp))
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = pineconeMapProperties(),
                uiSettings = MapUiSettings(zoomControlsEnabled = false),
                onMapLoaded = { mapLoaded = true }
            ) {
                for (reservation in allReservations) {
                    val campsite = campsites[reservation.campsiteID] ?: continue   // Not loaded yet
                    val mapLocation = campsite.mapLocation ?: continue            // Campsite has no pin
                    val position = geoPointToLatLng(mapLocation)

                    val isActive = reservation in activeReservations
                    val dates = dateFormat.format(reservation.startDate) + " - " + dateFormat.format(reservation.endDate)

                    key(reservation.ID) {
                        val markerState = remember(position) { MarkerState(position = position) }

                        Marker(
                            state = markerState,
                            title = campsite.name,
                            snippet = if (isActive) "Active: $dates" else "Past: $dates",
                            icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_VIOLET),
                            alpha = if (isActive) 1f else 0.45f   // Past stays are faded
                        )
                    }
                }
            }
        }
    }
}