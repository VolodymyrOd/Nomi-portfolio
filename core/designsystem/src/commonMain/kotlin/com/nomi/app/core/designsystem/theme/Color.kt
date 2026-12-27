package com.nomi.app.core.designsystem.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Nomi App Color Palette
 * Supports both Light ("Cool Porcelain") and Dark themes
 */
object NomiColors {
    // ==================== Light Theme Colors ====================

    // Light Backgrounds
    val LightBackground = Color(0xFFF3F5FA)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceVariant = Color(0xFFEDF1F8)
    val LightCardBorder = Color(0xFFE4E9F2)
    val LightInputBorder = Color(0xFFD8DEEA)
    val LightInputBorderFocused = Color(0xFF4D7DFF)

    // Light Text Colors
    val LightTextPrimary = Color(0xFF1B2233)
    val LightTextSecondary = Color(0xFF8A93A8)
    val LightTextTertiary = Color(0xFFB3BBCC)
    val LightTextMuted = Color(0xFF5D6780)

    // Light Accent Backgrounds
    val LightAccentBlueBg = Color(0xFFEAF0FE)
    val LightAccentYellowBg = Color(0xFFFDF3D9)
    val LightSuccessBg = Color(0xFFDEF5EA)
    val LightErrorBg = Color(0xFFFCEEEB)
    val LightStreakBg = Color(0xFFFBE6AF)

    // Light Navigation
    val LightNavActive = Color(0xFF3D63D9)
    val LightNavActiveBg = Color(0xFFEAF0FE)
    val LightNavInactive = Color(0xFF1B2233)
    val LightNavBorder = Color(0xFFE4E9F2)

    // Light Rating Backgrounds
    val LightRatingAgainBg = Color(0xFFFBDBD4)
    val LightRatingEasyBg = Color(0xFFDEF5EA)

    // Light Mastery New
    val LightMasteryNew = Color(0xFFD8DEEA)

    // Light Icon Backgrounds
    val LightIconBgManual = Color(0xFFE7ECF4)
    val LightIconBgPhoto = Color(0xFFDEF5EA)
    val LightIconBgText = Color(0xFFFDF3D9)
    val LightIconBgFile = Color(0xFFEDE7FE)
    val LightIconBgYouTube = Color(0xFFFCE6E1)
    val LightIconBgUrl = Color(0xFFDDF1F7)
    val LightIconBgAI = Color(0xFFEAF0FE)

    // ==================== Dark Theme Colors ====================

    // Dark Backgrounds
    val DarkBackground = Color(0xFF0A0A0F)
    val DarkSurface = Color(0xFF161820)
    val DarkSurfaceVariant = Color(0xFF1E2028)
    val DarkCardBorder = Color(0xFF2A2D38)
    val DarkInputBorder = Color(0xFF3A3E4A)
    val DarkInputBorderFocused = Color(0xFF5B8FFF)

    // Dark Text Colors
    val DarkTextPrimary = Color(0xFFFFFFFF)
    val DarkTextSecondary = Color(0xFF8A93A8)
    val DarkTextTertiary = Color(0xFF5D6780)
    val DarkTextMuted = Color(0xFF6B7280)

    // Dark Accent Backgrounds
    val DarkAccentBlueBg = Color(0xFF1A2540)
    val DarkAccentYellowBg = Color(0xFF332A1A)
    val DarkSuccessBg = Color(0xFF0F2A1F)
    val DarkErrorBg = Color(0xFF2A1510)
    val DarkStreakBg = Color(0xFF332A1A)

    // Dark Navigation
    val DarkNavActive = Color(0xFF5B8FFF)
    val DarkNavActiveBg = Color(0xFF1A2540)
    val DarkNavInactive = Color(0xFF8A93A8)
    val DarkNavBorder = Color(0xFF2A2D38)

    // Dark Rating Backgrounds
    val DarkRatingAgainBg = Color(0xFF3D2020)
    val DarkRatingEasyBg = Color(0xFF0F2A1F)

