package com.nomi.app.feature.statistics.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.ui.preview.PreviewData
import com.nomi.app.resources.Res
import com.nomi.app.resources.home_streak_label
import com.nomi.app.resources.statistics_title
import com.nomi.app.resources.stats_cards_reviewed
import com.nomi.app.resources.stats_deck_mastery_title
import com.nomi.app.resources.stats_goal_format
import com.nomi.app.resources.stats_show_less
import com.nomi.app.resources.stats_show_more
import com.nomi.app.resources.stats_streak_freezes_format
import com.nomi.app.resources.stats_today_progress_title
import com.nomi.app.resources.stats_words_learned_label
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Statistics screen showing learning progress
 */
@Composable
fun StatisticsRoute(
    viewModel: StatisticsViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    StatisticsScreen(
        uiState = uiState,
        onPeriodSelected = viewModel::onPeriodSelected,
        modifier = modifier
    )
}

@Composable
fun StatisticsScreen(
    uiState: StatisticsUiState,
    onPeriodSelected: (StatisticsPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxSize()
    ) {
        // Fixed header: stays pinned while the content below scrolls.
        Text(
            text = stringResource(Res.string.statistics_title),
            style = MaterialTheme.typography.headlineLarge,
            color = NomiColors.TextPrimary,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 8.dp, bottom = 20.dp)
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
        ) {
            // Overview stats row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatBox(
                    value = uiState.wordsLearned.toString(),
                    label = stringResource(Res.string.stats_words_learned_label),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                StatBox(
                    value = "${uiState.streakDays}      🔥",
                    label = stringResource(Res.string.home_streak_label),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    valueColor = NomiColors.StreakOrange,
                    // Only surface remaining streak freezes on a day with no reviews yet,
                    // when the streak is actually at risk.
                    sublabel = if (uiState.reviewsToday == 0) {
                        stringResource(Res.string.stats_streak_freezes_format, uiState.streakFreezesLeft)
                    } else {
                        null
                    }
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Today's progress card
            NomiCard(modifier = Modifier.fillMaxWidth()) {
                Column {
                    Text(
                        text = stringResource(Res.string.stats_today_progress_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = NomiColors.TextPrimary
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(100.dp))
                            .background(NomiColors.SurfaceVariant)
                    ) {
                        val progress = if (uiState.dailyTarget > 0) {
                            uiState.reviewsToday.toFloat() / uiState.dailyTarget
                        } else 0f
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(progress.coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(100.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
                                    )
                                )
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = pluralStringResource(Res.plurals.stats_cards_reviewed, uiState.reviewsToday, uiState.reviewsToday),
                            style = MaterialTheme.typography.bodySmall,
                            color = NomiColors.TextSecondary
                        )
                        Text(
                            text = stringResource(Res.string.stats_goal_format, uiState.dailyTarget),
                            style = MaterialTheme.typography.bodySmall,
                            color = NomiColors.TextTertiary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Cards reviewed chart with tabs
            CardsReviewedCard(
                dailyActivity = uiState.dailyActivity,
                retentionPercent = uiState.retentionPercent,
                onPeriodSelected = onPeriodSelected
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Deck mastery card
            if (uiState.deckMastery.isNotEmpty()) {
                var deckMasteryExpanded by remember { mutableStateOf(false) }
                val visibleDeckMastery = if (deckMasteryExpanded) {
                    uiState.deckMastery
                } else {
                    uiState.deckMastery.take(DECK_MASTERY_COLLAPSED_LIMIT)
                }

                NomiCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Text(
                            text = stringResource(Res.string.stats_deck_mastery_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = NomiColors.TextPrimary
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            visibleDeckMastery.forEach { deck ->
                                DeckMasteryRow(
                                    name = deck.name,
                                    percent = deck.percent
                                )
                            }
                        }

                        if (uiState.deckMastery.size > DECK_MASTERY_COLLAPSED_LIMIT) {
                            Spacer(modifier = Modifier.height(12.dp))

                            Text(
                                text = stringResource(
                                    if (deckMasteryExpanded) Res.string.stats_show_less else Res.string.stats_show_more
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = NomiColors.AccentBlue,
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .clickable { deckMasteryExpanded = !deckMasteryExpanded }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // Activity calendar card
            ActivityCalendar(dailyActivity = uiState.dailyActivity)

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

private const val DECK_MASTERY_COLLAPSED_LIMIT = 5

@Preview
@Composable
private fun StatisticsScreenLightPreview() {
    NomiPreview {
        StatisticsScreen(
            uiState = StatisticsUiState(
                wordsLearned = 128,
                streakDays = 7,
                streakFreezesLeft = 2,
                reviewsToday = 18,
                retentionPercent = 86,
                dailyActivity = PreviewData.activity,
                deckMastery = PreviewData.decks.map { DeckMastery(it.name, it.progressPercent) }
            ),
            onPeriodSelected = {}
        )
    }
}

@Preview
@Composable
private fun StatisticsScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        StatisticsScreen(
            uiState = StatisticsUiState(
                wordsLearned = 128,
                streakDays = 7,
                streakFreezesLeft = 2,
                reviewsToday = 18,
                retentionPercent = 86,
                dailyActivity = PreviewData.activity,
                deckMastery = PreviewData.decks.map { DeckMastery(it.name, it.progressPercent) }
            ),
            onPeriodSelected = {}
        )
    }
}
