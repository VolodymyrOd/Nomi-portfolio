package com.nomi.app.feature.statistics.navigation

import androidx.navigation3.runtime.NavKey
import com.nomi.app.core.ui.navigation.AppNavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.subclass

@Serializable
data object StatisticsNavKey : AppNavKey {
    override val screenName: String get() = "statistics"
}

fun PolymorphicModuleBuilder<NavKey>.statisticsNavKeys() {
    subclass(StatisticsNavKey::class)
}
