package com.nomi.app.feature.statistics.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.nomi.app.feature.statistics.ui.StatisticsRoute
import com.nomi.app.feature.statistics.ui.StatisticsViewModel
import org.koin.compose.viewmodel.koinViewModel

fun EntryProviderScope<NavKey>.statisticsEntries() {
    entry<StatisticsNavKey> {
        StatisticsRoute(viewModel = koinViewModel<StatisticsViewModel>())
    }
}
