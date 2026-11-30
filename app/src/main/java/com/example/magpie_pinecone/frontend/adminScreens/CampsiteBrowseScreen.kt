package com.example.magpie_pinecone.frontend.adminScreens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.components.StarRating
import com.example.magpie_pinecone.ui.theme.DeclineRed

/*
 * CampsiteBrowseScreen.kt contains the admin screen for browsing and removing campsites.
 *
 * Composable Functions:
 * CampsiteBrowseScreen displays every campsite, and asks the admin to confirm before removing one.
 * CampsiteBrowseRow displays one campsite with its rating, a delete button and an arrow to open it.
 */

/**
 * Shows the admin every campsite (US 03.04.01). Tapping one opens its details and reviews.
 * The admin is asked to confirm before a campsite is removed (US 03.01.01).
 *
 * @param campsites All campsites in the database.
 * @param onBack Returns to the admin dashboard.
 * @param onCampsiteClick Called with the campsite the admin tapped.
 * @param onDeleteCampsite Called after the admin confirms removing a campsite.
 */
@Composable
fun CampsiteBrowseScreen(
    campsites: List<Campsite>,
    onBack: () -> Unit,
    onCampsiteClick: (Campsite) -> Unit,
    onDeleteCampsite: (Campsite) -> Unit
) {
    // The campsite waiting for the admin to confirm (null = no dialog showing)
    var campsiteToDelete by remember { mutableStateOf<Campsite?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        PineconeTopBar(
            title = "Campsites",
            onBack = onBack
        )

        if (campsites.isEmpty()) {
            Text(
                text = "No campsites found.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn {
                items(campsites) { campsite ->
                    CampsiteBrowseRow(
                        campsite = campsite,
                        onClick = { onCampsiteClick(campsite) },
                        onDeleteCampsite = { campsiteToDelete = campsite }   // Ask first
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    // Ask the admin to confirm before removing a campsite
    campsiteToDelete?.let { campsite ->
        AlertDialog(
            onDismissRequest = { campsiteToDelete = null },
            title = { Text("Remove campsite?") },
            text = {
                Text(
                    "\"${campsite.name.ifBlank { "Unnamed campsite" }}\" will be taken out of every lottery " +
                            "and its active reservations will be cancelled. This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        campsiteToDelete = null
                        onDeleteCampsite(campsite)
                    }
                ) {
                    Text(text = "Remove", color = DeclineRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { campsiteToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * One campsite row: name and average rating, with a trash can to delete and a ">" arrow to open it.
 */
@Composable
private fun CampsiteBrowseRow(
    campsite: Campsite,
    onClick: () -> Unit,
    onDeleteCampsite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)   // Tapping anywhere on the row opens the campsite
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // weight(1f) pushes the buttons to the right
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = campsite.name.ifBlank { "Unnamed campsite" },
                style = MaterialTheme.typography.titleMedium
            )
            StarRating(
                rating = campsite.rating,
                ratingCount = campsite.ratingCount
            )
        }
        IconButton(
            onClick = onDeleteCampsite
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = "Remove campsite"
            )
        }
        IconButton(
            onClick = onClick
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open campsite"
            )
        }
    }
}