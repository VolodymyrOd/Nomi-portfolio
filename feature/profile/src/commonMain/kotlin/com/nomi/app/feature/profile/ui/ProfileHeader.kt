package com.nomi.app.feature.profile.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.compose.LocalPlatformContext
import coil3.compose.SubcomposeAsyncImage
import coil3.compose.SubcomposeAsyncImageContent
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.nomi.app.core.auth.AuthUser
import com.nomi.app.core.designsystem.components.NomiPrimaryButton
import com.nomi.app.core.designsystem.theme.NomiColors
import com.nomi.app.core.model.SignInMethod
import com.nomi.app.core.ui.resources.localizedDisplayName
import com.nomi.app.resources.Res
import com.nomi.app.resources.button_sign_in
import com.nomi.app.resources.profile_guest_prompt
import com.nomi.app.resources.profile_signed_in_format
import com.nomi.app.resources.sign_in_method_guest
import org.jetbrains.compose.resources.stringResource

/**
 * Account header for a signed-in (non-anonymous) user: avatar, the user's display name
 * (falling back to email), the email as a secondary line, and the sign-in provider.
 */
@Composable
internal fun SignedInHeader(user: AuthUser) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        UserAvatar(user = user)

        Spacer(modifier = Modifier.height(14.dp))

        // Prefer the display name; fall back to the email when the provider gives no name.
        Text(
            text = user.displayName ?: user.email.orEmpty(),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = NomiColors.TextPrimary
        )

        // Show the email as a secondary line only when it isn't already the primary line.
        val email = user.email
        if (!user.displayName.isNullOrBlank() && !email.isNullOrBlank()) {
            Text(
                text = email,
                style = MaterialTheme.typography.bodyMedium,
                color = NomiColors.TextSecondary
            )
        }

        Text(
            text = stringResource(
                Res.string.profile_signed_in_format,
                user.signInMethod().localizedDisplayName()
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextSecondary
        )
    }
}

/**
 * Circular 90dp avatar. Loads the user's provider photo (e.g. Google account picture) when
 * present, and falls back to the gradient monogram — also shown while the image loads or if it
 * fails — so there is always something rendered.
 */
@Composable
internal fun UserAvatar(user: AuthUser) {
    val avatarModifier = Modifier
        .size(90.dp)
        .clip(CircleShape)

    val photoUrl = user.photoUrl
    if (photoUrl.isNullOrBlank()) {
        AvatarInitials(user = user, modifier = avatarModifier)
        return
    }

    SubcomposeAsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current)
            .data(photoUrl)
            .crossfade(true)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = avatarModifier,
        loading = { AvatarInitials(user = user, modifier = avatarModifier) },
        error = { AvatarInitials(user = user, modifier = avatarModifier) },
        success = { SubcomposeAsyncImageContent() }
    )
}

/** Gradient circle with the user's uppercase initial — the avatar fallback. */
@Composable
internal fun AvatarInitials(user: AuthUser, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            brush = Brush.linearGradient(
                colors = listOf(NomiColors.GradientStart, NomiColors.GradientEnd)
            )
        ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = user.avatarInitial(),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White
        )
    }
}

/**
 * Account header for a guest (anonymous or signed-out) session: a gradient guest avatar,
 * a "Guest" label with a prompt explaining the benefit of signing in, and a sign-in CTA.
 * Mirrors [SignedInHeader]'s avatar → name → subtitle layout so the guest state reads as
 * intentional rather than a loading skeleton.
 */
@Composable
internal fun GuestHeader(onSignInClick: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Gradient-tinted avatar with a person glyph, ringed to echo the signed-in avatar.
        Box(
            modifier = Modifier
                .size(90.dp)
                .clip(CircleShape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            NomiColors.GradientStart.copy(alpha = 0.20f),
                            NomiColors.GradientEnd.copy(alpha = 0.20f)
                        )
                    )
                )
                .border(
                    width = 1.dp,
                    color = NomiColors.GradientStart.copy(alpha = 0.25f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "👤",
                style = MaterialTheme.typography.displaySmall
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = stringResource(Res.string.sign_in_method_guest),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = NomiColors.TextPrimary
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(Res.string.profile_guest_prompt),
            style = MaterialTheme.typography.bodyMedium,
            color = NomiColors.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp)
        )

        Spacer(modifier = Modifier.height(20.dp))

        NomiPrimaryButton(
            text = stringResource(Res.string.button_sign_in),
            onClick = onSignInClick
        )
    }
}

internal fun AuthUser.avatarInitial(): String =
    (displayName ?: email)?.firstOrNull()?.uppercase() ?: "?"

/** Maps the Firebase provider id of the session to the displayable sign-in method. */
internal fun AuthUser.signInMethod(): SignInMethod = when {
    isAnonymous -> SignInMethod.Guest
    providerId == "google.com" -> SignInMethod.Google
    providerId == "apple.com" -> SignInMethod.Apple
    else -> SignInMethod.Email
}
