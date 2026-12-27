package com.nomi.app.core.auth

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DemoAuthProviderTest {
    private val provider = DemoAuthProvider()

    @Test
    fun theAppOpensWithALocalGuest() {
        assertEquals(true, provider.getCurrentUser()?.isAnonymous)
        assertFalse(provider.isAppleSignInAvailable())
    }

    @Test
    fun emailUpgradesTheGuestInPlaceAndIsReported() = runTest {
        val seen = mutableListOf<AuthUser?>()
        provider.addAuthStateListener { seen += it }
        val guest = provider.getCurrentUser()

        val user = provider.linkWithEmailSuspend("learner@example.com", "anything")

        assertEquals(guest?.uid, user.uid)
        assertFalse(user.isAnonymous)
        assertEquals("password", user.providerId)
        assertEquals(listOf(guest, user), seen)
    }

    @Test
    fun googleSignInIsRefusedWithAReason() = runTest {
        val error = assertFailsWith<UnsupportedOperationException> { provider.signInWithGoogleSuspend() }

        assertTrue(error.message.orEmpty().contains("Google"))
        assertEquals(true, provider.getCurrentUser()?.isAnonymous)
    }

    @Test
    fun signingOutAndDeletingLeaveNoUser() = runTest {
        provider.signOut()
        assertNull(provider.getCurrentUser())

        provider.signInAnonymouslySuspend()
        provider.deleteAccountSuspend(password = null)
        assertNull(provider.getCurrentUser())
    }
}
