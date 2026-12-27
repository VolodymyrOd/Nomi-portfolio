package com.nomi.app.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.nomi.app.core.model.AppTheme

/**
 * Nomi App Theme with Light and Dark mode support
 */

// CompositionLocal to track if we're in dark theme
val LocalIsDarkTheme = staticCompositionLocalOf { false }

// Light color scheme mapping Nomi colors to Material 3
private val NomiLightColorScheme = lightColorScheme(
    primary = NomiColors.AccentBlue,
    onPrimary = Color.White,
    primaryContainer = NomiColors.LightAccentBlueBg,
    onPrimaryContainer = NomiColors.AccentBlue,

    secondary = NomiColors.AccentOrange,
    onSecondary = Color.White,
    secondaryContainer = NomiColors.LightStreakBg,
    onSecondaryContainer = NomiColors.AccentOrange,

    tertiary = NomiColors.GradientStart,
    onTertiary = Color.White,
    tertiaryContainer = NomiColors.LightAccentBlueBg,
    onTertiaryContainer = NomiColors.GradientStart,

    error = NomiColors.Error,
    onError = Color.White,
    errorContainer = NomiColors.LightErrorBg,
    onErrorContainer = NomiColors.Error,

    background = NomiColors.LightBackground,
    onBackground = NomiColors.LightTextPrimary,

    surface = NomiColors.LightSurface,
    onSurface = NomiColors.LightTextPrimary,
    surfaceVariant = NomiColors.LightSurfaceVariant,
    onSurfaceVariant = NomiColors.LightTextSecondary,

    outline = NomiColors.LightCardBorder,
    outlineVariant = NomiColors.LightInputBorder,

    scrim = NomiColors.DialogOverlay
)

// Dark color scheme
private val NomiDarkColorScheme = darkColorScheme(
    primary = NomiColors.AccentBlueDark,
    onPrimary = Color.White,
    primaryContainer = NomiColors.DarkAccentBlueBg,
    onPrimaryContainer = NomiColors.AccentBlueDark,

    secondary = NomiColors.AccentOrange,
    onSecondary = Color.White,
    secondaryContainer = NomiColors.DarkStreakBg,
    onSecondaryContainer = NomiColors.AccentOrange,

    tertiary = NomiColors.GradientStart,
    onTertiary = Color.White,
    tertiaryContainer = NomiColors.DarkAccentBlueBg,
    onTertiaryContainer = NomiColors.GradientStart,

    error = NomiColors.Error,
    onError = Color.White,
    errorContainer = NomiColors.DarkErrorBg,
    onErrorContainer = NomiColors.Error,

    background = NomiColors.DarkBackground,
    onBackground = NomiColors.DarkTextPrimary,

    surface = NomiColors.DarkSurface,
    onSurface = NomiColors.DarkTextPrimary,
    surfaceVariant = NomiColors.DarkSurfaceVariant,
    onSurfaceVariant = NomiColors.DarkTextSecondary,

    outline = NomiColors.DarkCardBorder,
    outlineVariant = NomiColors.DarkInputBorder,

    scrim = NomiColors.DialogOverlay
)

/**
 * Extended Nomi theme colors for custom components
 */
data class NomiExtendedColors(
    val gradientStart: Color = NomiColors.GradientStart,
    val gradientEnd: Color = NomiColors.GradientEnd,
    val textTertiary: Color = NomiColors.LightTextTertiary,
    val textMuted: Color = NomiColors.LightTextMuted,
    val cardBorder: Color = NomiColors.LightCardBorder,
    val inputBorder: Color = NomiColors.LightInputBorder,
    val inputBorderFocused: Color = NomiColors.LightInputBorderFocused,
    val success: Color = NomiColors.Success,
    val successBg: Color = NomiColors.LightSuccessBg,
    val streakOrange: Color = NomiColors.StreakOrange,
    val streakBg: Color = NomiColors.LightStreakBg,
    val navActive: Color = NomiColors.LightNavActive,
    val navActiveBg: Color = NomiColors.LightNavActiveBg,
    val navInactive: Color = NomiColors.LightNavInactive,
    val ratingAgain: Color = NomiColors.RatingAgain,
    val ratingAgainBg: Color = NomiColors.LightRatingAgainBg,
    val ratingEasy: Color = NomiColors.RatingEasy,
    val ratingEasyBg: Color = NomiColors.LightRatingEasyBg,
    val masteryLearned: Color = NomiColors.MasteryLearned,
    val masteryLearning: Color = NomiColors.MasteryLearning,
    val masteryNew: Color = NomiColors.LightMasteryNew,
    val iconBgManual: Color = NomiColors.LightIconBgManual,
    val iconBgPhoto: Color = NomiColors.LightIconBgPhoto,
    val iconBgFile: Color = NomiColors.LightIconBgFile,
    val iconBgYouTube: Color = NomiColors.LightIconBgYouTube,
    val iconBgAI: Color = NomiColors.LightIconBgAI,
    val accentYellow: Color = NomiColors.AccentYellow,
    val accentYellowBg: Color = NomiColors.LightAccentYellowBg
) {
    // Primary gradient brush
    val primaryGradient: Brush
        get() = Brush.linearGradient(
            colors = listOf(gradientStart, gradientEnd)
        )

    // Diagonal gradient (135deg)
    val primaryGradientDiagonal: Brush
        get() = Brush.linearGradient(
            colors = listOf(gradientStart, gradientEnd),
            start = androidx.compose.ui.geometry.Offset(0f, 0f),
            end = androidx.compose.ui.geometry.Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
        )
}

