package com.example.magpie_pinecone.frontend.adminScreens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil3.compose.AsyncImage
import com.example.magpie_pinecone.R
import com.example.magpie_pinecone.backend.UserClasses.User
import com.example.magpie_pinecone.backend.adminClasses.AdminImageItem
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.DeclineRed
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

/*
 * ImageBrowseScreen.kt contains the admin screen for browsing and deleting uploaded images.
 *
 * Composable Functions:
 * ImageBrowseScreen displays all uploaded campsite and profile images with delete buttons.
 * AdminImageBrowseCard displays a single uploaded image card with its source label and delete button.
 * ImageBrowseScreenPreview displays a preview of ImageBrowseScreen for reference.
 */

/*
The following function was modified by Antigravity, with prompt:
    "Refactor ImageBrowseScreen to go through AdminHandler's browseImages() and removeImage() functions."
 */

/**
 * Lets the admin browse every uploaded campsite and profile image and delete any of them.
 *
 * @param onBack Returns to the admin dashboard.
 * @param images All uploaded campsite and profile images to display.
 * @param onDeleteImage Called when the admin deletes an image.
 */
@Composable
fun ImageBrowseScreen(
    onBack: () -> Unit,
    images: List<AdminImageItem>,
    onDeleteImage: (AdminImageItem) -> Unit = {}
) {
    // The image waiting for the admin to confirm (null = no dialog showing)
    var imageToDelete by remember { mutableStateOf<AdminImageItem?>(null) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(16.dp)
    ) {
        PineconeTopBar(
            title = "Browse Images",
            onBack = onBack
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (images.isEmpty()) {
            Text(
                text = "No uploaded images found.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    items = images,
                    key = { it.key }
                ) { item ->
                    AdminImageBrowseCard(
                        image = item.image,
                        onDelete = { imageToDelete = item },   // Ask first (US 03.03.01)
                        height = 200.dp,
                        label = item.label,
                        sourceType = item.sourceType
                    )
                }
            }
        }
    }

    // Ask the admin to confirm before deleting an image
    imageToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { imageToDelete = null },
            title = { Text("Delete image?") },
            text = {
                Text("This ${item.sourceType.lowercase()} of \"${item.label}\" will be deleted. This cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        imageToDelete = null
                        onDeleteImage(item)
                    }
                ) {
                    Text(text = "Delete", color = DeclineRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { imageToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}


/*
The following code was generated with Antigravity, with prompt:
    "Generate a helper image card to hold the campsite and profile images. Make sure to include
    an onDelete function, a height, label, and sourceType, matching the interface.
 */

/**
 * Displays one uploaded image card with a delete button and optional source label.
 *
 * @param image The image to display.
 * @param onDelete Called when the admin presses the delete button.
 * @param height Height of the image preview area.
 * @param label Optional campsite or user name associated with the image.
 * @param sourceType Optional label indicating whether this is a campsite or profile image.
 */
@Composable
fun AdminImageBrowseCard(
    image: ImageData,
    onDelete: () -> Unit,
    height: Dp = 200.dp,
    label: String? = null,
    sourceType: String? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outlineVariant),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height)
                    .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            ) {
                AsyncImage(
                    model = image.localUri ?: image.url,
                    contentDescription = label?.let { "${sourceType ?: "Uploaded"} image for $it" } ?: "Image card",
                    placeholder = painterResource(android.R.drawable.ic_menu_gallery),
                    error = painterResource(android.R.drawable.ic_menu_report_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                FilledIconButton(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    onClick = onDelete,
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        contentColor = DeclineRed
                    )
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.baseline_delete_outline_24),
                        contentDescription = "Delete image"
                    )
                }
            }

            if (!label.isNullOrBlank() || !sourceType.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (!label.isNullOrBlank()) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (!sourceType.isNullOrBlank()) {
                        Text(
                            text = sourceType,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

/*
The following code was generated with Antigravity, with prompt:
    "Generate a preview function for the ImageBrowseScreen"
 */

@Composable
@Preview(showBackground = true)
fun ImageBrowseScreenPreview() {
    val context = LocalContext.current
    val packageName = context.packageName
    MagpiepineconeTheme {
        ImageBrowseScreen(
            onBack = {},
            images = listOf(
                AdminImageItem.CampsiteImage(
                    campsite = Campsite(
                        ID = "site1",
                        name = "Pine Ridge Campground"
                    ),
                    index = 0,
                    image = ImageData(
                        url = null,
                        aspectRatio = 16f / 9f,
                        localUri = "android.resource://$packageName/${R.drawable.placeholdercampsiteimage}".toUri()
                    )
                ),
                AdminImageItem.ProfileImageItem(
                    user = User(
                        id = "user1",
                        name = "Baby Gronk"
                    ),
                    index = 0,
                    image = ImageData(
                        url = null,
                        aspectRatio = 1f,
                        localUri = "android.resource://$packageName/${R.drawable.squareimageplaceholder}".toUri()
                    )
                )
            )
        )
    }
}