package com.nomi.app.core.firebase

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory

/**
 * Debug-build App Check provider. Must be called before any other Firebase API is used.
 *
 * The debug provider grants blanket App Check approval; the token it prints to logcat must be
 * registered in the Firebase console. The release variant of this file installs Play Integrity
 * instead — the debug provider is not linked into release builds at all.
 */
fun installAppCheck() {
    Firebase.appCheck.installAppCheckProviderFactory(DebugAppCheckProviderFactory.getInstance())
}
