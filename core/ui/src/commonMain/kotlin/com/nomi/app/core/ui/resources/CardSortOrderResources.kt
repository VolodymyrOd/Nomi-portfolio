package com.nomi.app.core.ui.resources

import androidx.compose.runtime.Composable
import com.nomi.app.core.model.CardSortOrder
import com.nomi.app.resources.Res
import com.nomi.app.resources.card_sort_alphabetical
import com.nomi.app.resources.card_sort_alphabetical_desc
import com.nomi.app.resources.card_sort_default
import com.nomi.app.resources.card_sort_status
import org.jetbrains.compose.resources.stringResource

@Composable
fun CardSortOrder.localizedDisplayName(): String = stringResource(
    when (this) {
        CardSortOrder.Default -> Res.string.card_sort_default
        CardSortOrder.Alphabetical -> Res.string.card_sort_alphabetical
        CardSortOrder.AlphabeticalDesc -> Res.string.card_sort_alphabetical_desc
        CardSortOrder.Status -> Res.string.card_sort_status
    }
)
