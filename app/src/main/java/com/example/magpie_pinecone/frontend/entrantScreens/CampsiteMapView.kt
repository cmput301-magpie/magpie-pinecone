package com.example.magpie_pinecone.frontend.entrantScreens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.campsiteClasses.NearbyCampsite
import com.example.magpie_pinecone.backend.campsiteClasses.campsitesWithinRadius
import com.example.magpie_pinecone.ui.components.DEFAULT_MAP_CENTER
import com.example.magpie_pinecone.ui.components.geoPointToLatLng
import com.example.magpie_pinecone.ui.components.pineconeMapProperties
import com.example.magpie_pinecone.ui.theme.PineconePurple
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.maps.android.compose.Circle
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.cos

/*
 * CampsiteMapView.kt shows campsites on a map within a chosen radius of the entrant (WOW factor: Map view).
 *
 * Composable Functions:
 * CampsiteMapView displays the radius slider, the map with pins, and a card for the tapped campsite.
 *
 * Helper Functions:
 * checkLocationPermission checks if the app may read the phone's location.
 * getCurrentLocation asks the phone where it is.
 * circleBounds finds the box around the search circle, so the camera can zoom to fit it.
 */

/**
 * Map of the search results around the entrant's location.
 * Green pins have open dates, red pins are fully booked.
 *
 * @param campsites The campsites from the search (filters still apply).
 * @param onCampsiteClick Opens the details of a campsite.
 * @param modifier Size of the map view (the search screen gives it the leftover space).
 */
@Composable
fun CampsiteMapView(
    campsites: List<Campsite>,
    onCampsiteClick: (Campsite) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    // Whether we are allowed to read the phone's location
    var hasLocationPermission by remember { mutableStateOf(checkLocationPermission(context)) }

    // Shows Android's "Allow location?" popup and saves the answer
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { answers ->
        // Precise or approximate location are both good enough
        hasLocationPermission = answers.values.any { it }
    }

    var userLocation by remember { mutableStateOf<LatLng?>(null) }        // null until we know it
    var radiusKm by remember { mutableFloatStateOf(50f) }                  // search radius in km
    var selected by remember { mutableStateOf<NearbyCampsite?>(null) }     // pin the entrant tapped
    var mapLoaded by remember { mutableStateOf(false) }                    // camera can only move after loading

    // Ask for location permission when the map first opens
    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // Once we have permission, find where the phone is
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            getCurrentLocation(context) { location ->
                userLocation = location
            }
        }
    }

    // Measure from the entrant, or from Edmonton if we don't know where they are
    val center = userLocation ?: DEFAULT_MAP_CENTER
    val nearby = campsitesWithinRadius(campsites, center.latitude, center.longitude, radiusKm.toDouble())

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(center, 8f)
    }

    // Smoothly zoom so the whole circle fits whenever the centre or radius changes
    LaunchedEffect(mapLoaded, center, radiusKm) {
        if (mapLoaded) {
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngBounds(circleBounds(center, radiusKm.toDouble()), 60),
                700   // milliseconds
            )
        }
    }

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        val whereText = if (userLocation != null) "you" else "Edmonton"
        Text(
            text = "${nearby.size} campsites within ${radiusKm.toInt()} km of $whereText",
            style = MaterialTheme.typography.bodyLarge
        )

        // Drag to change the search radius (5 to 500 km)
        Slider(
            value = radiusKm,
            onValueChange = { radiusKm = it },
            valueRange = 5f..500f
        )

        Text(
            text = "Green pin = has open dates, red pin = fully booked",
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
                properties = pineconeMapProperties(showMyLocation = hasLocationPermission),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = hasLocationPermission
                ),
                onMapLoaded = { mapLoaded = true },
                onMapClick = { selected = null }   // Tapping empty map hides the card
            ) {
                // The search radius as a see-through purple circle
                Circle(
                    center = center,
                    radius = radiusKm * 1000.0,   // the map wants metres
                    fillColor = PineconePurple.copy(alpha = 0.12f),
                    strokeColor = PineconePurple,
                    strokeWidth = 4f
                )

                // One pin for every campsite inside the circle
                for (item in nearby) {
                    val mapLocation = item.campsite.mapLocation ?: continue
                    val position = geoPointToLatLng(mapLocation)

                    // Green if the campsite still has open dates, red if it is fully booked
                    val pinColor = if (item.campsite.availableDates.isNotEmpty()) {
                        BitmapDescriptorFactory.HUE_GREEN
                    } else {
                        BitmapDescriptorFactory.HUE_RED
                    }

                    key(item.campsite.ID) {
                        val markerState = remember(position) { MarkerState(position = position) }

                        Marker(
                            state = markerState,
                            title = item.campsite.name.ifBlank { "Unnamed campsite" },
                            snippet = "%.1f km away".format(item.distanceKm),
                            icon = BitmapDescriptorFactory.defaultMarker(pinColor),
                            onClick = {
                                selected = item
                                false   // false = also show the little name bubble above the pin
                            }
                        )
                    }
                }
            }

            // Card at the bottom for the campsite whose pin was tapped
            selected?.let { item ->
                val distanceText = "%.1f km away".format(item.distanceKm)
                val priceText = "$" + "%.2f".format(item.campsite.price) + " / night"

                Card(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(12.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = item.campsite.name.ifBlank { "Unnamed campsite" },
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "$distanceText  •  $priceText",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = { onCampsiteClick(item.campsite) }
                        ) {
                            Text("View details")
                        }
                    }
                }
            }
        }
    }
}

/**
 * Checks if the app is allowed to read the phone's location (precise or approximate).
 */
private fun checkLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_COARSE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    return fine || coarse
}

/**
 * Asks the phone where it is. Gives back null if the location could not be found.
 */
@SuppressLint("MissingPermission")   // Only called after the permission was granted
private fun getCurrentLocation(
    context: Context,
    onResult: (LatLng?) -> Unit
) {
    val locationClient = LocationServices.getFusedLocationProviderClient(context)

    locationClient.getCurrentLocation(
        Priority.PRIORITY_BALANCED_POWER_ACCURACY,
        CancellationTokenSource().token
    )
        .addOnSuccessListener { location ->
            if (location == null) {
                onResult(null)
            } else {
                onResult(LatLng(location.latitude, location.longitude))
            }
        }
        .addOnFailureListener {
            onResult(null)
        }
}

/**
 * The box around the search circle, so the camera can zoom to fit all of it.
 */
private fun circleBounds(
    center: LatLng,
    radiusKm: Double
): LatLngBounds {
    // 1 degree of latitude is about 111 km
    val latChange = radiusKm / 111.0
    // Degrees of longitude get smaller the further you are from the equator
    val lngChange = radiusKm / (111.0 * cos(Math.toRadians(center.latitude)))

    return LatLngBounds(
        LatLng(center.latitude - latChange, center.longitude - lngChange),
        LatLng(center.latitude + latChange, center.longitude + lngChange)
    )
}