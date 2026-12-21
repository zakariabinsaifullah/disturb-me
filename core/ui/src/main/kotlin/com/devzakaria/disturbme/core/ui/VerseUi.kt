package com.devzakaria.disturbme.core.ui

import android.content.Context
import android.content.pm.ApplicationInfo
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.devzakaria.disturbme.core.i18n.DigitStyle
import com.devzakaria.disturbme.core.i18n.withDigits
import com.devzakaria.disturbme.core.model.BuiltInContent
import com.devzakaria.disturbme.core.model.Verse

/**
 * Religious content gate (P10.3): release builds show only verses a qualified reviewer has approved
 * ([Verse.reviewed]); debug builds show drafts so they can be checked in the app.
 */
object VerseReview {
    fun showsUnreviewed(context: Context): Boolean =
        context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    fun visibleVerses(context: Context): List<Verse> =
        BuiltInContent.verses.filter { it.reviewed || showsUnreviewed(context) }
}

/** "Ta-Ha 20:14", "সূরা আর-রাদ ১৩:২৮ (অংশ)": surah name, numbers in the user's digits, and "part" if partial. */
@Composable
fun verseReference(verse: Verse, bangla: Boolean = isBangla(), digits: DigitStyle = currentDigitStyle()): String {
    val surah = if (bangla) verse.surahNameBangla else verse.surahNameEnglish
    val numbers = "${verse.surah}:${verse.ayah}".withDigits(digits)
    val reference = "$surah $numbers"
    return if (verse.partial) stringResource(R.string.verse_partial, reference) else reference
}
