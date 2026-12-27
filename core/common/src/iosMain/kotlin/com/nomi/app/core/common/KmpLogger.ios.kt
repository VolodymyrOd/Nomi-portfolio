package com.nomi.app.core.common

import platform.Foundation.NSLog

actual object KmpLogger {
    actual fun d(tag: String, message: String) {
        NSLog("[$tag] %s", message)
    }
}
