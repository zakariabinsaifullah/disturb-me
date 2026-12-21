package com.devzakaria.disturbme.engine.rules

import com.devzakaria.disturbme.core.model.Waqt
import java.time.LocalDate

/**
 * Names one firing of a rule: "2026-12-20/ASR" for a prayer, "2026-12-20/schedule" for a schedule window.
 * Every step, snooze, escalation and log entry of that firing shares it.
 */
object OccurrenceKey {
    private const val SCHEDULE = "schedule"
    private const val PREVIEW = "preview"

    fun prayer(date: LocalDate, waqt: Waqt) = "$date/${waqt.name}"

    fun schedule(date: LocalDate) = "$date/$SCHEDULE"

    /** "Test this rule now" (P8.13): shows like a real firing but is never logged or counted. */
    fun preview(waqt: Waqt?) = "$PREVIEW/${waqt?.name ?: SCHEDULE}"

    fun isPreview(key: String) = key.startsWith("$PREVIEW/")

    fun date(key: String): LocalDate? = key.substringBefore('/').let { runCatching { LocalDate.parse(it) }.getOrNull() }

    /** The prayer of a prayer occurrence, null for other kinds. */
    fun waqt(key: String): Waqt? =
        key.substringAfter('/', "").let { name -> Waqt.entries.firstOrNull { it.name == name } }
}
