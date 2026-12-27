package com.nomi.app.core.common

/**
 * Minimal cross-platform logging facade backed by each platform's native logger.
 */
expect object KmpLogger {
    fun d(tag: String, message: String)
}
