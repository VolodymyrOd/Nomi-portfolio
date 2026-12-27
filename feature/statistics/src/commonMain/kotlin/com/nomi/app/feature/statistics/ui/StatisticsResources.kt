package com.nomi.app.feature.statistics.ui

import androidx.compose.runtime.Composable
import com.nomi.app.resources.Res
import com.nomi.app.resources.day_letter_friday
import com.nomi.app.resources.day_letter_monday
import com.nomi.app.resources.day_letter_saturday
import com.nomi.app.resources.day_letter_sunday
import com.nomi.app.resources.day_letter_thursday
import com.nomi.app.resources.day_letter_tuesday
import com.nomi.app.resources.day_letter_wednesday
import com.nomi.app.resources.month_full_april
import com.nomi.app.resources.month_full_august
import com.nomi.app.resources.month_full_december
import com.nomi.app.resources.month_full_february
import com.nomi.app.resources.month_full_january
import com.nomi.app.resources.month_full_july
import com.nomi.app.resources.month_full_june
import com.nomi.app.resources.month_full_march
import com.nomi.app.resources.month_full_may
import com.nomi.app.resources.month_full_november
import com.nomi.app.resources.month_full_october
import com.nomi.app.resources.month_full_september
import com.nomi.app.resources.month_letter_april
import com.nomi.app.resources.month_letter_august
import com.nomi.app.resources.month_letter_december
import com.nomi.app.resources.month_letter_february
import com.nomi.app.resources.month_letter_january
import com.nomi.app.resources.month_letter_july
import com.nomi.app.resources.month_letter_june
import com.nomi.app.resources.month_letter_march
import com.nomi.app.resources.month_letter_may
import com.nomi.app.resources.month_letter_november
import com.nomi.app.resources.month_letter_october
import com.nomi.app.resources.month_letter_september
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Month
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun dayLetterResource(day: DayOfWeek): String = stringResource(
    when (day) {
        DayOfWeek.MONDAY -> Res.string.day_letter_monday
        DayOfWeek.TUESDAY -> Res.string.day_letter_tuesday
        DayOfWeek.WEDNESDAY -> Res.string.day_letter_wednesday
        DayOfWeek.THURSDAY -> Res.string.day_letter_thursday
        DayOfWeek.FRIDAY -> Res.string.day_letter_friday
        DayOfWeek.SATURDAY -> Res.string.day_letter_saturday
        DayOfWeek.SUNDAY -> Res.string.day_letter_sunday
    }
)

@Composable
internal fun monthLetterResource(month: Month): String = stringResource(
    when (month) {
        Month.JANUARY -> Res.string.month_letter_january
        Month.FEBRUARY -> Res.string.month_letter_february
        Month.MARCH -> Res.string.month_letter_march
        Month.APRIL -> Res.string.month_letter_april
        Month.MAY -> Res.string.month_letter_may
        Month.JUNE -> Res.string.month_letter_june
        Month.JULY -> Res.string.month_letter_july
        Month.AUGUST -> Res.string.month_letter_august
        Month.SEPTEMBER -> Res.string.month_letter_september
        Month.OCTOBER -> Res.string.month_letter_october
        Month.NOVEMBER -> Res.string.month_letter_november
        Month.DECEMBER -> Res.string.month_letter_december
    }
)

@Composable
internal fun monthFullNameResource(month: Month): String = stringResource(
    when (month) {
        Month.JANUARY -> Res.string.month_full_january
        Month.FEBRUARY -> Res.string.month_full_february
        Month.MARCH -> Res.string.month_full_march
        Month.APRIL -> Res.string.month_full_april
        Month.MAY -> Res.string.month_full_may
        Month.JUNE -> Res.string.month_full_june
        Month.JULY -> Res.string.month_full_july
        Month.AUGUST -> Res.string.month_full_august
        Month.SEPTEMBER -> Res.string.month_full_september
        Month.OCTOBER -> Res.string.month_full_october
        Month.NOVEMBER -> Res.string.month_full_november
        Month.DECEMBER -> Res.string.month_full_december
    }
)
