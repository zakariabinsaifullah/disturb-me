package com.devzakaria.disturbme.core.ui

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.devzakaria.disturbme.core.model.AppLanguage

/**
 * The app's language, using Android's per-app language setting: it survives restarts, shows in the system's
 * "App languages" page on Android 13+, and switches without restarting the app.
 */
object LanguageController {
    fun apply(language: AppLanguage) {
        val locales = language.tag?.let(LocaleListCompat::forLanguageTags) ?: LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun current(): AppLanguage {
        val tag = AppCompatDelegate.getApplicationLocales()[0]?.language ?: return AppLanguage.SYSTEM
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.SYSTEM
    }
}
