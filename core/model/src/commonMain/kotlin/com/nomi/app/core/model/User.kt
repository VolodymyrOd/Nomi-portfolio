package com.nomi.app.core.model

/**
 * User profile and preferences
 */
data class User(
    val id: String,
    val email: String,
    val avatarInitial: String,
    val streak: Int,
    val todayProgress: Int,
    val dailyTarget: Int,
    val totalWordsLearned: Int,
    val nativeLanguage: Language,
    val learningLanguage: Language,
    val level: LanguageLevel,
    val theme: AppTheme = AppTheme.System,
    val signInMethod: SignInMethod = SignInMethod.Google
)

/**
 * App theme setting
 */
enum class AppTheme {
    Light, Dark, System
}

/**
 * Authentication method
 */
enum class SignInMethod(val displayName: String) {
    Email("Email"),
    Google("Google"),
    Apple("Apple"),
    Guest("Guest")
}

/**
 * User statistics
 */
data class UserStats(
    val wordsLearned: Int,
    val streak: Int,
    val todayCards: Int,
    val todayTarget: Int,
    val weeklyReviews: List<Int> // 7 days of review counts
)