    // Dark Mastery New
    val DarkMasteryNew = Color(0xFF3A3E4A)

    // Dark Icon Backgrounds
    val DarkIconBgManual = Color(0xFF1E2028)
    val DarkIconBgPhoto = Color(0xFF0F2A1F)
    val DarkIconBgText = Color(0xFF2A2410)
    val DarkIconBgFile = Color(0xFF201A30)
    val DarkIconBgYouTube = Color(0xFF2A1510)
    val DarkIconBgUrl = Color(0xFF0E2730)
    val DarkIconBgAI = Color(0xFF1A2540)

    // ==================== Shared Colors (same in both themes) ====================

    // Primary Gradient Colors
    val GradientStart = Color(0xFF4D7DFF)
    val GradientEnd = Color(0xFF39D2C0)

    // Accent Colors
    val AccentBlue = Color(0xFF3D63D9)
    val AccentBlueDark = Color(0xFF5B8FFF)
    val AccentOrange = Color(0xFFE8940A)
    val AccentYellow = Color(0xFFFFC83D)

    // Semantic Colors
    val Success = Color(0xFF199B62)
    val Error = Color(0xFFE8654A)
    val ErrorBorder = Color(0xFFF4C8BE)

    // Streak Colors
    val StreakOrange = Color(0xFFE8940A)
    val StreakBorder = Color(0xFFF2D89A)

    // Study Card Rating
    val RatingAgain = Color(0xFFE8654A)
    val RatingGood = Color(0xFFFFFFFF)
    val RatingEasy = Color(0xFF199B62)

    // Mastery Progress
    val MasteryLearned = Color(0xFF199B62)
    val MasteryLearning = Color(0xFFFFC83D)

    // Shadows (for reference, actual shadows use graphicsLayer)
    val ShadowColor = Color(0x241E2D50)
    val GradientShadow = Color(0x594D7DFF)

    // Overlay
    val DialogOverlay = Color(0x241E2D50)

    // ==================== Theme-aware Color Accessors ====================

    val Background: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkBackground else LightBackground

    val Surface: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkSurface else LightSurface

    val SurfaceVariant: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkSurfaceVariant else LightSurfaceVariant

    val CardBorder: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkCardBorder else LightCardBorder

    val InputBorder: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkInputBorder else LightInputBorder

    val InputBorderFocused: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkInputBorderFocused else LightInputBorderFocused

    val TextPrimary: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkTextPrimary else LightTextPrimary

    val TextSecondary: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkTextSecondary else LightTextSecondary

    val TextTertiary: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkTextTertiary else LightTextTertiary

    val TextMuted: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkTextMuted else LightTextMuted

    val AccentBlueBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkAccentBlueBg else LightAccentBlueBg

    val AccentYellowBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkAccentYellowBg else LightAccentYellowBg

    val SuccessBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkSuccessBg else LightSuccessBg

    val ErrorBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkErrorBg else LightErrorBg

    val StreakBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkStreakBg else LightStreakBg

    val NavActive: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkNavActive else LightNavActive

    val NavActiveBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkNavActiveBg else LightNavActiveBg

    val NavInactive: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkNavInactive else LightNavInactive

    val NavBorder: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkNavBorder else LightNavBorder

    val RatingAgainBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkRatingAgainBg else LightRatingAgainBg

    val RatingEasyBg: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkRatingEasyBg else LightRatingEasyBg

    val MasteryNew: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkMasteryNew else LightMasteryNew

    val IconBgManual: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkIconBgManual else LightIconBgManual

    val IconBgText: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkIconBgText else LightIconBgText

    val IconBgPhoto: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkIconBgPhoto else LightIconBgPhoto

    val IconBgFile: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkIconBgFile else LightIconBgFile

    val IconBgYouTube: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkIconBgYouTube else LightIconBgYouTube

    val IconBgUrl: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkIconBgUrl else LightIconBgUrl

    val IconBgAI: Color
        @Composable @ReadOnlyComposable
        get() = if (LocalIsDarkTheme.current) DarkIconBgAI else LightIconBgAI
}
