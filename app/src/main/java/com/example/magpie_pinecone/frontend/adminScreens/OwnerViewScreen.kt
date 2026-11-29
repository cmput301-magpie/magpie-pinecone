package com.example.magpie_pinecone.frontend.adminScreens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.example.magpie_pinecone.OwnerApp

/**
 * Lets an admin use the app as a campsite owner with their own admin profile (US 03.11.01).
 * Shows the admin banner at the top and the normal owner app underneath, so the admin
 * can create and manage campsites without a separate account.
 *
 * @param androidId The admin's user ID, used as the owner's ID.
 * @param onBackToAdmin Returns to the admin dashboard.
 */
@Composable
fun OwnerViewScreen(
    androidId: String,
    onBackToAdmin: () -> Unit
) {
    // Phone back button on the owner home screen goes back to the admin dashboard.
    // On other owner screens, the owner app's own back handling runs first.
    BackHandler(onBack = onBackToAdmin)

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        AdminViewBanner(
            text = "Viewing as Owner",
            onBackToAdmin = onBackToAdmin
        )

        // The banner already sits under the status bar, so tell the
        // owner screens not to add that space again
        Box(
            modifier = Modifier
                .weight(1f)
                .consumeWindowInsets(WindowInsets.statusBars)
        ) {
            OwnerApp(androidId = androidId)
        }
    }
}