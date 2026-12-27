package com.nomi.app.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.useContents
import kotlinx.cinterop.usePinned
import platform.CoreGraphics.CGRectMake
import platform.Foundation.NSData
import platform.Foundation.NSItemProviderReadingProtocol
import platform.PhotosUI.PHPickerConfiguration
import platform.PhotosUI.PHPickerFilter
import platform.PhotosUI.PHPickerResult
import platform.PhotosUI.PHPickerViewController
import platform.PhotosUI.PHPickerViewControllerDelegateProtocol
import platform.UIKit.UIApplication
import platform.UIKit.UIGraphicsBeginImageContextWithOptions
import platform.UIKit.UIGraphicsEndImageContext
import platform.UIKit.UIGraphicsGetImageFromCurrentImageContext
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation
import platform.UIKit.UIImageOrientation
import platform.UIKit.UIImagePickerController
import platform.UIKit.UIImagePickerControllerDelegateProtocol
import platform.UIKit.UIImagePickerControllerOriginalImage
import platform.UIKit.UIImagePickerControllerSourceType
import platform.UIKit.UINavigationControllerDelegateProtocol
import platform.UIKit.UIViewController
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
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

/**
 * Encodes the image as JPEG with its pixels physically upright. Camera photos store
 * rotated pixels plus an orientation flag; consumers that ignore the flag (OCR,
 * bitmap decoding) would otherwise see sideways text, which wrecks recognition.
 */
@OptIn(ExperimentalForeignApi::class)
private fun UIImage.toUprightJpegBytes(): ByteArray? {
    val upright = if (imageOrientation == UIImageOrientation.UIImageOrientationUp) {
        this
    } else {
        val (width, height) = size.useContents { width to height }
        UIGraphicsBeginImageContextWithOptions(size, false, scale)
        drawInRect(CGRectMake(0.0, 0.0, width, height))
        val redrawn = UIGraphicsGetImageFromCurrentImageContext()
        UIGraphicsEndImageContext()
        redrawn ?: this
    }
    return UIImageJPEGRepresentation(upright, 0.9)?.toByteArray()
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberGalleryPickerLauncher(onImagePicked: (ByteArray) -> Unit): PhotoLauncher {
    val delegate = remember {
        object : NSObject(), PHPickerViewControllerDelegateProtocol {
            override fun picker(picker: PHPickerViewController, didFinishPicking: List<*>) {
                picker.dismissViewControllerAnimated(true, completion = null)
                val itemProvider = (didFinishPicking.firstOrNull() as? PHPickerResult)?.itemProvider ?: return
                // UIImage's NSItemProviderReading conformance comes from a UIKit category that
                // cinterop doesn't track statically, so the class object needs a manual cast;
                // it works at runtime since the underlying Objective-C class does conform.
                @Suppress("CAST_NEVER_SUCCEEDS")
                val imageReadingClass = UIImage as NSItemProviderReadingProtocol
                if (!itemProvider.canLoadObjectOfClass(imageReadingClass)) return
                itemProvider.loadObjectOfClass(imageReadingClass) { image, _ ->
                    val bytes = (image as? UIImage)?.toUprightJpegBytes() ?: return@loadObjectOfClass
                    dispatch_async(dispatch_get_main_queue()) {
                        onImagePicked(bytes)
                    }
                }
            }
        }
    }

    return PhotoLauncher {
        val configuration = PHPickerConfiguration()
        configuration.filter = PHPickerFilter.imagesFilter()
        val controller = PHPickerViewController(configuration = configuration)
        controller.delegate = delegate
        topViewController()?.presentViewController(controller, animated = true, completion = null)
    }
}

@OptIn(ExperimentalForeignApi::class)
@Composable
actual fun rememberCameraCaptureLauncher(onImagePicked: (ByteArray) -> Unit): PhotoLauncher {
    val delegate = remember {
        object : NSObject(), UIImagePickerControllerDelegateProtocol, UINavigationControllerDelegateProtocol {
            override fun imagePickerController(
                picker: UIImagePickerController,
                didFinishPickingMediaWithInfo: Map<Any?, *>
            ) {
                picker.dismissViewControllerAnimated(true, completion = null)
                val image = didFinishPickingMediaWithInfo[UIImagePickerControllerOriginalImage] as? UIImage ?: return
                image.toUprightJpegBytes()?.let { onImagePicked(it) }
            }

            override fun imagePickerControllerDidCancel(picker: UIImagePickerController) {
                picker.dismissViewControllerAnimated(true, completion = null)
            }
        }
    }

    return PhotoLauncher {
        if (UIImagePickerController.isSourceTypeAvailable(UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera)) {
            val controller = UIImagePickerController()
            controller.sourceType = UIImagePickerControllerSourceType.UIImagePickerControllerSourceTypeCamera
            controller.delegate = delegate
            topViewController()?.presentViewController(controller, animated = true, completion = null)
        }
    }
}
