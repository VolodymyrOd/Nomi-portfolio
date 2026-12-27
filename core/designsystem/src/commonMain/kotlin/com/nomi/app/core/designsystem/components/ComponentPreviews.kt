package com.nomi.app.core.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview

/** The design system's building blocks side by side, as a quick visual regression check. */
@Composable
private fun ComponentGallery() {
    Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        NomiTopBar(title = "Top bar", onBackClick = {})
        NomiCard {
            Text(
                text = "Card content",
                style = MaterialTheme.typography.titleSmall,
                color = NomiColors.TextPrimary
            )
        }
        NomiTextField(
            value = "itinerary",
            onValueChange = {},
            label = "Word",
            placeholder = "Enter a word"
        )
        NomiTextField(value = "", onValueChange = {}, label = "Translation", placeholder = "Enter a translation")
        NomiPrimaryButton(text = "Primary action", onClick = {})
        NomiPrimaryButton(text = "Disabled", onClick = {}, enabled = false)
        NomiSecondaryButton(text = "Secondary action", onClick = {})
    }
}

@Preview
@Composable
private fun ComponentGalleryLightPreview() {
    NomiPreview { ComponentGallery() }
}

@Preview
@Composable
private fun ComponentGalleryDarkPreview() {
    NomiPreview(darkTheme = true) { ComponentGallery() }
}
