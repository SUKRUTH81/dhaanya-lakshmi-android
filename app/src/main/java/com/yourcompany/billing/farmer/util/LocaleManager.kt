package com.yourcompany.billing.farmer.util

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

object LocaleManager {
    fun applyStoredLocale(context: Context, preferences: AppPreferences = AppPreferences(context)) {
        applyLanguage(preferences.languageCode)
    }

    fun applyLanguage(languageCode: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(languageCode))
    }
}

