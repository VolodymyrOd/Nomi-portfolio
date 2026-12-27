package com.nomi.app.feature.onboarding.ui.signIn

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nomi.app.core.designsystem.components.BackButton
import com.nomi.app.core.designsystem.components.InputLimits
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.components.NomiTextField
import com.nomi.app.core.designsystem.theme.LocalIsDarkTheme
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.designsystem.theme.NomiPreview
import com.nomi.app.core.ui.effects.ObserveEffects
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_create_account
import com.nomi.app.resources.button_sign_in
import com.nomi.app.resources.common_or
import com.nomi.app.resources.field_email_label
import com.nomi.app.resources.field_email_placeholder
import com.nomi.app.resources.field_password_label
import com.nomi.app.resources.ic_apple_logo
import com.nomi.app.resources.nomi_logo
import com.nomi.app.resources.signin_button_loading
import com.nomi.app.resources.signin_continue_with_apple
import com.nomi.app.resources.signin_continue_with_google
import com.nomi.app.resources.signin_footer_have_account
import com.nomi.app.resources.signin_footer_new_here
import com.nomi.app.resources.signin_forgot_password
import com.nomi.app.resources.signin_skip_guest
import com.nomi.app.resources.signin_subtitle
import com.nomi.app.resources.welcome_title
import org.jetbrains.compose.resources.stringResource
import org.jetbrains.compose.resources.vectorResource

/**
 * Sign in screen
 */
@Composable
fun SignInRoute(
    viewModel: SignInViewModel,
    onNavigateBack: () -> Unit,
    onSignInSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveEffects(viewModel.effects) { effect ->
        when (effect) {
            SignInEffect.SignedIn -> onSignInSuccess()
        }
    }
    SignInScreen(
        state = state,
        onAction = viewModel::onAction,
        onNavigateBack = onNavigateBack,
        modifier = modifier
    )
}

@Composable
fun SignInScreen(
    state: SignInUiState,
    onAction: (SignInAction) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var isSignUp by remember { mutableStateOf(false) }

    val isLoading = state.isLoading
    val errorMessage = state.errorMessage

    val isValid = email.isNotBlank() && password.length >= 6

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp)
    ) {
        // Back button
        Row(
            modifier = Modifier.padding(top = 8.dp, bottom = 26.dp)
        ) {
            BackButton(onClick = onNavigateBack)
        }

        // Logo
        Icon(
            imageVector = vectorResource(Res.drawable.nomi_logo),
            contentDescription = "Logo",
            tint = Color.Unspecified,
            modifier = Modifier.size(56.dp)
        )

        Spacer(modifier = Modifier.height(22.dp))

        // Title
        Text(
            text = stringResource(Res.string.welcome_title),
            style = MaterialTheme.typography.displayMedium.copy(
                brush = Brush.linearGradient(
                    colors = listOf(NomiColors.TextPrimary, NomiColors.AccentBlue)
                )
            )
        )

        Text(
            text = stringResource(Res.string.signin_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextSecondary,
            modifier = Modifier.padding(top = 6.dp)
        )

        Spacer(modifier = Modifier.height(28.dp))

        // Email input
        NomiTextField(
            value = email,
            onValueChange = { email = it },
            label = stringResource(Res.string.field_email_label),
            placeholder = stringResource(Res.string.field_email_placeholder),
            height = 52.dp,
            maxLength = InputLimits.EMAIL_MAX_LENGTH
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Password input
        Column {
            NomiTextField(
                value = password,
                onValueChange = { password = it },
                label = stringResource(Res.string.field_password_label),
                placeholder = "••••••••",
                height = 52.dp,
                maxLength = InputLimits.PASSWORD_MAX_LENGTH
            )
            Text(
                text = stringResource(Res.string.signin_forgot_password),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = NomiColors.AccentBlue,
                modifier = Modifier
                    .align(Alignment.End)
                    .padding(top = 8.dp)
                    .clickable { }
            )
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = errorMessage.orEmpty(),
                style = MaterialTheme.typography.labelMedium,
                color = NomiColors.Error
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Sign in button
        NomiPrimaryButton(
            text = when {
                isLoading -> stringResource(Res.string.signin_button_loading)
                isSignUp -> stringResource(Res.string.button_create_account)
                else -> stringResource(Res.string.button_sign_in)
            },
            onClick = {
                onAction(SignInAction.EmailSubmitted(email, password, isSignUp = isSignUp))
            },
            enabled = isValid && !isLoading
        )

        Spacer(modifier = Modifier.height(20.dp))

        // Divider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(NomiColors.CardBorder)
            )
            Text(
                text = stringResource(Res.string.common_or),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = NomiColors.TextTertiary,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(NomiColors.CardBorder)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Sign in with Apple. App Store guideline 4.8 requires a login option that can hide the
        // user's email wherever a third-party login is offered, and it has to be presented as an
        // equal alternative — hence the same shape and size as the Google button below, with
        // Apple's own black/white treatment per their Human Interface Guidelines.
        if (state.isAppleSignInAvailable) {
            val appleInteractionSource = remember { MutableInteractionSource() }
            val isDark = LocalIsDarkTheme.current
            val appleBackground = if (isDark) Color.White else Color.Black
            val appleContent = if (isDark) Color.Black else Color.White
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(appleBackground)
                    .clickable(
                        interactionSource = appleInteractionSource,
                        indication = null,
                        enabled = !isLoading,
                        onClick = { onAction(SignInAction.AppleClicked) }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = vectorResource(Res.drawable.ic_apple_logo),
                        contentDescription = null,
                        tint = appleContent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = stringResource(Res.string.signin_continue_with_apple),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = appleContent
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }

        // Google sign in button
        val interactionSource = remember { MutableInteractionSource() }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(NomiColors.SurfaceVariant)
                .border(1.dp, NomiColors.InputBorder, RoundedCornerShape(16.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = !isLoading,
                    onClick = { onAction(SignInAction.GoogleClicked) }
                ),
            contentAlignment = Alignment.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Google logo placeholder
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.sweepGradient(
                                colors = listOf(
                                    Color(0xFF4285F4),
                                    Color(0xFF34A853),
                                    Color(0xFFFBBC05),
                                    Color(0xFFEA4335),
                                    Color(0xFF4285F4)
                                )
                            )
                        )
                )
                Text(
                    text = stringResource(Res.string.signin_continue_with_google),
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.TextPrimary
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Footer
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row {
                Text(
                    text = if (isSignUp) stringResource(Res.string.signin_footer_have_account) else stringResource(Res.string.signin_footer_new_here),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = NomiColors.TextSecondary
                )
                Text(
                    text = if (isSignUp) stringResource(Res.string.button_sign_in) else stringResource(Res.string.button_create_account),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = NomiColors.AccentBlue,
                    modifier = Modifier.clickable { isSignUp = !isSignUp }
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(Res.string.signin_skip_guest),
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Bold,
                    textDecoration = TextDecoration.Underline
                ),
                color = NomiColors.TextTertiary,
                modifier = Modifier.clickable(enabled = !isLoading) {
                    onAction(SignInAction.SkipClicked)
                }
            )
        }
    }
}

@Preview
@Composable
private fun SignInScreenLightPreview() {
    NomiPreview {
        SignInScreen(
            state = SignInUiState(isAppleSignInAvailable = true),
            onAction = {},
            onNavigateBack = {}
        )
    }
}

@Preview
@Composable
private fun SignInScreenDarkPreview() {
    NomiPreview(darkTheme = true) {
        SignInScreen(
            state = SignInUiState(isAppleSignInAvailable = true),
            onAction = {},
            onNavigateBack = {}
        )
    }
}
