package com.nomi.app.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nomi.app.core.designsystem.components.NomiSearchField
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiTextStyles
import com.nomi.app.core.model.Language
import com.nomi.app.resources.Res
import com.nomi.app.resources.empty_no_languages_found
import com.nomi.app.resources.field_language_search_placeholder
import com.nomi.app.resources.hint_languages_must_differ
import org.jetbrains.compose.resources.stringResource

/**
 * Modal dialog that lets the user pick a language from a searchable list.
 * Selecting a language invokes [onLanguageSelected] and dismisses the dialog.
 *
 * [disabledLanguage] is the language already taken by the other slot of a pair (e.g. the
 * native language while picking the learning one). It stays listed but dimmed and inert,
 * so the user can see why it isn't available instead of wondering where it went.
 */
@Composable
fun LanguagePickerDialog(
    title: String,
    selectedLanguage: Language,
    onLanguageSelected: (Language) -> Unit,
    onDismiss: () -> Unit,
    languages: List<Language> = Language.all,
    disabledLanguage: Language? = null
) {
    var query by remember { mutableStateOf("") }

    val filtered = remember(query, languages) {
        if (query.isBlank()) {
            languages
        } else {
            languages.filter { it.endonym.contains(query.trim(), ignoreCase = true) }
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(NomiColors.Surface)
                .border(1.dp, NomiColors.CardBorder, RoundedCornerShape(22.dp))
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = NomiColors.TextPrimary
            )

            Spacer(modifier = Modifier.height(14.dp))

            NomiSearchField(
                value = query,
                onValueChange = { query = it },
                placeholder = stringResource(Res.string.field_language_search_placeholder)
            )

            if (disabledLanguage != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(Res.string.hint_languages_must_differ),
                    style = MaterialTheme.typography.labelSmall,
                    color = NomiColors.TextTertiary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (filtered.isEmpty()) {
                Text(
                    text = stringResource(Res.string.empty_no_languages_found),
                    style = MaterialTheme.typography.bodyMedium,
                    color = NomiColors.TextTertiary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    textAlign = TextAlign.Center
                )
            } else {
                LazyColumn(
                    modifier = Modifier.heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filtered, key = { it.code }) { language ->
                        val isDisabled = language.code == disabledLanguage?.code
                        LanguageOptionRow(
                            language = language,
                            isSelected = !isDisabled && language.code == selectedLanguage.code,
                            isDisabled = isDisabled,
                            onClick = { onLanguageSelected(language) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguageOptionRow(
    language: Language,
    isSelected: Boolean,
    isDisabled: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentAlpha = if (isDisabled) 0.35f else 1f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (isSelected) NomiColors.AccentBlueBg else NomiColors.SurfaceVariant)
            .border(
                width = 1.5.dp,
                color = when {
                    isSelected -> NomiColors.AccentBlue
                    isDisabled -> NomiColors.CardBorder.copy(alpha = contentAlpha)
                    else -> NomiColors.CardBorder
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = !isDisabled,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = language.flag,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.alpha(contentAlpha)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = language.endonym,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = (if (isSelected) NomiColors.AccentBlue else NomiColors.TextPrimary)
                .copy(alpha = contentAlpha),
            modifier = Modifier.weight(1f)
        )
        if (isSelected) {
            Text(
                text = "✓",
                style = NomiTextStyles.chip,
                color = NomiColors.AccentBlue
            )
        }
    }
}
