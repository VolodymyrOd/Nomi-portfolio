package com.nomi.app.core.auth

import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Suspend adapters over [AuthProvider]'s callback methods so ViewModels can use normal
 * `suspend`/`viewModelScope.launch` call style.
 */
suspend fun AuthProvider.signInWithEmailSuspend(email: String, password: String): AuthUser =
    suspendCancellableCoroutine { cont ->
        signInWithEmail(email, password, onResult = { cont.resume(it) }, onError = { cont.resumeWithException(it) })
    }

suspend fun AuthProvider.signUpWithEmailSuspend(email: String, password: String): AuthUser =
    suspendCancellableCoroutine { cont ->
        signUpWithEmail(email, password, onResult = { cont.resume(it) }, onError = { cont.resumeWithException(it) })
    }

suspend fun AuthProvider.signInWithGoogleSuspend(): AuthUser =
    suspendCancellableCoroutine { cont ->
        signInWithGoogle(onResult = { cont.resume(it) }, onError = { cont.resumeWithException(it) })
    }

suspend fun AuthProvider.signInAnonymouslySuspend(): AuthUser =
    suspendCancellableCoroutine { cont ->
        signInAnonymously(onResult = { cont.resume(it) }, onError = { cont.resumeWithException(it) })
    }

suspend fun AuthProvider.linkWithEmailSuspend(email: String, password: String): AuthUser =
    suspendCancellableCoroutine { cont ->
        linkWithEmail(email, password, onResult = { cont.resume(it) }, onError = { cont.resumeWithException(it) })
    }

suspend fun AuthProvider.linkWithGoogleSuspend(): AuthUser =
    suspendCancellableCoroutine { cont ->
        linkWithGoogle(onResult = { cont.resume(it) }, onError = { cont.resumeWithException(it) })
    }

suspend fun AuthProvider.signInWithAppleSuspend(): AuthUser =
    suspendCancellableCoroutine { cont ->
        signInWithApple(onResult = { cont.resume(it) }, onError = { cont.resumeWithException(it) })
    }

suspend fun AuthProvider.linkWithAppleSuspend(): AuthUser =
    suspendCancellableCoroutine { cont ->
        linkWithApple(onResult = { cont.resume(it) }, onError = { cont.resumeWithException(it) })
    }

suspend fun AuthProvider.deleteAccountSuspend(password: String? = null) {
    suspendCancellableCoroutine<Unit> { cont ->
        deleteAccount(password, onResult = { cont.resume(Unit) }, onError = { cont.resumeWithException(it) })
    }
}
