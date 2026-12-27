package com.nomi.app.core.ui.resources

import androidx.compose.runtime.Composable
import com.nomi.app.core.model.Interest
import com.nomi.app.resources.Res
import com.nomi.app.resources.interest_art
import com.nomi.app.resources.interest_business
import com.nomi.app.resources.interest_food
import com.nomi.app.resources.interest_health
import com.nomi.app.resources.interest_movies
import com.nomi.app.resources.interest_music
import com.nomi.app.resources.interest_nature
import com.nomi.app.resources.interest_sports
import com.nomi.app.resources.interest_technology
import com.nomi.app.resources.interest_travel
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The localized name resource for this interest, usable outside Compose (e.g. via `getString`). */
fun Interest.nameResource(): StringResource = when (this) {
    Interest.Travel -> Res.string.interest_travel
    Interest.Food -> Res.string.interest_food
    Interest.Sports -> Res.string.interest_sports
    Interest.Music -> Res.string.interest_music
    Interest.Movies -> Res.string.interest_movies
    Interest.Technology -> Res.string.interest_technology
    Interest.Business -> Res.string.interest_business
    Interest.Health -> Res.string.interest_health
    Interest.Nature -> Res.string.interest_nature
    Interest.Art -> Res.string.interest_art
}

@Composable
fun Interest.localizedDisplayName(): String = stringResource(nameResource())
