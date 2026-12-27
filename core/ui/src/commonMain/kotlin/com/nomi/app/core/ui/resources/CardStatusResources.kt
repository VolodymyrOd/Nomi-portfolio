package com.nomi.app.core.ui.resources

import androidx.compose.runtime.Composable
import com.nomi.app.core.model.CardStatus
import com.nomi.app.resources.Res
import com.nomi.app.resources.card_status_learned
import com.nomi.app.resources.card_status_learning
import com.nomi.app.resources.card_status_new
import org.jetbrains.compose.resources.stringResource

@Composable
fun CardStatus.localizedDisplayName(): String = stringResource(
    when (this) {
        CardStatus.New -> Res.string.card_status_new
        CardStatus.Learning -> Res.string.card_status_learning
        CardStatus.Learned -> Res.string.card_status_learned
    }
)
