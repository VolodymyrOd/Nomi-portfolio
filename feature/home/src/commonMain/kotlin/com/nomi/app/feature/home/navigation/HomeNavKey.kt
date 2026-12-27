package com.nomi.app.feature.home.navigation

import androidx.navigation3.runtime.NavKey
import com.nomi.app.core.ui.navigation.AppNavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.subclass

@Serializable
data object HomeNavKey : AppNavKey {
    override val screenName: String get() = "home"
}

/** Non-Android targets cannot reflect, so every key is registered for polymorphic saved state. */
fun PolymorphicModuleBuilder<NavKey>.homeNavKeys() {
    subclass(HomeNavKey::class)
}
