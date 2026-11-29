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
import androidx.compose.runtime.remember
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
import com.example.magpie_pinecone.backend.campsiteClasses.Campsite
import com.example.magpie_pinecone.backend.sharedDataClasses.ImageData
import com.example.magpie_pinecone.ui.components.PineconeTopBar
import com.example.magpie_pinecone.ui.theme.DeclineRed
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme

/*
 * ImageBrowseScreen.kt contains the admin screen for browsing and deleting uploaded images.
 *
 * Composable Functions:
 * ImageBrowseScreen displays all uploaded campsite and profile images with delete buttons.
 * AdminImageBrowseCard displays a single uploaded image card with its source label and delete button.
 * ImageBrowseScreenPreview displays a preview of ImageBrowseScreen for reference.
 */

/*
Some of the following code is from Antigravity, with prompt:
    "Generate a helper interface to hold campsite and profile images,
    and make data classes that use that interface to hold images.
    Also make helper functions to update the images list of campsites and users.
 */


/**
 * Represents an uploaded image displayed on [ImageBrowseScreen], tagged with its source entity.
 */
internal sealed interface AdminImageItem {
    val key: String
    val image: ImageData
    val label: String
    val sourceType: String

    data class CampsiteImage(
        val campsite: Campsite,
        val index: Int,
        override val image: ImageData
    ) : AdminImageItem {
        override val key: String = "campsite_${campsite.ID}_${index}_${image.url ?: image.localUri}"
        override val label: String = campsite.name.ifBlank { "Unnamed campsite" }
        override val sourceType: String = "Campsite Image"
    }

    data class ProfileImageItem(
        val user: User,
        val index: Int,
        override val image: ImageData
    ) : AdminImageItem {
        override val key: String = "profile_${user.id}_${index}_${image.url ?: image.localUri}"
        override val label: String = user.name.ifBlank { "Unnamed user" }
        override val sourceType: String = "Profile Image"
    }
}

private fun ImageData.hasDisplayableSource(): Boolean =
    localUri != null || !url.isNullOrBlank()

/**
 * Collects all uploaded campsite and profile images into a unified list for display.
 */
internal fun collectAdminImages(
    campsites: List<Campsite>,
    profiles: List<User>
): List<AdminImageItem> {
    val campsiteItems = campsites.flatMap { campsite ->
        campsite.images.mapIndexedNotNull { index, image ->
            if (image.hasDisplayableSource()) {
                AdminImageItem.CampsiteImage(
                    campsite = campsite,
                    index = index,
                    image = image
                )
            } else {
                null
            }
        }
    }

    val profileItems = profiles.mapIndexedNotNull { index, user ->
        val image = user.imageData
        if (image != null && image.hasDisplayableSource()) {
            AdminImageItem.ProfileImageItem(
                user = user,
                index = index,
                image = image
            )
        } else {
            null
        }
    }

    return campsiteItems + profileItems
}

/**
 * Returns a copy of this [Campsite] with [image] removed from its image list.
 */
internal fun Campsite.withoutImage(image: ImageData): Campsite {
    val updatedImages = images.toMutableList().apply { remove(image) }
    return Campsite(
        ID = ID,
        name = name,
        location = location,
        maxOccupancy = maxOccupancy,
        price = price,
        rating = rating,
        images = updatedImages,
        rulesAndPolicy = rulesAndPolicy,
        availableDates = availableDates.toMutableList(),
        bookedDates = bookedDates.toMutableList(),
        ownerId = ownerId,
        description = description,
        mapLocation = mapLocation,
        tags = tags,
        ratingTotal = ratingTotal,
        ratingCount = ratingCount
    )
}

/**
 * Returns a copy of this [User] with [User.imageData] cleared to null.
 */
internal fun User.withoutImage(): User = User(
    id = id,
    name = name,
    email = email,
    phoneNumber = phoneNumber,
    accountType = accountType,
    rulesAccepted = rulesAccepted,
    imageData = null
)

/**
 * Lets the admin browse every uploaded campsite and profile image and delete any of them.
 *
 * @param onBack Returns to the admin dashboard.
 * @param campsites All campsites in the database.
 * @param profiles All user profiles in the database.
 * @param onDeleteCampsiteImage Called when the admin deletes a campsite image.
 * @param onDeleteProfileImage Called when the admin deletes a user's profile image.
 */
@Composable
fun ImageBrowseScreen(
    onBack: () -> Unit,
    campsites: List<Campsite>,
    profiles: List<User>,
    onDeleteCampsiteImage: (Campsite, ImageData) -> Unit = { _, _ -> },
    onDeleteProfileImage: (User) -> Unit = {}
) {
    val imageItems = remember(campsites, profiles) {
        collectAdminImages(campsites, profiles)
    }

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

        if (imageItems.isEmpty()) {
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
                    items = imageItems,
                    key = { it.key }
                ) { item ->
                    AdminImageBrowseCard(
                        image = item.image,
                        onDelete = {
                            when (item) {
                                is AdminImageItem.CampsiteImage ->
                                    onDeleteCampsiteImage(item.campsite, item.image)
                                is AdminImageItem.ProfileImageItem ->
                                    onDeleteProfileImage(item.user)
                            }
                        },
                        height = 200.dp,
                        label = item.label,
                        sourceType = item.sourceType
                    )
                }
            }
        }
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
            campsites = listOf(
                Campsite(
                    ID = "site1",
                    name = "Pine Ridge Campground",
                    images = mutableListOf(
                        ImageData(
                            url = null,
                            aspectRatio = 16f / 9f,
                            localUri = "android.resource://$packageName/${R.drawable.placeholdercampsiteimage}".toUri()
                        )
                    )
                )
            ),
            profiles = listOf(
                User(
                    id = "user1",
                    name = "Baby Gronk",
                    imageData = ImageData(
                        url = null,
                        aspectRatio = 1f,
                        localUri = "android.resource://$packageName/${R.drawable.squareimageplaceholder}".toUri()
                    )
                )
            )
        )
    }
}