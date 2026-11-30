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
import com.example.magpie_pinecone.backend.UserClasses.AccountType
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.DeclineRed

/*
 * ProfileBrowseScreen.kt contains the admin screen for browsing and removing profiles.
 *
 * Composable Functions:
 * ProfileBrowseScreen displays every profile, shows a profile's details when tapped,
 * and asks the admin to confirm before removing one.
 * ProfileBrowseRow displays one profile's name, account type and email, with a delete button.
 */

/**
 * Shows the admin every profile (US 03.05.01). Tapping one shows its details.
 * The admin is asked to confirm before a profile is removed (US 03.02.01, US 03.07.01).
 * The admin's own profile has no delete button, so they can't remove themselves by mistake.
 *
 * @param profiles All profiles in the database.
 * @param onBack Returns to the admin dashboard.
 * @param onProfileDelete Called after the admin confirms removing a profile.
 * @param currentUserId The ID of the admin using the app.
 */
@Composable
fun ProfileBrowseScreen(
    profiles: List<User>,
    onBack: () -> Unit,
    onProfileDelete: (User) -> Unit,
    currentUserId: String = ""
) {
    // The profile whose details are open, and the one waiting to be confirmed (null = no dialog)
    var profileToView by remember { mutableStateOf<User?>(null) }
    var profileToDelete by remember { mutableStateOf<User?>(null) }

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
                        canDelete = profile.id != currentUserId,   // No delete button on your own profile
                        onClick = { profileToView = profile },
                        onProfileDelete = { profileToDelete = profile }   // Ask first
                    )
                    HorizontalDivider()
                }
            }
        }
    }

    // Show the profile's details, so the admin knows exactly who it is
    profileToView?.let { profile ->
        AlertDialog(
            onDismissRequest = { profileToView = null },
            title = { Text(profile.name.ifBlank { "Unnamed profile" }) },
            text = {
                Column {
                    Text("Account type: ${profile.accountType.name}")
                    Text("Email: ${profile.email.ifBlank { "Not given" }}")
                    Text("Phone: ${profile.phoneNumber.ifBlank { "Not given" }}")
                    Text("Profile picture: ${if (profile.imageData != null) "Yes" else "No"}")
                }
            },
            confirmButton = {
                TextButton(onClick = { profileToView = null }) {
                    Text("Close")
                }
            }
        )
    }

    // Ask the admin to confirm before removing a profile
    profileToDelete?.let { profile ->
        // Owners (and admins, who can act as owners) also lose their campsites and lotteries
        val ownerNote = if (profile.accountType != AccountType.Entrant) {
            " Their campsites and lotteries will be removed too."
        } else {
            ""
        }

        AlertDialog(
            onDismissRequest = { profileToDelete = null },
            title = { Text("Remove profile?") },
            text = {
                Text(
                    "${profile.name.ifBlank { "This user" }} (${profile.accountType.name}) will be removed, " +
                            "taken off every waitlist, and their active reservations cancelled.$ownerNote " +
                            "This cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        profileToDelete = null
                        onProfileDelete(profile)
                    }
                ) {
                    Text(text = "Remove", color = DeclineRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { profileToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * One profile row: name, then account type and email, with a delete button on the right.
 */
@Composable
private fun ProfileBrowseRow(
    profile: User,
    canDelete: Boolean,
    onClick: () -> Unit,
    onProfileDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)   // Tapping the row shows the details
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // weight(1f) pushes the delete button to the right
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = profile.name.ifBlank { "Unnamed profile" },
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "${profile.accountType.name} · ${profile.email.ifBlank { "No email" }}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (canDelete) {
            IconButton(
                onClick = onProfileDelete
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Remove profile"
                )
            }
        }
    }
}