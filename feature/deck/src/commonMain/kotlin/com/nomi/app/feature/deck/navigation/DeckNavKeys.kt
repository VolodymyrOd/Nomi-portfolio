package com.nomi.app.feature.deck.navigation

import androidx.navigation3.runtime.NavKey
import com.nomi.app.core.analytics.AnalyticsParams
import com.nomi.app.core.analytics.analyticsValue
import com.nomi.app.core.model.DeckCreationMethod
import com.nomi.app.core.ui.navigation.AppNavKey
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.PolymorphicModuleBuilder
import kotlinx.serialization.modules.subclass

@Serializable
data class DeckDetailNavKey(val deckId: String) : AppNavKey {
    override val screenName: String get() = "deck_detail"
}

/** The list of ways to create a deck. */
@Serializable
data object CreateDeckNavKey : AppNavKey {
    override val screenName: String get() = "create_deck"
}

/** The creation form for one [method]. */
@Serializable
data class CreateDeckSourceNavKey(val method: DeckCreationMethod = DeckCreationMethod.AI) : AppNavKey {
    override val screenName: String get() = "create_deck_source"
    override val analyticsParams: Map<String, Any>
        get() = mapOf(AnalyticsParams.CREATION_METHOD to method.analyticsValue())
}

@Serializable
data class AddCardNavKey(val deckId: String) : AppNavKey {
    override val screenName: String get() = "add_card"
}

/** Generates cards (AI or any import source) into an existing deck. */
@Serializable
data class GenerateCardsNavKey(
    val deckId: String,
    val method: DeckCreationMethod = DeckCreationMethod.AI
) : AppNavKey {
    override val screenName: String get() = "generate_cards"
    override val analyticsParams: Map<String, Any>
        get() = mapOf(AnalyticsParams.CREATION_METHOD to method.analyticsValue())
}

@Serializable
data class EditCardNavKey(val deckId: String, val cardId: String) : AppNavKey {
    override val screenName: String get() = "edit_card"
}

@Serializable
data class EditDeckNavKey(val deckId: String) : AppNavKey {
    override val screenName: String get() = "edit_deck"
}

fun PolymorphicModuleBuilder<NavKey>.deckNavKeys() {
    subclass(DeckDetailNavKey::class)
    subclass(CreateDeckNavKey::class)
    subclass(CreateDeckSourceNavKey::class)
    subclass(AddCardNavKey::class)
    subclass(GenerateCardsNavKey::class)
    subclass(EditCardNavKey::class)
    subclass(EditDeckNavKey::class)
}
