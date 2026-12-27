package com.nomi.app.feature.profile.ui

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nomi.app.core.analytics.AnalyticsEvents
import com.nomi.app.core.analytics.AnalyticsService
import com.nomi.app.core.analytics.logEvent
import com.nomi.app.core.analytics.logSettingChanged
import com.nomi.app.core.appinfo.AppInfo
import com.nomi.app.core.appinfo.AppInfoProvider
import com.nomi.app.core.auth.AuthProvider
import com.nomi.app.core.auth.AuthState
import com.nomi.app.core.auth.AuthUser
import com.nomi.app.core.domain.repository.SettingsRepository
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@Immutable
data class ProfileUiState(
    /** The current session, anonymous ones included; null when there is none. */
    val user: AuthUser?,
    val nativeLanguage: Language,
    val learningLanguage: Language,
    val level: LanguageLevel,
    val appInfo: AppInfo
) {
    /** A real account, as opposed to the anonymous one "Skip" creates. */
    val signedInUser: AuthUser? get() = user?.takeUnless { it.isAnonymous }
}

sealed interface ProfileAction {
    data class NativeLanguageSelected(val language: Language) : ProfileAction
    data class LearningLanguageSelected(val language: Language) : ProfileAction
    data class LevelSelected(val level: LanguageLevel) : ProfileAction
    data object HelpRequested : ProfileAction
    data object AboutOpened : ProfileAction
    data object SignOutConfirmed : ProfileAction
}

sealed interface ProfileEffect {
    data object SignedOut : ProfileEffect
}

class ProfileViewModel(
    private val settings: SettingsRepository,
    authState: AuthState,
    private val authProvider: AuthProvider,
    appInfoProvider: AppInfoProvider,
    private val analytics: AnalyticsService
) : ViewModel() {

    private val profile = MutableStateFlow(
        ProfileUiState(
            user = authState.currentUser.value,
            nativeLanguage = settings.nativeLanguage,
            learningLanguage = settings.learningLanguage,
            level = settings.level,
            // Version and build number are fixed for the process.
            appInfo = appInfoProvider.appInfo()
        )
    )

    val uiState: StateFlow<ProfileUiState> = combine(profile, authState.currentUser) { profile, user ->
        profile.copy(user = user)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), profile.value)

    private val _effects = Channel<ProfileEffect>(Channel.BUFFERED)
    val effects: Flow<ProfileEffect> = _effects.receiveAsFlow()

    fun onAction(action: ProfileAction) {
        when (action) {
            is ProfileAction.NativeLanguageSelected -> {
                settings.nativeLanguage = action.language
                profile.update { it.copy(nativeLanguage = action.language) }
                analytics.logSettingChanged("native_language", action.language.code)
            }

            is ProfileAction.LearningLanguageSelected -> {
                settings.learningLanguage = action.language
                profile.update { it.copy(learningLanguage = action.language) }
                analytics.logSettingChanged("learning_language", action.language.code)
            }

            is ProfileAction.LevelSelected -> {
                settings.level = action.level
                profile.update { it.copy(level = action.level) }
                analytics.logSettingChanged("language_level", action.level.code)
            }

            ProfileAction.HelpRequested -> analytics.logEvent(AnalyticsEvents.HELP_EMAIL_OPENED)

            ProfileAction.AboutOpened -> analytics.logEvent(AnalyticsEvents.ABOUT_OPENED)

            ProfileAction.SignOutConfirmed -> {
                analytics.logEvent(AnalyticsEvents.SIGN_OUT)
                authProvider.signOut()
                _effects.trySend(ProfileEffect.SignedOut)
            }
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
    }
}
