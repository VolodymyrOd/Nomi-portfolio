package com.nomi.app.core.ui.resources

import androidx.compose.runtime.Composable
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.resources.Res
import com.nomi.app.resources.level_a1
import com.nomi.app.resources.level_a2
import com.nomi.app.resources.level_b1
import com.nomi.app.resources.level_b2
import com.nomi.app.resources.level_c1
import com.nomi.app.resources.level_c2
import org.jetbrains.compose.resources.stringResource

@Composable
fun LanguageLevel.localizedDisplayName(): String = stringResource(
    when (this) {
        LanguageLevel.A1 -> Res.string.level_a1
        LanguageLevel.A2 -> Res.string.level_a2
        LanguageLevel.B1 -> Res.string.level_b1
        LanguageLevel.B2 -> Res.string.level_b2
        LanguageLevel.C1 -> Res.string.level_c1
        LanguageLevel.C2 -> Res.string.level_c2
    }
)
