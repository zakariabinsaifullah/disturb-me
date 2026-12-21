package com.devzakaria.disturbme.core.ui

import com.devzakaria.disturbme.core.model.AppLanguage
import com.devzakaria.disturbme.core.model.DigitPreference
import com.google.common.truth.Truth.assertThat
import java.util.Locale
import org.junit.Test

class LanguageControllerTest {
    private fun tag(language: AppLanguage, digits: DigitPreference) =
        LanguageController.localeTag(language, digits) { "en-GB" }

    @Test
    fun digitChoiceBecomesANumbersExtension() {
        assertThat(tag(AppLanguage.BANGLA, DigitPreference.AUTO)).isEqualTo("bn")
        assertThat(tag(AppLanguage.BANGLA, DigitPreference.LATIN)).isEqualTo("bn-u-nu-latn")
        assertThat(tag(AppLanguage.ENGLISH, DigitPreference.BANGLA)).isEqualTo("en-u-nu-beng")
        assertThat(tag(AppLanguage.SYSTEM, DigitPreference.AUTO)).isNull()
        assertThat(tag(AppLanguage.SYSTEM, DigitPreference.BANGLA)).isEqualTo("en-GB-u-nu-beng")
    }

    @Test
    fun formattedNumbersFollowTheExtension() {
        assertThat(String.format(Locale.forLanguageTag("bn-u-nu-latn"), "%d মিনিট", 25)).isEqualTo("25 মিনিট")
        assertThat(String.format(Locale.forLanguageTag("en-u-nu-beng"), "%d min", 25)).isEqualTo("২৫ min")
        assertThat(String.format(Locale.forLanguageTag("bn"), "%d মিনিট", 25)).isEqualTo("২৫ মিনিট")
    }
}
