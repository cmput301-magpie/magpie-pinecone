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
import com.example.magpie_pinecone.EntrantApp

/**
 * Lets an admin use the app as an entrant with their own admin profile (US 03.11.01).
 * Shows the admin banner at the top and the normal entrant app underneath, so the admin
 * can join lotteries and make reservations without a separate account.
 *
 * @param androidId The admin's user ID, used as the entrant's ID.
 * @param onBackToAdmin Returns to the admin dashboard.
 * @param onProfileDeleted Called if the admin deletes their profile from the entrant settings.
 */
@Composable
fun EntrantViewScreen(
    androidId: String,
    onBackToAdmin: () -> Unit,
    onProfileDeleted: () -> Unit
) {
    // Phone back button on the entrant home screen goes back to the admin dashboard.
    // On other entrant screens, the entrant app's own back handling runs first,
    // because it is added after this one.
    BackHandler(onBack = onBackToAdmin)

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        AdminViewBanner(
            text = "Viewing as Entrant",
            onBackToAdmin = onBackToAdmin
        )

        // The banner already sits under the status bar, so tell the
        // entrant screens not to add that space again
        Box(
            modifier = Modifier
                .weight(1f)
                .consumeWindowInsets(WindowInsets.statusBars)
        ) {
            EntrantApp(
                androidId = androidId,
                onProfileDeleted = onProfileDeleted
            )
        }
    }
}