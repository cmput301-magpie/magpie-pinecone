package com.example.magpie_pinecone.frontend.entrantScreens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite

/*
 * CampsitePickerDialog.kt contains the dialog for choosing one campsite in a multiple-campsite lottery.
 *
 * Composable Functions:
 * CampsitePickerDialog lists the lottery's campsites so the entrant can pick one (US 01.04.02, US 02.04.02).
 */

/**
 * Lists every campsite in a lottery so the entrant can pick one.
 *
 * @param title Text at the top of the dialog.
 * @param campsites The campsites in the lottery.
 * @param onCampsitePicked Called with the campsite the entrant tapped.
 * @param onDismiss Closes the dialog without picking.
 */
@Composable
fun CampsitePickerDialog(
    title: String,
    campsites: List<Campsite>,
    onCampsitePicked: (Campsite) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            // Scrolls in case the lottery has many campsites
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                campsites.forEach { campsite ->
                    // Show the location too, so campsites with similar names can be told apart
                    val name = campsite.name.ifBlank { "Unnamed campsite" }
                    val label = if (campsite.location.isBlank()) name else "$name (${campsite.location})"

                    TextButton(
                        onClick = { onCampsitePicked(campsite) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label)
                    }
                }
            }
        },
        confirmButton = {},   // Tapping a campsite is the confirm action
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}