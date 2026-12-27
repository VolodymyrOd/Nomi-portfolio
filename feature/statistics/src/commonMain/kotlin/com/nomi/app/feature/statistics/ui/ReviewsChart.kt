package com.nomi.app.feature.statistics.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.DailyActivity
import com.nomi.app.resources.Res
import com.nomi.app.resources.period_3months
import com.nomi.app.resources.period_month
import com.nomi.app.resources.period_week
import com.nomi.app.resources.period_year
import com.nomi.app.resources.stats_cards_reviewed_title
import com.nomi.app.resources.stats_retention_format
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.Month
import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Instant

internal fun localDateOf(epochMillis: Long): LocalDate =
    Instant.fromEpochMilliseconds(epochMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date

/**
 * One bar of the reviews chart; the last bar always contains today.
 */
internal data class ChartBar(val label: String, val count: Int)

private const val DAYS_IN_WEEK = 7

// Four whole weeks, so the month view is four equal bars.
private const val DAYS_IN_MONTH_VIEW = 28

// Thirteen weeks, drawn as seven bars of thirteen days.
private const val DAYS_IN_QUARTER_VIEW = 91
private const val DAYS_IN_FORTNIGHT_BAR = 13
private const val MONTHS_IN_YEAR = 12

// year * 100 + month sorts chronologically across a year boundary.
private const val MONTH_KEY_BASE = 100

/**
 * Buckets the daily activity into bars for the selected period:
 * days for a week, weeks for a month, fortnights for 3 months, months for a year.
 *
 * [dayLetters] and [monthLetters] are pre-resolved via stringResource by the caller,
 * since this function isn't itself @Composable.
 */
internal fun chartBars(
    dailyActivity: List<DailyActivity>,
    period: StatisticsPeriod,
    dayLetters: Map<DayOfWeek, String>,
    monthLetters: Map<Month, String>
): List<ChartBar> {
    fun dayMonthLabel(activity: DailyActivity): String {
        val date = localDateOf(activity.dayStartMillis)
        return "${date.day}.${date.month.number}"
    }
    return when (period) {
        StatisticsPeriod.Week -> dailyActivity.takeLast(DAYS_IN_WEEK).map {
            ChartBar(dayLetters.getValue(localDateOf(it.dayStartMillis).dayOfWeek), it.reviewCount)
        }

        StatisticsPeriod.Month -> dailyActivity.takeLast(DAYS_IN_MONTH_VIEW).chunked(DAYS_IN_WEEK).map { week ->
            ChartBar(dayMonthLabel(week.first()), week.sumOf { it.reviewCount })
        }

        StatisticsPeriod.ThreeMonths ->
            dailyActivity.takeLast(DAYS_IN_QUARTER_VIEW).chunked(DAYS_IN_FORTNIGHT_BAR).map { fortnight ->
                ChartBar(dayMonthLabel(fortnight.first()), fortnight.sumOf { it.reviewCount })
            }

        StatisticsPeriod.Year ->
            dailyActivity
                .groupBy { localDateOf(it.dayStartMillis).let { d -> d.year * MONTH_KEY_BASE + d.month.number } }
                .entries.sortedBy { it.key }
                .takeLast(MONTHS_IN_YEAR)
                .map { (_, days) ->
                    ChartBar(
                        monthLetters.getValue(localDateOf(days.first().dayStartMillis).month),
                        days.sumOf { it.reviewCount }
                    )
                }
    }
}

/**
 * Cards reviewed card with period tabs and bar chart
 */
@Composable
internal fun CardsReviewedCard(
    dailyActivity: List<DailyActivity>,
    retentionPercent: Int?,
    onPeriodSelected: (StatisticsPeriod) -> Unit
) {
    var selectedPeriod by remember { mutableStateOf(StatisticsPeriod.Week) }
    val periods = listOf(
        stringResource(Res.string.period_week),
        stringResource(Res.string.period_month),
        stringResource(Res.string.period_3months),
        stringResource(Res.string.period_year)
    )

    NomiCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(Res.string.stats_cards_reviewed_title),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NomiColors.TextPrimary
                )
                if (retentionPercent != null) {
                    Text(
                        text = stringResource(Res.string.stats_retention_format, retentionPercent),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = NomiColors.Success
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Period tabs
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(100.dp))
                    .background(NomiColors.SurfaceVariant)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(0.dp)
            ) {
                periods.forEachIndexed { index, period ->
                    val tab = StatisticsPeriod.entries[index]
                    val isSelected = tab == selectedPeriod

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .then(
                                if (isSelected) {
                                    Modifier.background(NomiColors.AccentBlue)
                                } else {
                                    Modifier
                                }
                            )
                            .clickable {
                                if (tab != selectedPeriod) onPeriodSelected(tab)
                                selectedPeriod = tab
                            }
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = period,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (isSelected) Color.White else NomiColors.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            val dayLetters = DayOfWeek.entries.associateWith { dayLetterResource(it) }
            val monthLetters = Month.entries.associateWith { monthLetterResource(it) }
            ReviewsChart(bars = chartBars(dailyActivity, selectedPeriod, dayLetters, monthLetters))
        }
    }
}

/**
 * Bar chart of review counts; the last bar (the bucket containing today) is highlighted.
 */
@Composable
internal fun ReviewsChart(bars: List<ChartBar>) {
    if (bars.isEmpty()) return
    val maxCount = bars.maxOf { it.count }.coerceAtLeast(1)
    val barWidth = if (bars.size <= 7) 36.dp else 18.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        bars.forEachIndexed { index, bar ->
            val isCurrent = index == bars.lastIndex

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom,
                modifier = Modifier.weight(1f)
            ) {
                val heightFraction = bar.count.toFloat() / maxCount
                Box(
                    modifier = Modifier
                        .width(barWidth)
                        .height((100 * heightFraction).dp.coerceAtLeast(12.dp))
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isCurrent) NomiColors.AccentBlue else NomiColors.SurfaceVariant
                        )
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = bar.label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = if (isCurrent) NomiColors.AccentBlue else NomiColors.TextTertiary,
                    maxLines = 1
                )
            }
        }
    }
}
