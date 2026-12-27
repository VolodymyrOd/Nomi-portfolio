package com.nomi.app.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.UIKit.UIApplication
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypePDF
import platform.darwin.NSObject
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val length = this.length.toInt()
    val bytes = ByteArray(length)
    if (length > 0) {
        bytes.usePinned { pinned ->
            memcpy(pinned.addressOf(0), this.bytes, length.toULong())
        }
    }
    return bytes
}

private fun topViewController(
    base: UIViewController? = UIApplication.sharedApplication.keyWindow?.rootViewController
): UIViewController? {
    val presented = base?.presentedViewController
    return if (presented != null) topViewController(presented) else base
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberPdfPickerLauncher(onDocumentPicked: (PickedDocument) -> Unit): DocumentLauncher {
    // The delegate is created once and outlives recompositions, so it reads the callback
    // through a state holder rather than capturing the first one it was given.
    val currentCallback = rememberUpdatedState(onDocumentPicked)

    val delegate = remember {
        object : NSObject(), UIDocumentPickerDelegateProtocol {
            override fun documentPicker(
                controller: UIDocumentPickerViewController,
                didPickDocumentAtURL: NSURL
            ) {
                readDocument(didPickDocumentAtURL)?.let { currentCallback.value(it) }
            }
        }
    }

    return DocumentLauncher {
        val controller = UIDocumentPickerViewController(forOpeningContentTypes = listOf(UTTypePDF))
        controller.delegate = delegate
        controller.allowsMultipleSelection = false
        topViewController()?.presentViewController(controller, animated = true, completion = null)
    }
}

/**
 * Files chosen from the Files app live outside the sandbox, so reading them requires taking
 * security-scoped access for the duration of the read.
 */
@OptIn(ExperimentalForeignApi::class)
private fun readDocument(url: NSURL): PickedDocument? {
    val accessGranted = url.startAccessingSecurityScopedResource()
    try {
        val data = NSData.dataWithContentsOfURL(url) ?: return null
        if (data.length.toLong() > MAX_DOCUMENT_SIZE_BYTES) return null
        return PickedDocument(
            name = url.lastPathComponent ?: DEFAULT_DOCUMENT_NAME,
            bytes = data.toByteArray()
        )
    } finally {
        if (accessGranted) url.stopAccessingSecurityScopedResource()
    }
}

private const val DEFAULT_DOCUMENT_NAME = "document.pdf"
