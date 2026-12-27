package com.nomi.app.core.domain.gateway

/**
 * Erases everything a deleted account leaves on this device: decks, progress, settings,
 * scheduled reminders and the widget snapshot.
 *
 * Best-effort by contract: it is called only after the remote account is already gone, so it
 * never throws.
 */
fun interface AccountDataWiper {
    suspend fun wipe()
}
