package com.nomi.app.feature.deck.di

import com.nomi.app.feature.deck.domain.AutofillCardUseCase
import com.nomi.app.feature.deck.domain.DefaultSourceContentReader
import com.nomi.app.feature.deck.domain.GenerateCardsUseCase
import com.nomi.app.feature.deck.domain.SourceContentReader
import com.nomi.app.feature.deck.ui.addCard.AddCardViewModel
import com.nomi.app.feature.deck.ui.createDeck.CreateDeckViewModel
import com.nomi.app.feature.deck.ui.deckDetail.DeckDetailViewModel
import com.nomi.app.feature.deck.ui.editCard.EditCardViewModel
import com.nomi.app.feature.deck.ui.editDeck.EditDeckViewModel
import com.nomi.app.feature.deck.ui.generateCards.GenerateCardsViewModel
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.factoryOf
import org.koin.core.module.dsl.singleOf
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val deckFeatureModule = module {
    singleOf(::DefaultSourceContentReader) { bind<SourceContentReader>() }
    factory { GenerateCardsUseCase(get(), get(), get(), get(), get()) }
    factoryOf(::AutofillCardUseCase)

    viewModel { (deckId: String) -> DeckDetailViewModel(get(), get(), get(), get(), get(), deckId) }
    viewModelOf(::CreateDeckViewModel)
    viewModel { (deckId: String) -> AddCardViewModel(get(), get(), get(), deckId) }
    viewModel { (deckId: String) -> GenerateCardsViewModel(get(), get(), get(), deckId) }
    viewModel { (cardId: String) -> EditCardViewModel(get(), get(), cardId) }
    viewModel { (deckId: String) -> EditDeckViewModel(get(), get(), get(), get(), deckId) }
}
