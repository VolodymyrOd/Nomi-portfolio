package com.nomi.app.feature.statistics.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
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
import com.nomi.app.core.common.currentTimeMillis
import com.nomi.app.core.designsystem.components.NomiCard
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.DailyActivity
import com.nomi.app.resources.Res
import com.nomi.app.resources.stats_active_days
import com.nomi.app.resources.stats_month_year_format
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Activity calendar showing a real month heatmap of review activity
 */
@Composable
internal fun ActivityCalendar(dailyActivity: List<DailyActivity>) {
    var monthOffset by remember { mutableStateOf(0) }

    val today = remember { localDateOf(currentTimeMillis()) }
    val firstOfMonth = LocalDate(today.year, today.month, 1).plus(monthOffset, DateTimeUnit.MONTH)
    val daysInMonth = firstOfMonth.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY).day
    val firstDayOfWeek = firstOfMonth.dayOfWeek.isoDayNumber - 1 // Monday = 0

    val reviewsByDate = remember(dailyActivity) {
        dailyActivity.associate { localDateOf(it.dayStartMillis) to it.reviewCount }
    }

    fun reviewsOn(dayOfMonth: Int): Int =
        reviewsByDate[LocalDate(firstOfMonth.year, firstOfMonth.month, dayOfMonth)] ?: 0

    val activeDays = (1..daysInMonth).count { reviewsOn(it) > 0 }
    val monthName = monthFullNameResource(firstOfMonth.month)

    NomiCard(modifier = Modifier.fillMaxWidth()) {
        Column {
            // Month navigation header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(NomiColors.SurfaceVariant)
                        .clickable { monthOffset-- },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "<",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = NomiColors.TextSecondary
                    )
                }

                Text(
                    text = stringResource(Res.string.stats_month_year_format, monthName, firstOfMonth.year),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NomiColors.TextPrimary
                )

                // Navigation stops at the current month: the future has no activity.
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(NomiColors.SurfaceVariant)
                        .clickable(enabled = monthOffset < 0) { monthOffset++ },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = ">",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (monthOffset < 0) NomiColors.TextSecondary else NomiColors.TextTertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Day labels
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // DayOfWeek is declared Monday-first, which is the order the grid uses.
                val weekdayLetters = DayOfWeek.entries.map { dayLetterResource(it) }
                weekdayLetters.forEach { day ->
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = day,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = NomiColors.TextTertiary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Calendar grid
            val totalCells = firstDayOfWeek + daysInMonth
            val rows = (totalCells + 6) / 7

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (row in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (col in 0 until 7) {
                            val cellIndex = row * 7 + col
                            val dayOfMonth = cellIndex - firstDayOfWeek + 1

                            Box(modifier = Modifier.weight(1f)) {
                                if (dayOfMonth in 1..daysInMonth) {
                                    ActivityCell(
                                        activityLevel = activityLevel(reviewsOn(dayOfMonth)),
                                        isToday = monthOffset == 0 && dayOfMonth == today.day
                                    )
                                } else {
                                    // Empty cell
                                    Box(
                                        modifier = Modifier
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.Transparent)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = pluralStringResource(Res.plurals.stats_active_days, activeDays, activeDays),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = NomiColors.AccentBlue
            )
        }
    }
}

internal fun activityLevel(reviewCount: Int): Int = when {
    reviewCount == 0 -> ACTIVITY_NONE
    reviewCount < LIGHT_DAY_REVIEWS -> ACTIVITY_LIGHT
    reviewCount < BUSY_DAY_REVIEWS -> ACTIVITY_MEDIUM
    else -> ACTIVITY_HIGH
}

// Shade steps of a calendar cell, and the review counts that separate them.
private const val ACTIVITY_NONE = 0
private const val ACTIVITY_LIGHT = 1
private const val ACTIVITY_MEDIUM = 2
private const val ACTIVITY_HIGH = 3
private const val LIGHT_DAY_REVIEWS = 10
private const val BUSY_DAY_REVIEWS = 25

/**
 * Single activity cell in the calendar
 */
@Composable
internal fun ActivityCell(
    activityLevel: Int,
    isToday: Boolean
) {
    val backgroundColor = when (activityLevel) {
        0 -> NomiColors.SurfaceVariant
        1 -> NomiColors.AccentBlue.copy(alpha = 0.3f)
        2 -> NomiColors.AccentBlue.copy(alpha = 0.6f)
        else -> NomiColors.AccentBlue
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(6.dp))
            .background(backgroundColor)
            .then(
                if (isToday) {
                    Modifier.border(
                        width = 2.dp,
                        color = NomiColors.AccentYellow,
                        shape = RoundedCornerShape(6.dp)
                    )
                } else {
                    Modifier
                }
            )
    )
}
