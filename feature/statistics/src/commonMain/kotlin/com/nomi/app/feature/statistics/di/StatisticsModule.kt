package com.nomi.app.feature.statistics.di

import com.nomi.app.feature.statistics.ui.StatisticsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val statisticsFeatureModule = module {
    viewModelOf(::StatisticsViewModel)
}
