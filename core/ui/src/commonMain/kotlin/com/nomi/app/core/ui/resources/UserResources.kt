package com.nomi.app.core.ui.resources

import androidx.compose.runtime.Composable
import com.nomi.app.core.model.SignInMethod
import com.nomi.app.resources.Res
import com.nomi.app.resources.sign_in_method_apple
import com.nomi.app.resources.sign_in_method_email
import com.nomi.app.resources.sign_in_method_google
import com.nomi.app.resources.sign_in_method_guest
import org.jetbrains.compose.resources.stringResource

@Composable
fun SignInMethod.localizedDisplayName(): String = stringResource(
    when (this) {
        SignInMethod.Email -> Res.string.sign_in_method_email
        SignInMethod.Google -> Res.string.sign_in_method_google
        SignInMethod.Apple -> Res.string.sign_in_method_apple
        SignInMethod.Guest -> Res.string.sign_in_method_guest
    }
)
