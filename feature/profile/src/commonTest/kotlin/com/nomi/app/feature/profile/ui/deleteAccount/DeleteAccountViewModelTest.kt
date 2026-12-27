package com.nomi.app.feature.profile.ui.deleteAccount

import app.cash.turbine.test
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.auth.AuthUser
import com.nomi.app.core.auth.NomiAuthErrors
import com.nomi.app.core.testing.FakeAuthProvider
import com.nomi.app.core.testing.RecordingAnalyticsService
import com.nomi.app.core.testing.runViewModelTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DeleteAccountViewModelTest {
    private val analytics = RecordingAnalyticsService()

    /** The auth calls already made when the local wipe ran; null while nothing was wiped. */
    private var authCallsBeforeWipe: List<String>? = null

    private fun viewModel(auth: FakeAuthProvider): DeleteAccountViewModel = DeleteAccountViewModel(
        authProvider = auth,
        authState = AuthState(auth),
        dataWiper = { authCallsBeforeWipe = auth.calls.toList() },
        analytics = analytics
    )

    @Test
    fun aPasswordAccountIsAskedForItsPassword() {
        val state = viewModel(FakeAuthProvider(AuthUser(uid = "u", providerId = "password"))).uiState.value

        assertTrue(state.requiresPassword)
        assertFalse(state.isGuest)
    }

    @Test
    fun aGuestHasNothingToProve() {
        val state = viewModel(FakeAuthProvider(AuthUser(uid = "g", isAnonymous = true))).uiState.value

        assertTrue(state.isGuest)
        assertFalse(state.requiresPassword)
    }

    @Test
    fun localDataIsWipedOnlyAfterTheAccountIsGone() = runViewModelTest {
        val auth = FakeAuthProvider(AuthUser(uid = "u", providerId = "google.com"))
        val viewModel = viewModel(auth)

        viewModel.effects.test {
            viewModel.onAction(DeleteAccountAction.DeleteConfirmed(password = ""))

            assertEquals(DeleteAccountEffect.Deleted, awaitItem())
        }
        assertEquals(listOf("deleteAccount"), authCallsBeforeWipe)
        assertEquals(listOf("deleteAccount", "signOut"), auth.calls)
        assertNull(auth.getCurrentUser())
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.ACCOUNT_DELETED).size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun aFailedDeletionLeavesEverythingOnTheDevice() = runViewModelTest {
        val auth = FakeAuthProvider(AuthUser(uid = "u", providerId = "google.com"))
            .apply { failWith = IllegalStateException("network down") }
        val viewModel = viewModel(auth)

        viewModel.effects.test {
            viewModel.onAction(DeleteAccountAction.DeleteConfirmed(password = ""))
            expectNoEvents()
        }

        assertNull(authCallsBeforeWipe)
        assertEquals("network down", viewModel.uiState.value.errorMessage)
        assertEquals("u", auth.getCurrentUser()?.uid)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.ACCOUNT_DELETE_FAILED).size)
    }

    @Test
    fun backingOutOfReauthenticationIsNotAnError() = runViewModelTest {
        val auth = FakeAuthProvider(AuthUser(uid = "u", providerId = "google.com"))
            .apply { failWith = IllegalStateException(NomiAuthErrors.CANCELLED) }
        val viewModel = viewModel(auth)

        viewModel.onAction(DeleteAccountAction.DeleteConfirmed(password = ""))

        assertNull(viewModel.uiState.value.errorMessage)
        assertNull(authCallsBeforeWipe)
        assertTrue(analytics.eventsNamed(AnalyticsEvents.ACCOUNT_DELETE_FAILED).isEmpty())
    }
}
