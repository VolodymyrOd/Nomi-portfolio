package com.nomi.app.feature.study.ui.tabs

import com.nomi.app.core.model.Card

/**
 * Which section was tapped to determine reveal order
 */
enum class TappedSection {
    /** Tapped on the card, not on a stub: description first. */
    Card,

    /** Tapped on the description stub: description first. */
    Description,

    /** Tapped on the translation stub: translation first. */
    Translation
}

/**
 * Reveal state tracking which sections are shown
 */
data class RevealState(
    val descriptionRevealed: Boolean = false,
    val translationRevealed: Boolean = false,
    val revealOrder: TappedSection = TappedSection.Card
) {
    val isFullyRevealed: Boolean get() = descriptionRevealed && translationRevealed

    fun revealNext(): RevealState {
        if (isFullyRevealed) return this

        return when {
            // Nothing revealed yet - reveal based on order
            !descriptionRevealed && !translationRevealed -> {
                when (revealOrder) {
                    TappedSection.Translation -> copy(translationRevealed = true)
                    else -> copy(descriptionRevealed = true) // Card or Description
                }
            }

            // One revealed - reveal the other
            descriptionRevealed && !translationRevealed -> copy(translationRevealed = true)

            !descriptionRevealed && translationRevealed -> copy(descriptionRevealed = true)

            else -> this
        }
    }

    fun withTappedSection(section: TappedSection): RevealState {
        if (descriptionRevealed && translationRevealed) return this

        // If tapping on a specific stub, set the order and reveal it
        return when (section) {
            TappedSection.Description -> {
                if (!descriptionRevealed) {
                    copy(revealOrder = section, descriptionRevealed = true)
                } else {
                    revealNext()
                }
            }

            TappedSection.Translation -> {
                if (!translationRevealed) {
                    copy(revealOrder = section, translationRevealed = true)
                } else {
                    revealNext()
                }
            }

            TappedSection.Card -> {
                copy(revealOrder = section).revealNext()
            }
        }
    }
}
