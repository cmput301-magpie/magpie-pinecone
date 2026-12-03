package com.example.magpie_pinecone.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.firebase.firestore.GeoPoint
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState

/*
 * MapComponents.kt contains the map pieces shared by several screens.
 *
 * Functions:
 * geoPointToLatLng turns a Firestore GeoPoint into a Google Maps LatLng.
 * pineconeMapProperties picks the map settings, using a dark map style in dark mode.
 * LocationPickerMap lets an owner tap the map to pin where their campsite is.
 * CampsiteLocationMap shows a small map with the campsite's pin and a "Get directions" button.
 */

// Where a map starts when there is no location yet (Edmonton)
val DEFAULT_MAP_CENTER = LatLng(53.5461, -113.4938)

/**
 * Turns a Firestore GeoPoint (how we save locations) into a LatLng (what Google Maps uses).
 *
 * @param point The saved location.
 * @return The same location as a LatLng.
 */
fun geoPointToLatLng(point: GeoPoint): LatLng {
    return LatLng(point.latitude, point.longitude)
}

/**
 * Map settings used by every map in the app.
 * In dark mode the map switches to a dark style so it matches the rest of the app.
 *
 * @param showMyLocation Whether to show the blue "you are here" dot (only when permission is granted).
 */
@Composable
fun pineconeMapProperties(showMyLocation: Boolean = false): MapProperties {
    // Our dark theme has a dark background, so check how bright the background is
    val isDarkMode = MaterialTheme.colorScheme.background.luminance() < 0.5f

    return MapProperties(
        mapStyleOptions = if (isDarkMode) MapStyleOptions(DARK_MAP_STYLE) else null,
        isMyLocationEnabled = showMyLocation
    )
}

/**
 * Map where the owner taps to drop a pin on their campsite (US 02.01.02).
 *
 * @param pickedLocation The pin that is currently picked (null = no pin yet).
 * @param onLocationPicked Called with the new spot every time the owner taps the map.
 */
@Composable
fun LocationPickerMap(
    pickedLocation: GeoPoint?,
    onLocationPicked: (GeoPoint) -> Unit
) {
    // Start on the saved pin, or zoomed out over Edmonton for a new campsite
    val startPoint = if (pickedLocation != null) geoPointToLatLng(pickedLocation) else DEFAULT_MAP_CENTER
    val startZoom = if (pickedLocation != null) 12f else 5f

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(startPoint, startZoom)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "Map location",
            style = MaterialTheme.typography.bodyLarge
        )

        // Tell the owner what to do, or where the pin is now
        val hintText = if (pickedLocation == null) {
            "Tap the map to drop a pin on your campsite."
        } else {
            "Pinned at %.4f, %.4f (tap again to move it)".format(pickedLocation.latitude, pickedLocation.longitude)
        }
        Text(
            text = hintText,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        GoogleMap(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(8.dp)),
            cameraPositionState = cameraPositionState,
            properties = pineconeMapProperties(),
            uiSettings = MapUiSettings(zoomControlsEnabled = true),   // + and - buttons
            onMapClick = { tappedSpot ->
                // Save where the owner tapped as a GeoPoint (the type Firestore stores)
                onLocationPicked(GeoPoint(tappedSpot.latitude, tappedSpot.longitude))
            }
        ) {
            // Only draw a pin once the owner has picked a spot
            if (pickedLocation != null) {
                val pinPosition = geoPointToLatLng(pickedLocation)
                val markerState = remember(pinPosition) { MarkerState(position = pinPosition) }

                Marker(
                    state = markerState,
                    title = "Your campsite"
                )
            }
        }
    }
}

/**
 * Small map showing where a campsite is, with a "Get directions" button under it.
 * Shows nothing if the owner never pinned the campsite.
 *
 * @param campsite The campsite to show on the map.
 */
@Composable
fun CampsiteLocationMap(
    campsite: Campsite
) {
    val mapLocation = campsite.mapLocation
    if (mapLocation == null) {
        return   // No pin saved, so there is nothing to show
    }

    val context = LocalContext.current
    val pinPosition = geoPointToLatLng(mapLocation)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(pinPosition, 12f)
    }
    val markerState = remember(pinPosition) { MarkerState(position = pinPosition) }

    Column {
        GoogleMap(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(180.dp)
                .clip(RoundedCornerShape(8.dp)),
            cameraPositionState = cameraPositionState,
            properties = pineconeMapProperties(),
            // Just a preview, so turn off dragging and zooming (the page scrolls instead)
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                scrollGesturesEnabled = false,
                zoomGesturesEnabled = false,
                rotationGesturesEnabled = false,
                tiltGesturesEnabled = false,
                mapToolbarEnabled = false
            )
        ) {
            Marker(
                state = markerState,
                title = campsite.name
            )
        }

        TextButton(
            onClick = {
                // Opens Google Maps (the app, or the website) with directions to the campsite
                val url = "https://www.google.com/maps/dir/?api=1&destination=${mapLocation.latitude},${mapLocation.longitude}"
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
        ) {
            Icon(
                imageVector = Icons.Filled.Directions,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text("Get directions")
        }
    }
}

// Dark map colours (Google's "night" style), used when the app is in dark mode
private const val DARK_MAP_STYLE = """
[
  {"elementType": "geometry", "stylers": [{"color": "#242f3e"}]},
  {"elementType": "labels.text.stroke", "stylers": [{"color": "#242f3e"}]},
  {"elementType": "labels.text.fill", "stylers": [{"color": "#746855"}]},
  {"featureType": "poi.park", "elementType": "geometry", "stylers": [{"color": "#263c3f"}]},
  {"featureType": "road", "elementType": "geometry", "stylers": [{"color": "#38414e"}]},
  {"featureType": "road", "elementType": "labels.text.fill", "stylers": [{"color": "#9ca5b3"}]},
  {"featureType": "water", "elementType": "geometry", "stylers": [{"color": "#17263c"}]},
  {"featureType": "water", "elementType": "labels.text.fill", "stylers": [{"color": "#515c6d"}]}
]
"""