package com.example.magpie_pinecone.frontend.adminScreens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.magpie_pinecone.ui.theme.MagpiepineconeTheme
import com.example.magpie_pinecone.ui.theme.PineconePurple

/**
 * Purple banner shown at the top while an admin is acting as an entrant or owner,
 * so they always know which mode they're in and can get back to the admin dashboard.
 *
 * @param text What the admin is viewing as, e.g. "Viewing as Entrant".
 * @param onBackToAdmin Returns to the admin dashboard.
 */
@Composable
fun AdminViewBanner(
    text: String,
    onBackToAdmin: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(PineconePurple)
            .statusBarsPadding()   // Keeps the banner below the phone's clock and battery icons
            .padding(
                start = 16.dp,
                end = 4.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Outlined.AdminPanelSettings,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))

        // weight(1f) pushes the button to the right
        Text(
            text = text,
            color = Color.White,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f)
        )

        TextButton(onClick = onBackToAdmin) {
            Text(
                text = "Back to admin",
                color = Color.White
            )
        }
    }
}

@Preview
@Composable
fun AdminViewBannerPreview() {
    MagpiepineconeTheme {
        AdminViewBanner(
            text = "Viewing as Entrant",
            onBackToAdmin = { }
        )
    }
}