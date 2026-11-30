package com.example.magpie_pinecone.frontend.adminScreens

import android.R.attr.onClick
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.components.StarRating

/**
 * Shows the admin every profile.
 *
 * @param profiles All profiles in the database.
 * @param onBack Returns to the admin dashboard.
 * @param onProfileDelete Deletes tapped on profile.
 */
@Composable
fun ProfileBrowseScreen(
    profiles: List<User>,
    onBack: () -> Unit,
    onProfileDelete: (User) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        PineconeTopBar(
            title = "Profiles",
            onBack = onBack
        )

        if (profiles.isEmpty()) {
            Text(
                text = "No profiles found.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn {
                items(profiles) { profile ->
                    ProfileBrowseRow(
                        profile = profile,
                        onProfileDelete = { onProfileDelete(profile) }
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

/**
 * One profile row: name with a ">" arrow on the right and delete button.
 */
@Composable
private fun ProfileBrowseRow(
    profile: User,
    onProfileDelete: () -> Unit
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
                text = profile.name.ifBlank { "Unnamed profile" },
                style = MaterialTheme.typography.titleMedium
            )
        }
        IconButton(
            onClick = onProfileDelete
        ) {
            Icon(
                imageVector = Icons.Filled.Delete,
                contentDescription = null
            )
        }
    }
}