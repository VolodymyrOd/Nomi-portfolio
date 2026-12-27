package com.nomi.app.feature.study.di

import com.nomi.app.core.model.PracticeMode
import com.nomi.app.feature.study.ui.StudyViewModel
import com.nomi.app.feature.study.ui.practice.PracticeViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val studyFeatureModule = module {
    viewModel { (deckId: String?) ->
        StudyViewModel(get(), get(), get(), get(), get(), get(), get(), get(), get(), deckId)
    }
    viewModel { (deckId: String?, mode: PracticeMode) ->
        PracticeViewModel(get(), get(), get(), get(), get(), get(), deckId, mode)
    }
}
