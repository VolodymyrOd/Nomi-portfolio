package com.nomi.app.media

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max

// Cap the longest side; keeps OCR fast and memory bounded without hurting recognition.
private const val MAX_IMAGE_DIMENSION = 2560

/**
 * Decodes the image, applies its EXIF rotation, and caps its size so downstream
 * consumers (preview, OCR) always receive an upright, reasonably sized JPEG.
 * OCR quality collapses on sideways text, so the rotation step is essential.
 */
private fun normalizeImage(bytes: ByteArray): ByteArray {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return bytes

    val rotationDegrees = ExifInterface(ByteArrayInputStream(bytes)).rotationDegrees
    val longestSide = max(bounds.outWidth, bounds.outHeight)
    if (rotationDegrees == 0 && longestSide <= MAX_IMAGE_DIMENSION) return bytes

    var sampleSize = 1
    while (longestSide / (sampleSize * 2) >= MAX_IMAGE_DIMENSION) {
        sampleSize *= 2
    }
    val options = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options) ?: return bytes

    val scale = MAX_IMAGE_DIMENSION.toFloat() / max(decoded.width, decoded.height)
    val matrix = Matrix().apply {
        if (scale < 1f) postScale(scale, scale)
        if (rotationDegrees != 0) postRotate(rotationDegrees.toFloat())
    }
    val upright = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)

    val output = ByteArrayOutputStream()
    upright.compress(Bitmap.CompressFormat.JPEG, 95, output)
    return output.toByteArray()
}

@Composable
actual fun rememberGalleryPickerLauncher(onImagePicked: (ByteArray) -> Unit): PhotoLauncher {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                onImagePicked(normalizeImage(input.readBytes()))
            }
        }
    }
    return PhotoLauncher {
        launcher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
}

@Composable
actual fun rememberCameraCaptureLauncher(onImagePicked: (ByteArray) -> Unit): PhotoLauncher {
    val context = LocalContext.current
    var pendingPhotoUri by remember { mutableStateOf<Uri?>(null) }

    // TakePicture (unlike TakePicturePreview) stores the full-resolution photo,
    // which OCR needs to resolve small text.
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = pendingPhotoUri
        if (success && uri != null) {
            context.contentResolver.openInputStream(uri)?.use { input ->
                onImagePicked(normalizeImage(input.readBytes()))
            }
        }
    }

    fun launchCamera() {
        val uri = createCaptureUri(context)
        pendingPhotoUri = uri
        cameraLauncher.launch(uri)
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) launchCamera()
    }

    return PhotoLauncher {
        val hasPermission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            launchCamera()
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
}

private fun createCaptureUri(context: Context): Uri {
    val captureDir = File(context.cacheDir, "camera").apply { mkdirs() }
    val file = File.createTempFile("capture_", ".jpg", captureDir)
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}
