package com.nomi.app.core.common

import android.util.Log

actual object KmpLogger {
    actual fun d(tag: String, message: String) {
        Log.d(tag, message)
    }
}
