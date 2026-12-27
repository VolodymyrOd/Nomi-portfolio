package com.nomi.app.feature.onboarding.ui.signIn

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

class SignInViewModelTest {
    private val analytics = RecordingAnalyticsService()
    private val guest = AuthUser(uid = "guest", isAnonymous = true)

    private fun viewModel(auth: FakeAuthProvider): Pair<SignInViewModel, AuthState> {
        val authState = AuthState(auth)
        return SignInViewModel(auth, authState, analytics) to authState
    }

    @Test
    fun appleButtonFollowsThePlatform() {
        assertFalse(viewModel(FakeAuthProvider()).first.uiState.value.isAppleSignInAvailable)
        assertTrue(
            viewModel(FakeAuthProvider(appleSignInAvailable = true)).first.uiState.value.isAppleSignInAvailable
        )
    }

    @Test
    fun emailSignInLogsInAndFinishes() = runViewModelTest {
        val auth = FakeAuthProvider()
        val (viewModel, authState) = viewModel(auth)

        viewModel.effects.test {
            viewModel.onAction(SignInAction.EmailSubmitted("a@b.c", "secret", isSignUp = false))

            assertEquals(SignInEffect.SignedIn, awaitItem())
        }
        assertEquals(listOf("signInWithEmail"), auth.calls)
        assertEquals("a@b.c", authState.currentUser.value?.email)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.LOGIN).size)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun signUpCreatesANewAccount() = runViewModelTest {
        val auth = FakeAuthProvider()
        val (viewModel, _) = viewModel(auth)

        viewModel.onAction(SignInAction.EmailSubmitted("a@b.c", "secret", isSignUp = true))

        assertEquals(listOf("signUpWithEmail"), auth.calls)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.SIGN_UP).size)
    }

    @Test
    fun aGuestIsUpgradedInPlaceRatherThanReplaced() = runViewModelTest {
        val auth = FakeAuthProvider(user = guest)
        val (viewModel, authState) = viewModel(auth)

        viewModel.onAction(SignInAction.GoogleClicked)

        assertEquals(listOf("linkWithGoogle"), auth.calls)
        // Same uid, no longer anonymous - and the state flow sees it without a listener event.
        assertEquals("guest", authState.currentUser.value?.uid)
        assertEquals(false, authState.currentUser.value?.isAnonymous)
        assertEquals(1, analytics.eventsNamed(AnalyticsEvents.ANONYMOUS_UPGRADED).size)
        assertTrue(analytics.eventsNamed(AnalyticsEvents.LOGIN).isEmpty())
    }

    @Test
    fun skippingCreatesAGuestOnlyOnce() = runViewModelTest {
        val auth = FakeAuthProvider()
        val (viewModel, _) = viewModel(auth)

        viewModel.onAction(SignInAction.SkipClicked)
        viewModel.onAction(SignInAction.SkipClicked)

        assertEquals(listOf("signInAnonymously"), auth.calls)
    }

    @Test
    fun aFailureIsShownAndReportedWithoutItsMessage() = runViewModelTest {
        val auth = FakeAuthProvider().apply { failWith = IllegalStateException("a@b.c is already in use") }
        val (viewModel, _) = viewModel(auth)

        viewModel.effects.test {
            viewModel.onAction(SignInAction.EmailSubmitted("a@b.c", "secret", isSignUp = true))
            expectNoEvents()
        }

        assertEquals("a@b.c is already in use", viewModel.uiState.value.errorMessage)
        val failure = analytics.eventsNamed(AnalyticsEvents.SIGN_IN_FAILED).single()
        // Provider text can carry the address the learner typed, so it must not be reported.
        assertFalse(failure.params.values.any { "a@b.c" in it.toString() })
    }

    @Test
    fun dismissingTheProviderSheetIsNotAnError() = runViewModelTest {
        val auth = FakeAuthProvider().apply { failWith = IllegalStateException(NomiAuthErrors.CANCELLED) }
        val (viewModel, _) = viewModel(auth)

        viewModel.onAction(SignInAction.GoogleClicked)

        assertNull(viewModel.uiState.value.errorMessage)
        assertTrue(analytics.eventsNamed(AnalyticsEvents.SIGN_IN_FAILED).isEmpty())
        assertFalse(viewModel.uiState.value.isLoading)
    }
}
