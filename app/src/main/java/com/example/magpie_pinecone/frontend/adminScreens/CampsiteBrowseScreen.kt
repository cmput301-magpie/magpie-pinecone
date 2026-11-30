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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.components.StarRating

/**
 * Shows the admin every campsite. Tapping one opens its reviews.
 *
 * @param campsites All campsites in the database.
 * @param onBack Returns to the admin dashboard.
 * @param onCampsiteClick Called with the campsite the admin tapped.
 * @param onDeleteCampsite Deletes campsite the admin selected.
 */
@Composable
fun CampsiteBrowseScreen(
    campsites: List<Campsite>,
    onBack: () -> Unit,
    onCampsiteClick: (Campsite) -> Unit,
    onDeleteCampsite: (Campsite) -> Unit
) {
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
                        onDeleteCampsite = {
                            onDeleteCampsite(campsite)
                        }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * One campsite row: name and average rating, with a ">" arrow on the right and trash can to delete.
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
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // weight(1f) pushes the arrow to the right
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
                contentDescription = null
            )
        }
        IconButton(
            onClick = onClick
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null
            )
        }
    }
}