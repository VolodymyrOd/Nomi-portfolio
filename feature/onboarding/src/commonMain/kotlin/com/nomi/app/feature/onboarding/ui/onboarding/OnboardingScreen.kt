package com.nomi.app.feature.onboarding.ui.onboarding

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.components.NomiSearchField
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.model.AppTheme
import com.nomi.app.core.model.Interest
import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.ui.components.LanguagesComponent
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_continue
import com.nomi.app.resources.button_generating
import com.nomi.app.resources.nomi_logo
import com.nomi.app.resources.onboarding_interests_hint
import com.nomi.app.resources.onboarding_level_hint
import com.nomi.app.resources.onboarding_search_learning_placeholder
import com.nomi.app.resources.onboarding_search_native_placeholder
import com.nomi.app.resources.onboarding_select_languages_cta
import com.nomi.app.resources.onboarding_step_appearance
import com.nomi.app.resources.onboarding_step_interests
import com.nomi.app.resources.onboarding_step_learning
import com.nomi.app.resources.onboarding_step_level
import com.nomi.app.resources.onboarding_step_native
import com.nomi.app.resources.onboarding_subtitle
import com.nomi.app.resources.onboarding_theme_dark
import com.nomi.app.resources.onboarding_theme_light
import com.nomi.app.resources.onboarding_theme_system
import com.nomi.app.resources.onboarding_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Onboarding screen for language and theme setup
 */
@Composable
fun OnboardingRoute(
    viewModel: OnboardingViewModel,
    onNavigateToHome: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            OnboardingEffect.Completed -> onNavigateToHome()
        }
    }
    OnboardingScreen(state = state, onAction = viewModel::onAction, modifier = modifier)
}

