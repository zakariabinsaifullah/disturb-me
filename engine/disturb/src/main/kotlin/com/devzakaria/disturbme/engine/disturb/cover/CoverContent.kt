package com.devzakaria.disturbme.engine.disturb.cover

import android.content.Context
import android.content.pm.ApplicationInfo
import com.devzakaria.disturbme.core.model.BuiltInContent
import com.devzakaria.disturbme.core.model.CoverMessage
import com.devzakaria.disturbme.core.model.TriggerKind
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.absoluteValue

/**
 * Picks the words for a cover. Ayat are shown in release builds only once a qualified person has reviewed
 * them (P10.3); until then release builds fall back to a built-in message. Debug builds show the drafts.
 */
class CoverContent @Inject constructor(@param:ApplicationContext private val context: Context) {
    private val showUnreviewed: Boolean
        get() = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    fun textFor(message: CoverMessage, occurrenceKey: String, isPrayer: Boolean): CoverText? = when (message) {
        is CoverMessage.Custom -> CoverText.Custom(message.text)

        is CoverMessage.BuiltIn -> BuiltInContent.message(message.id)?.let { CoverText.BuiltIn(it) }

        CoverMessage.RandomVerse -> {
            val verses = BuiltInContent.verses.filter { it.reviewed || showUnreviewed }
            // The same verse for the whole of one cover, a different one next time.
            verses.getOrNull(occurrenceKey.hashCode().absoluteValue % verses.size.coerceAtLeast(1))?.let {
                CoverText.Ayah(it)
            }
                ?: fallback(isPrayer)
        }
    }

    private fun fallback(isPrayer: Boolean): CoverText? {
        val kind = if (isPrayer) TriggerKind.PRAYER else TriggerKind.SCHEDULE
        return BuiltInContent.messages.firstOrNull { it.kind == kind }?.let { CoverText.BuiltIn(it) }
    }
}
