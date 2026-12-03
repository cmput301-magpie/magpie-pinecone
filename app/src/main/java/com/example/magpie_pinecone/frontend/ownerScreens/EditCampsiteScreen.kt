package com.example.magpie_pinecone.frontend.ownerScreens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData
import com.example.magpie_pinecone.backend.sharedDataClasses.ImageViewModel
import com.example.magpie_pinecone.ui.components.ImageCarousel
import com.example.magpie_pinecone.ui.components.PillButton
import com.example.magpie_pinecone.ui.components.PineconeTextField
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import com.example.magpie_pinecone.ui.theme.PineconePurple
import com.example.magpie_pinecone.ui.components.LocationPickerMap
import com.google.firebase.firestore.GeoPoint

/*
 * EditCampsiteScreen.kt contains all relevant functions for displaying the screen to register/edit a campsite.
 *
 * Composable Functions:
 * EditCampsiteScreen displays the screen to register/edit a campsite, with fields for each required detail.
 * LocationPickerMap (in MapComponents.kt) lets the owner tap the map to pin the campsite's location.
 * ShowEditCampsiteScreenPreview displays a preview of EditCampsiteScreen for reference.
 */

/**
 * Displays the screen where an owner registers a new campsite or edits an existing one.
 *
 * The fields start with the campsite's current values. Pressing the button
 * at the bottom copies the typed values into the campsite and submits it.
 *
 * @param ownerId ID of the owner the campsite belongs to.
 * @param isEdit True when editing an existing campsite, false when registering a new one.
 * @param campsite The campsite being registered or edited.
 * @param onBack Returns to the previous screen.
 * @param onSubmit Called with the filled-in campsite when the owner submits.
 * @param imageViewModel Holds the campsite's images (a parameter so tests can replace it).
 */

@Composable
fun EditCampsiteScreen(
    ownerId: String,
    isEdit: Boolean,
    campsite: Campsite,
    onBack: () -> Unit,
    onSubmit: (Campsite) -> Unit,
    imageViewModel: ImageViewModel = viewModel()  // This is in parameters so it can be modified easily in tests
) {

    LaunchedEffect(campsite) {
        imageViewModel.setImages(campsite.images)
    }

    var name by remember { mutableStateOf(campsite.name) }
    var location by remember { mutableStateOf(campsite.location) }
    var price by remember { mutableStateOf(if (campsite.price == 0.0) "" else campsite.price.toString()) }
    var description by remember { mutableStateOf(campsite.description) }
    var maxOccupancy by remember { mutableStateOf(if (campsite.maxOccupancy == 0) "" else campsite.maxOccupancy.toString()) }
    var tags by remember { mutableStateOf(campsite.tags.joinToString(", ")) }
    var rules by remember { mutableStateOf(campsite.rulesAndPolicy) }   // Rules and cancellation policy
    val imageDataList by imageViewModel.images.collectAsStateWithLifecycle()
    var mapLocation by remember { mutableStateOf<GeoPoint?>(campsite.mapLocation) }   // Where the owner pinned the campsite

    // Check the required fields (US 02.01.01, US 02.01.02)
    val priceNumber = price.toDoubleOrNull()
    val occupancyNumber = maxOccupancy.toIntOrNull()
    val priceValid = priceNumber != null && priceNumber >= 0
    val occupancyValid = occupancyNumber != null && occupancyNumber >= 1

    // The button only turns on when every required field is filled in correctly
    val canSubmit = name.isNotBlank() && location.isNotBlank() && priceValid && occupancyValid

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(
                horizontal = 16.dp,
                vertical = 8.dp
            )
    ) {
        // Everything above the button scrolls, so all the fields fit
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PineconeTopBar(
                title = if (isEdit) "Edit Campsite" else "Register Campsite",
                onBack = onBack
            )

                ImageCarousel(
                    imageDataList,
                    onUpload = {
                        imageViewModel.addImagesAndUploadToDB(it)
                    },
                    onDelete = {
                        imageViewModel.deleteImageAndDeleteFromDB(it)
                    },
                    allowModifying = true
                )

            // Campsite details
            PineconeTextField(
                value = name,
                onValueChange = { name = it },
                label = "Name"
            )
            PineconeTextField(
                value = location,
                onValueChange = { location = it },
                label = "Location"
            )
            PineconeTextField(
                value = price,
                onValueChange = { price = it },
                label = "Price ($)",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal
                )
            )
            if (price.isNotBlank() && !priceValid) {
                FieldHint(text = "Enter a valid price")
            }
            PineconeTextField(
                value = description,
                onValueChange = { description = it },
                label = "Description",
                singleLine = false   // Descriptions can be a few lines long
            )
            PineconeTextField(
                value = maxOccupancy,
                onValueChange = { maxOccupancy = it },
                label = "Max Occupancy",
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number
                )

            )
            // Only complain once something has been typed
            if (maxOccupancy.isNotBlank() && !occupancyValid) {
                FieldHint(text = "Enter a whole number of at least 1")
            }
            PineconeTextField(
                value = tags,
                onValueChange = { tags = it },
                label = "Tags"
            )
            PineconeTextField(
                value = rules,
                onValueChange = { rules = it },
                label = "Rules & cancellation policy",
                singleLine = false   // Rules can be a few lines long
            )

            // Owner taps the map to pin where the campsite is (US 02.01.02)
            LocationPickerMap(
                pickedLocation = mapLocation,
                onLocationPicked = { mapLocation = it }
            )
        }

        // Tell the owner why the button is off
        if (!canSubmit) {
            Text(
                text = "Fill in the name, location, price and max occupancy to continue.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        // Submit button pinned at the bottom of the screen
        PillButton(
            text = if (isEdit) "Save Campsite" else "Register Campsite",
            onClick = {
                campsite.ownerId = ownerId
                campsite.name = name.trim()
                campsite.location = location.trim()
                campsite.price = price.toDoubleOrNull() ?: 0.0
                campsite.description = description
                campsite.maxOccupancy = maxOccupancy.toIntOrNull() ?: 0
                // Tags are typed as "River, Lake" and saved as a list
                campsite.tags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                // Entrants read these on the reserve screen before confirming (US 02.11.01)
                campsite.rulesAndPolicy = rules
                // Save the pin the owner dropped on the map (null if they never picked one)
                campsite.mapLocation = mapLocation

                campsite.images = imageDataList.toMutableList()

                onSubmit(campsite)
            },
            enabled = canSubmit,   // Off until every required field is filled in
            icon = Icons.Filled.Check,
            containerColor = PineconePurple,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .height(52.dp)
        )
    }
}
/**
 * Small red hint shown under a field that is not filled in correctly.
 *
 * @param text What the owner needs to fix.
 */
@Composable
private fun FieldHint(
    text: String
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(start = 16.dp)
    )
}
/**
 * Outlined box where the campsite's map location will go.
 *
 * Picking a map location needs a maps library, so this only marks
 * the spot for now, like the "Map Location" box in Figma.
 */
@Composable
private fun MapLocationPlaceholder() {
    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp),
        shape = RoundedCornerShape(8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Map,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "Map location",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    text = "Coming soon",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true
)
@Composable
fun ShowEditCampsiteScreenPreview() {
    MagpiepineconeTheme {
        EditCampsiteScreen(
            ownerId = "",
            isEdit = false,
            campsite = Campsite(),
            onBack = { },
            onSubmit = {}
        )
    }
}