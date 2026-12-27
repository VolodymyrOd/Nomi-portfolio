package com.nomi.app.feature.profile.di

import com.nomi.app.feature.profile.ui.ProfileViewModel
import com.nomi.app.feature.profile.ui.deleteAccount.DeleteAccountViewModel
import com.nomi.app.feature.profile.ui.settings.SettingsViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val profileFeatureModule = module {
    viewModelOf(::ProfileViewModel)
    viewModelOf(::SettingsViewModel)
    viewModelOf(::DeleteAccountViewModel)
}
