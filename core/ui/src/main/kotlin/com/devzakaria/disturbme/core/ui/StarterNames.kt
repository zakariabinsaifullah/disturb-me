package com.devzakaria.disturbme.core.ui

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.LocaleList

/**
 * The starter rules are named in the language chosen at onboarding ("5 waqt Salah" / "৫ ওয়াক্ত নামাজ"). When
 * the user switches language, rules still carrying a starter name in either language follow along; a name the
 * user typed themselves is never touched.
 */
object StarterNames {
    private val IDS = listOf(R.string.starter_prayer_name, R.string.starter_social_name, R.string.starter_focus_name)
    private val LANGUAGES = listOf("en", "bn")

    /** Old name → new name for every starter name, from any supported language into [toTag] (null = phone's). */
    fun renames(context: Context, toTag: String?): Map<String, String> {
        val target = localized(context, toTag ?: Resources.getSystem().configuration.locales[0].toLanguageTag())
        return LANGUAGES.map { localized(context, it) }
            .flatMap { source -> IDS.map { id -> source.getString(id) to target.getString(id) } }
            .filter { (from, to) -> from != to }
            .toMap()
    }

    private fun localized(context: Context, tag: String): Context = context.createConfigurationContext(
        Configuration(context.resources.configuration).apply { setLocales(LocaleList.forLanguageTags(tag)) },
    )
}
