package com.nomi.app.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nomi.app.core.designsystem.icons.ArrowForwardIcon
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.Language
import com.nomi.app.resources.Res
import com.nomi.app.resources.dialog_title_learning_language
import com.nomi.app.resources.dialog_title_native_language
import org.jetbrains.compose.resources.stringResource

/**
 * Which language slot a language-picker dialog is currently editing.
 */
private enum class LanguageTarget { From, To }

@Composable
fun LanguagesComponent(
    fromLanguage: Language,
    toLanguage: Language,
    onFromChange: ((Language) -> Unit)? = null,
    onToChange: ((Language) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var editingLanguage by remember { mutableStateOf<LanguageTarget?>(null) }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "${fromLanguage.flag} ${fromLanguage.endonym}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = NomiColors.TextPrimary,
            modifier = Modifier.clickable(onFromChange != null) { editingLanguage = LanguageTarget.From }
        )
        Spacer(modifier = Modifier.width(8.dp))
        ArrowForwardIcon(color = NomiColors.AccentBlue)
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "${toLanguage.flag} ${toLanguage.endonym}",
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = NomiColors.TextPrimary,
            modifier = Modifier.clickable(onToChange != null) { editingLanguage = LanguageTarget.To }
        )
    }


    editingLanguage?.let { target ->
        val current = if (target == LanguageTarget.From) fromLanguage else toLanguage
        LanguagePickerDialog(
            title = if (target == LanguageTarget.From) stringResource(Res.string.dialog_title_native_language) else stringResource(
                Res.string.dialog_title_learning_language
            ),
            selectedLanguage = current,
            // The other half of the pair is off limits: native and learning must differ.
            disabledLanguage = if (target == LanguageTarget.From) toLanguage else fromLanguage,
            onLanguageSelected = { language ->
                when (target) {
                    LanguageTarget.From -> onFromChange?.invoke(language)
                    LanguageTarget.To -> onToChange?.invoke(language)
                }
                editingLanguage = null
            },
            onDismiss = { editingLanguage = null }
        )
    }
}