@Composable
fun OnboardingScreen(
    state: OnboardingUiState,
    onAction: (OnboardingAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = state.theme
    val isLoading = state.isLoading
    val errorMessage = state.errorMessage

    var learningLanguage by remember { mutableStateOf<Language?>(null) }
    var nativeLanguage by remember { mutableStateOf<Language?>(null) }
    var selectedLevel by remember { mutableStateOf<LanguageLevel?>(null) }
    var selectedInterests by remember { mutableStateOf(emptySet<Interest>()) }
    var learningSearch by remember { mutableStateOf("") }
    var nativeSearch by remember { mutableStateOf("") }

    val isComplete = learningLanguage != null && nativeLanguage != null &&
        learningLanguage != nativeLanguage &&
        selectedLevel != null && selectedInterests.isNotEmpty()

    // Onboarding is one long scrolling form, not a wizard, so a "step" is a section that has
    // been filled in. The ViewModel reports each only once; revising an answer is not progress.
    LaunchedEffect(Unit) { onAction(OnboardingAction.Started) }
    LaunchedEffect(nativeLanguage) {
        if (nativeLanguage != null) onAction(OnboardingAction.StepCompleted("native_language"))
    }
    LaunchedEffect(learningLanguage) {
        if (learningLanguage != null) onAction(OnboardingAction.StepCompleted("learning_language"))
    }
    LaunchedEffect(selectedLevel) {
        if (selectedLevel != null) onAction(OnboardingAction.StepCompleted("level"))
    }
    LaunchedEffect(selectedInterests) {
        if (selectedInterests.isNotEmpty()) onAction(OnboardingAction.StepCompleted("interests"))
    }

    fun completeOnboarding() {
        val learning = learningLanguage ?: return
        val native = nativeLanguage ?: return
        val level = selectedLevel ?: return
        // Theme is saved the moment it is picked.
        onAction(
            OnboardingAction.ContinueClicked(
                learningLanguage = learning,
                nativeLanguage = native,
                level = level,
                interests = selectedInterests
            )
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Fixed header (does not scroll)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Spacer(modifier = Modifier.height(20.dp))

                // Logo
                Icon(
                    imageVector = vectorResource(Res.drawable.nomi_logo),
                    contentDescription = "Logo",
                    tint = Color.Unspecified,
                    modifier = Modifier.size(56.dp)
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Title
                Text(
                    text = stringResource(Res.string.onboarding_title),
                    style = MaterialTheme.typography.displaySmall.copy(
                        brush = Brush.linearGradient(
                            colors = listOf(NomiColors.TextPrimary, NomiColors.AccentBlue)
                        )
                    )
                )

                Text(
                    text = stringResource(Res.string.onboarding_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NomiColors.TextSecondary,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            // Scrollable steps
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp)
                    .padding(bottom = 140.dp)
            ) {
                Spacer(modifier = Modifier.height(24.dp))

            // Step 1: Appearance
            StepHeader(step = 1, title = stringResource(Res.string.onboarding_step_appearance), isActive = true)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemeCard(
                    label = stringResource(Res.string.onboarding_theme_light),
                    isSelected = theme == AppTheme.Light,
                    onClick = { onAction(OnboardingAction.ThemeSelected(AppTheme.Light)) },
                    color = NomiColors.LightAccentYellowBg,
                    modifier = Modifier.weight(1f)
                )
                ThemeCard(
                    label = stringResource(Res.string.onboarding_theme_dark),
                    isSelected = theme == AppTheme.Dark,
                    onClick = { onAction(OnboardingAction.ThemeSelected(AppTheme.Dark)) },
                    color = NomiColors.LightTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                ThemeCard(
                    label = stringResource(Res.string.onboarding_theme_system),
                    isSelected = theme == AppTheme.System,
                    onClick = { onAction(OnboardingAction.ThemeSelected(AppTheme.System)) },
                    color = null,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Step 2: Native language. Asked before the learning language so the flow reads
            // native -> learning, the same direction Profile and every deck screen show.
            StepHeader(step = 2, title = stringResource(Res.string.onboarding_step_native), isActive = nativeLanguage != null)
            if (learningLanguage != null) {
                SameLanguageHint()
            }
            Spacer(modifier = Modifier.height(10.dp))

            NomiSearchField(
                value = nativeSearch,
                onValueChange = { nativeSearch = it },
                placeholder = stringResource(Res.string.onboarding_search_native_placeholder)
            )

            Spacer(modifier = Modifier.height(8.dp))

            val filteredNativeLanguages = if (nativeSearch.isBlank()) {
                listOf(Language.English, Language.Ukrainian, Language.Spanish, Language.French)
            } else {
                Language.all.filter { it.endonym.contains(nativeSearch, ignoreCase = true) }
            }

            LanguageGrid(
                languages = filteredNativeLanguages,
                selectedLanguage = nativeLanguage,
                // The language being learned can't also be the native one.
                disabledLanguage = learningLanguage,
                onLanguageSelected = { nativeLanguage = it }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Step 3: Learning language
            StepHeader(step = 3, title = stringResource(Res.string.onboarding_step_learning), isActive = learningLanguage != null)
            if (nativeLanguage != null) {
                SameLanguageHint()
            }
            Spacer(modifier = Modifier.height(10.dp))

            NomiSearchField(
                value = learningSearch,
                onValueChange = { learningSearch = it },
                placeholder = stringResource(Res.string.onboarding_search_learning_placeholder)
            )

            Spacer(modifier = Modifier.height(8.dp))

            val filteredLearningLanguages = if (learningSearch.isBlank()) {
                listOf(Language.English, Language.Ukrainian, Language.Spanish, Language.French)
            } else {
                Language.all.filter { it.endonym.contains(learningSearch, ignoreCase = true) }
            }

            LanguageGrid(
                languages = filteredLearningLanguages,
                selectedLanguage = learningLanguage,
                // The language picked as native can't also be the one being learned.
                disabledLanguage = nativeLanguage,
                onLanguageSelected = { learningLanguage = it }
            )

            // Once both are picked, spell the pair out in the app's usual
            // "native -> learning" form so a mis-tap is visible before Continue.
            val native = nativeLanguage
            val learning = learningLanguage
            if (native != null && learning != null) {
                Spacer(modifier = Modifier.height(12.dp))
                LanguagesComponent(
                    fromLanguage = native,
                    toLanguage = learning,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Step 4: Level
            StepHeader(step = 4, title = stringResource(Res.string.onboarding_step_level), isActive = selectedLevel != null)
            Text(
                text = stringResource(Res.string.onboarding_level_hint),
                style = MaterialTheme.typography.labelSmall,
                color = NomiColors.TextTertiary,
                modifier = Modifier.padding(start = 30.dp, top = 4.dp, bottom = 10.dp)
            )

            LevelGrid(
                selectedLevel = selectedLevel,
                onLevelSelected = { selectedLevel = it }
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Step 5: Interests
            StepHeader(step = 5, title = stringResource(Res.string.onboarding_step_interests), isActive = selectedInterests.isNotEmpty())
            Text(
                text = stringResource(Res.string.onboarding_interests_hint),
                style = MaterialTheme.typography.labelSmall,
                color = NomiColors.TextTertiary,
                modifier = Modifier.padding(start = 30.dp, top = 4.dp, bottom = 10.dp)
            )

            InterestGrid(
                selectedInterests = selectedInterests,
                onInterestToggled = { interest ->
                    selectedInterests = if (interest in selectedInterests) {
                        selectedInterests - interest
                    } else {
                        selectedInterests + interest
                    }
                }
            )
            }
        }

        // Bottom buttons
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, NomiColors.Background, NomiColors.Background)
                    )
                )
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.labelMedium,
                    color = NomiColors.Error,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 9.dp)
                )
            }

            if (isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp)
                        .clip(CircleShape),
                    color = NomiColors.AccentBlue,
                    trackColor = NomiColors.SurfaceVariant,
                )
            }

            NomiPrimaryButton(
                text = when {
                    isLoading -> stringResource(Res.string.button_generating)
                    isComplete -> stringResource(Res.string.button_continue)
                    else -> stringResource(Res.string.onboarding_select_languages_cta)
                },
                onClick = { completeOnboarding() },
                enabled = isComplete && !isLoading
            )
        }
    }
}

@Preview
@Composable
private fun OnboardingScreenLightPreview() {
    NomiPreview {
        OnboardingScreen(state = OnboardingUiState(), onAction = {})
    }
}

@Preview
@Composable
private fun OnboardingScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        OnboardingScreen(state = OnboardingUiState(), onAction = {})
    }
}
