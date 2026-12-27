package com.nomi.app.core.firebase

import com.google.firebase.Firebase
import com.google.firebase.appcheck.appCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory

/**
 * Release-build App Check provider. Must be called before any other Firebase API is used.
 *
 * Play Integrity attests the app on real devices. The debug provider lives in the debug variant
 * of this file and is never linked into a release build.
 */
fun installAppCheck() {
    Firebase.appCheck.installAppCheckProviderFactory(PlayIntegrityAppCheckProviderFactory.getInstance())
}
