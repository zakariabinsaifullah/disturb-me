package com.devzakaria.disturbme.core.ui

import android.content.res.Resources
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.DigitPreference

/**
 * The app's language, using Android's per-app language setting: it survives restarts, shows in the system's
 * "App languages" page on Android 13+, and switches without restarting the app.
 *
 * P10.4: the digit choice rides along as a Unicode "nu" extension (bn-u-nu-latn, en-u-nu-beng), so every
 * number Android formats in a string ("%d মিনিট") follows it, not only the times we format ourselves.
 */
object LanguageController {
    fun apply(language: AppLanguage, digits: DigitPreference = DigitPreference.AUTO) {
        val tag =
            localeTag(language, digits, systemLanguage = {
                Resources.getSystem().configuration.locales[0].toLanguageTag()
            })
        val locales = tag?.let(LocaleListCompat::forLanguageTags) ?: LocaleListCompat.getEmptyLocaleList()
        AppCompatDelegate.setApplicationLocales(locales)
    }

    fun current(): AppLanguage {
        val tag = AppCompatDelegate.getApplicationLocales()[0]?.language ?: return AppLanguage.SYSTEM
        return AppLanguage.entries.firstOrNull { it.tag == tag } ?: AppLanguage.SYSTEM
    }

    /**
     * The locale tag for a language and digit choice; null means "follow the phone". Following the phone's
     * language with a fixed digit style needs the phone's tag spelled out, plus the extension.
     */
    fun localeTag(language: AppLanguage, digits: DigitPreference, systemLanguage: () -> String): String? {
        val numbers = when (digits) {
            DigitPreference.AUTO -> null
            DigitPreference.LATIN -> "latn"
            DigitPreference.BANGLA -> "beng"
        }
        val base = language.tag ?: if (numbers != null) systemLanguage().substringBefore("-u-") else return null
        return if (numbers == null) base else "$base-u-nu-$numbers"
    }
}
