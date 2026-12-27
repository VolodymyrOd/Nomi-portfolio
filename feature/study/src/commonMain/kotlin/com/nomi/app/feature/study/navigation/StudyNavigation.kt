package com.nomi.app.feature.study.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.nomi.app.core.analytics.AnalyticsParams
import com.nomi.app.core.analytics.analyticsValue
import com.nomi.app.core.model.PracticeMode
import com.nomi.app.core.ui.navigation.AppNavKey
import com.nomi.app.feature.study.ui.StudyRoute
import com.nomi.app.feature.study.ui.StudyViewModel
import com.nomi.app.feature.study.ui.practice.PracticeRoute
import com.nomi.app.feature.study.ui.practice.PracticeViewModel
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.subclass
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

/** A null [deckId] studies all unlearned cards across every deck. */
@Serializable
data class StudyNavKey(val deckId: String? = null) : AppNavKey {
    override val screenName: String get() = "study"
    override val analyticsParams: Map<String, Any>
        get() = mapOf(AnalyticsParams.DECK_SCOPE to deckScope(deckId))
}

/** Extra practice over the same words, in its own screen so it carries no deck progress. */
@Serializable
data class PracticeNavKey(val deckId: String? = null, val mode: PracticeMode) : AppNavKey {
    override val screenName: String get() = "practice"
    override val analyticsParams: Map<String, Any>
        get() = mapOf(
            AnalyticsParams.DECK_SCOPE to deckScope(deckId),
            AnalyticsParams.PRACTICE_MODE to mode.analyticsValue()
        )
}

private fun deckScope(deckId: String?): String =
    if (deckId == null) AnalyticsParams.SCOPE_ALL else AnalyticsParams.SCOPE_SINGLE

fun PolymorphicModuleBuilder<NavKey>.studyNavKeys() {
    subclass(StudyNavKey::class)
    subclass(PracticeNavKey::class)
}

fun EntryProviderScope<NavKey>.studyEntries(
    onNavigate: (AppNavKey) -> Unit,
    onBack: () -> Unit
) {
    entry<StudyNavKey> { key ->
        StudyRoute(
            viewModel = koinViewModel<StudyViewModel> { parametersOf(key.deckId) },
            onNavigateBack = onBack,
            onNavigateToPractice = { onNavigate(PracticeNavKey(key.deckId, it)) }
        )
    }

    entry<PracticeNavKey> { key ->
        PracticeRoute(
            viewModel = koinViewModel<PracticeViewModel>(
                // Keyed by format so switching drills gets its own queue rather than reusing
                // the previous one's ViewModel.
                key = "practice-${key.deckId}-${key.mode}"
            ) { parametersOf(key.deckId, key.mode) },
            onNavigateBack = onBack
        )
    }
}
