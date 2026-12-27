package com.nomi.app.media

import androidx.compose.runtime.Composable

/**
 * Handle returned by the picker/camera launchers; call [launch] to start the platform flow.
 */
fun interface PhotoLauncher {
    fun launch()
}

/**
 * Launches the platform's photo gallery/library picker.
 * [onImagePicked] is invoked on the main thread with the selected image's encoded bytes.
 */
@Composable
expect fun rememberGalleryPickerLauncher(onImagePicked: (ByteArray) -> Unit): PhotoLauncher

/**
 * Launches the platform's camera to capture a photo.
 * [onImagePicked] is invoked on the main thread with the captured image's encoded bytes.
 */
@Composable
expect fun rememberCameraCaptureLauncher(onImagePicked: (ByteArray) -> Unit): PhotoLauncher
