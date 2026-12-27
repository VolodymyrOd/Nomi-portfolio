package com.nomi.app.core.data.fixtures

import com.nomi.app.core.model.Language
import com.nomi.app.core.model.LanguageLevel
import com.nomi.app.core.model.SignInMethod
import com.nomi.app.core.model.User

/**
 * Sample fixtures used to seed the database in development builds and to back
 * screens whose real data source doesn't exist yet (user profile).
 */
object DevSeedData {

    val user = User(
        id = "user1",
        email = "app@nomi.com",
        avatarInitial = "N",
        streak = 14,
        todayProgress = 32,
        dailyTarget = 40,
        totalWordsLearned = 486,
        nativeLanguage = Language.Ukrainian,
        learningLanguage = Language.English,
        level = LanguageLevel.B1,
        signInMethod = SignInMethod.Google
    )
}
