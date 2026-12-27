package com.nomi.app.core.designsystem.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.nomi.app.core.model.AppTheme

/**
 * Wraps preview content in the app theme on the app background, so a `@Preview` shows a
 * screen or component the way it is drawn on a device. Every preview comes as a light/dark
 * pair built on this.
 */
@Composable
fun NomiPreview(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    NomiTheme(theme = if (darkTheme) AppTheme.Dark else AppTheme.Light) {
        Box(modifier = Modifier.background(MaterialTheme.colorScheme.background)) {
            content()
        }
    }
}
