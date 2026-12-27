package com.nomi.app.core.auth

/**
 * Platform-agnostic view of the signed-in Firebase user.
 *
 * [providerId] is the Firebase provider id of the linked credential ("google.com",
 * "password", …), or null for anonymous sessions.
 *
 * [photoUrl] is the profile picture URL from the linked provider (e.g. the Google account
 * avatar), or null when the provider supplies none.
 */
data class AuthUser(
    val uid: String,
    val email: String? = null,
    val displayName: String? = null,
    val isAnonymous: Boolean = false,
    val providerId: String? = null,
    val photoUrl: String? = null
)
