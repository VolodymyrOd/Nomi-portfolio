package com.nomi.app.core.domain.di

import com.nomi.app.core.domain.reminder.ReminderContextProvider
import com.nomi.app.core.domain.review.ReviewPromptManager
import com.nomi.app.core.domain.statistics.StreakFreezeManager
import com.nomi.app.core.domain.usecase.ChangeDeckLearningModeUseCase
import com.nomi.app.core.domain.usecase.LoadStudySessionUseCase
import com.nomi.app.core.domain.usecase.RecordPracticeAnswerUseCase
import com.nomi.app.core.domain.usecase.RecordReviewUseCase
import com.nomi.app.core.domain.usecase.ResetProgressUseCase
import com.nomi.app.core.domain.usecase.SetCardStatusUseCase
import com.nomi.app.core.domain.usecase.UpdateReminderSettingsUseCase
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

val domainModule = module {
    singleOf(::StreakFreezeManager)
    singleOf(::ReminderContextProvider)
    singleOf(::ReviewPromptManager)

    // Not factoryOf: the clock and time zone parameters keep their defaults.
    factory { RecordReviewUseCase(get(), get(), get(), get(), get(), get()) }
    factoryOf(::LoadStudySessionUseCase)
    factoryOf(::RecordPracticeAnswerUseCase)
    factoryOf(::SetCardStatusUseCase)
    factoryOf(::ChangeDeckLearningModeUseCase)
    factoryOf(::ResetProgressUseCase)
    factoryOf(::UpdateReminderSettingsUseCase)
}