val LocalNomiColors = staticCompositionLocalOf { NomiExtendedColors() }

/**
 * Create extended colors for light theme
 */
private fun lightExtendedColors() = NomiExtendedColors(
    textTertiary = NomiColors.LightTextTertiary,
    textMuted = NomiColors.LightTextMuted,
    cardBorder = NomiColors.LightCardBorder,
    inputBorder = NomiColors.LightInputBorder,
    inputBorderFocused = NomiColors.LightInputBorderFocused,
    successBg = NomiColors.LightSuccessBg,
    streakBg = NomiColors.LightStreakBg,
    navActive = NomiColors.LightNavActive,
    navActiveBg = NomiColors.LightNavActiveBg,
    navInactive = NomiColors.LightNavInactive,
    ratingAgainBg = NomiColors.LightRatingAgainBg,
    ratingEasyBg = NomiColors.LightRatingEasyBg,
    masteryNew = NomiColors.LightMasteryNew,
    iconBgManual = NomiColors.LightIconBgManual,
    iconBgPhoto = NomiColors.LightIconBgPhoto,
    iconBgFile = NomiColors.LightIconBgFile,
    iconBgYouTube = NomiColors.LightIconBgYouTube,
    iconBgAI = NomiColors.LightIconBgAI,
    accentYellowBg = NomiColors.LightAccentYellowBg
)

/**
 * Create extended colors for dark theme
 */
private fun darkExtendedColors() = NomiExtendedColors(
    textTertiary = NomiColors.DarkTextTertiary,
    textMuted = NomiColors.DarkTextMuted,
    cardBorder = NomiColors.DarkCardBorder,
    inputBorder = NomiColors.DarkInputBorder,
    inputBorderFocused = NomiColors.DarkInputBorderFocused,
    successBg = NomiColors.DarkSuccessBg,
    streakBg = NomiColors.DarkStreakBg,
    navActive = NomiColors.DarkNavActive,
    navActiveBg = NomiColors.DarkNavActiveBg,
    navInactive = NomiColors.DarkNavInactive,
    ratingAgainBg = NomiColors.DarkRatingAgainBg,
    ratingEasyBg = NomiColors.DarkRatingEasyBg,
    masteryNew = NomiColors.DarkMasteryNew,
    iconBgManual = NomiColors.DarkIconBgManual,
    iconBgPhoto = NomiColors.DarkIconBgPhoto,
    iconBgFile = NomiColors.DarkIconBgFile,
    iconBgYouTube = NomiColors.DarkIconBgYouTube,
    iconBgAI = NomiColors.DarkIconBgAI,
    accentYellowBg = NomiColors.DarkAccentYellowBg
)

/**
 * Nomi theme. [theme] is the learner's stored choice; System follows the device.
 */
@Composable
fun NomiTheme(
    theme: AppTheme,
    content: @Composable () -> Unit
) {
    val systemDarkTheme = isSystemInDarkTheme()

    // Determine if dark mode based on theme setting
    val isDarkTheme = when (theme) {
        AppTheme.Light -> false
        AppTheme.Dark -> true
        AppTheme.System -> systemDarkTheme
    }

    val colorScheme = if (isDarkTheme) NomiDarkColorScheme else NomiLightColorScheme
    val extendedColors = if (isDarkTheme) darkExtendedColors() else lightExtendedColors()

    CompositionLocalProvider(
        LocalIsDarkTheme provides isDarkTheme,
        LocalNomiColors provides extendedColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NomiTypography,
            content = content
        )
    }
}

/**
 * Access extended Nomi colors from any composable
 */
object NomiTheme {
    val colors: NomiExtendedColors
        @Composable
        get() = LocalNomiColors.current
}
