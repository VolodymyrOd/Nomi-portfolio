package com.nomi.app.core.domain.repository

import com.nomi.app.core.model.AppLanguage
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.Interest
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.model.LearningMode
import kotlinx.coroutines.flow.StateFlow

/** Typed access to the learner's preferences. */
interface SettingsRepository {
    /** Reactive so the whole UI can follow theme changes. */
    val theme: StateFlow<AppTheme>

    fun setTheme(theme: AppTheme)

    /** Reactive for the same reason as [theme]: switching it re-translates the whole UI. */
    val appLanguage: StateFlow<AppLanguage>

    fun setAppLanguage(language: AppLanguage)

    var onboardingCompleted: Boolean

    var learningLanguage: Language

    var nativeLanguage: Language

    var level: LanguageLevel

    var dailyTarget: Int

    /** Topics picked during onboarding, used to theme future AI-generated decks. */
    var interests: Set<Interest>

    /** Master switch for all study reminders; OFF means nothing is ever scheduled. */
    var remindersEnabled: Boolean

    /** ON = fixed reminder schedule (10:00 silent, 19:00 & 21:00 with sound); OFF = single reminder at [reminderTimeMinutes]. */
    var autoRemindersEnabled: Boolean

    /** Custom reminder time as minutes of day; used only when [autoRemindersEnabled] is off. */
    var reminderTimeMinutes: Int

    /** Whether the one-shot notification permission prompt on Home has already been shown. */
    var notificationPromptShown: Boolean

    /** Unused streak freezes banked by the learner; see the streak-freeze policy. */
    var streakFreezesAvailable: Int

    /** Days already covered by a consumed freeze, as comma-joined epoch-day numbers. */
    var streakFrozenEpochDays: Set<Long>

    /** Streak length at which a freeze was last earned, so a crossing pays out once. */
    var streakFreezeLastEarned: Int

    /** Study high points reached so far — a daily goal met or a session finished. */
    var reviewSuccessCount: Int

    /** In-app review sheets opened over the app's lifetime; capped by the review-prompt policy. */
    var reviewAskCount: Int

    /** Epoch day of the last review request, or the policy's never-asked sentinel. */
    var reviewLastAskedEpochDay: Long

    /** How much work learning a word takes: cards both ways (Simple) or plus typing (Hard). */
    var learningMode: LearningMode

    /**
     * Returns every account-scoped preference to its default when the account is deleted, so the
     * next learner on this device starts from a genuine fresh-install state - including
     * [onboardingCompleted]. Theme and app language survive.
     */
    fun resetForAccountDeletion()
}
