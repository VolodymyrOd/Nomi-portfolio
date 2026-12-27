package com.nomi.app.core.analytics

import com.nomi.app.core.auth.AuthUser
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.CardSortOrder
import com.nomi.app.core.model.CardStatus
import com.nomi.app.core.model.ContentImportError
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.model.LearningMode
import com.nomi.app.core.model.PracticeMode
import com.nomi.app.core.model.ReminderMessageKind
import com.nomi.app.core.model.StudyStage

/**
 * Stable analytics spellings for the domain enums.
 *
 * These are written out by hand rather than derived from `name`, for two reasons: a mechanical
 * camel-to-snake conversion mangles the ones that matter (`InvalidYouTubeUrl` would become
 * `invalid_you_tube_url`), and a rename in the domain must not silently rename a dimension that
 * months of collected data are keyed on. Each `when` is exhaustive, so adding an enum entry stops
 * the build here until it is given a name.
 */

fun DeckCreationMethod.analyticsValue(): String = when (this) {
    DeckCreationMethod.Manual -> "manual"
    DeckCreationMethod.Photo -> "photo"
    DeckCreationMethod.Text -> "text"
    // Present in the enum but never offered by DeckCreationListScreen; seeing this value in
    // reports means a screen started exposing it, not that learners found a hidden feature.
    DeckCreationMethod.File -> "file"
    DeckCreationMethod.Url -> "url"
    DeckCreationMethod.YouTube -> "youtube"
    DeckCreationMethod.Pdf -> "pdf"
    DeckCreationMethod.AI -> "ai"
}

fun PracticeMode.analyticsValue(): String = when (this) {
    PracticeMode.Quiz -> "quiz"
    PracticeMode.Cards -> "cards"
    PracticeMode.Typing -> "typing"
}

fun LearningMode.analyticsValue(): String = when (this) {
    LearningMode.Simple -> "simple"
    LearningMode.Hard -> "hard"
}

fun StudyStage.analyticsValue(): String = when (this) {
    StudyStage.Cards -> "cards"
    StudyStage.Typing -> "typing"
}

fun CardSortOrder.analyticsValue(): String = when (this) {
    CardSortOrder.Default -> "default"
    CardSortOrder.Alphabetical -> "a_to_z"
    CardSortOrder.AlphabeticalDesc -> "z_to_a"
    CardSortOrder.Status -> "status"
}

fun CardStatus.analyticsValue(): String = when (this) {
    CardStatus.New -> "new"
    CardStatus.Learning -> "learning"
    CardStatus.Learned -> "learned"
}

fun ContentImportError.analyticsValue(): String = when (this) {
    ContentImportError.InvalidUrl -> "invalid_url"
    ContentImportError.InvalidYouTubeUrl -> "invalid_youtube_url"
    ContentImportError.NetworkFailure -> "network_failure"
    ContentImportError.BadResponse -> "bad_response"
    ContentImportError.NoText -> "no_text"
    ContentImportError.NoTranscript -> "no_transcript"
    ContentImportError.PdfUnreadable -> "pdf_unreadable"
}

fun ReminderMessageKind.analyticsValue(): String = when (this) {
    ReminderMessageKind.StreakAtRisk -> "streak_at_risk"
    ReminderMessageKind.DueCards -> "due_cards"
    ReminderMessageKind.Generic -> "generic"
}

fun AppTheme.analyticsValue(): String = when (this) {
    AppTheme.Light -> "light"
    AppTheme.Dark -> "dark"
    AppTheme.System -> "system"
}

/**
 * How the current session is authenticated. Derived from the Firebase provider id rather than
 * stored separately, so it stays correct after an anonymous account is upgraded in place.
 */
fun AuthUser?.authMethodValue(): String = when {
    this == null -> "signed_out"
    isAnonymous -> "anonymous"
    providerId == "google.com" -> "google"
    providerId == "apple.com" -> "apple"
    providerId == "password" -> "email"
    else -> "other"
}

/**
 * Failure label for exceptions that carry no domain error type. Kept coarse on purpose: the
 * exception's message is user data (it can contain URLs and file names) and must never be sent.
 */
fun Throwable.analyticsErrorType(): String =
    this::class.simpleName?.removeSuffix("Exception")?.lowercase()?.ifBlank { "unknown" } ?: "unknown"
