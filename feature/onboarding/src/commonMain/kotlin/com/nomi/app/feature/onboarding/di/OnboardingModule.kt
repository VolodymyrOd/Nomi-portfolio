package com.nomi.app.feature.onboarding.di

import com.nomi.app.feature.onboarding.ui.SplashViewModel
import com.nomi.app.feature.onboarding.ui.onboarding.OnboardingViewModel
import com.nomi.app.feature.onboarding.ui.signIn.SignInViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val onboardingFeatureModule = module {
    viewModelOf(::SplashViewModel)
    viewModelOf(::OnboardingViewModel)
    viewModelOf(::SignInViewModel)
}
