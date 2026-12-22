package com.devzakaria.disturbme.engine.disturb.cover

import android.content.Context
import androidx.core.content.edit
import com.devzakaria.disturbme.core.model.CoverEndAction
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.CoverMessage
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Waqt
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Keeps the active cover on disk (P5.7), so if Android kills the app mid-cover it comes back with the right time
 * left. SharedPreferences on purpose: it is read synchronously at start, before anything else is ready.
 */
@Singleton
class CoverSessionStore @Inject constructor(@param:ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("cover_session", Context.MODE_PRIVATE)

    fun save(s: CoverSession) = prefs.edit {
        putLong("ruleId", s.ruleId)
        putString("ruleName", s.ruleName)
        putString("key", s.occurrenceKey)
        putString("waqt", s.waqt?.name)
        putLong("startElapsed", s.startElapsed)
        putLong("startWall", s.startWall.toEpochMilli())
        putLong("duration", s.durationMillis)
        putString("message", encode(s.message))
        putString("look", s.look.name)
        putString("strictness", s.strictness.name)
        putBoolean("emergency", s.emergencyEnabled)
        putInt("unlock", s.emergencyUnlockMinutes)
        putString("endAction", s.endAction.name)
        putString("allowed", s.allowedPackages.joinToString(","))
        putString("scope", s.scopePackages.joinToString(","))
        putLong("pausedUntil", s.pausedUntilElapsed)
        putBoolean("checkIn", s.awaitingCheckIn)
        putBoolean("pomodoro", s.pomodoro)
    }

    fun load(): CoverSession? {
        if (!prefs.contains("ruleId")) return null
        return runCatching {
            CoverSession(
                ruleId = prefs.getLong("ruleId", 0),
                ruleName = prefs.getString("ruleName", "").orEmpty(),
                occurrenceKey = prefs.getString("key", "").orEmpty(),
                waqt = prefs.getString("waqt", null)?.let(Waqt::valueOf),
                startElapsed = prefs.getLong("startElapsed", 0),
                startWall = Instant.ofEpochMilli(prefs.getLong("startWall", 0)),
                durationMillis = prefs.getLong("duration", 0),
                message = decode(prefs.getString("message", null)),
                look = CoverLook.valueOf(prefs.getString("look", CoverLook.SKY.name)!!),
                strictness = Strictness.valueOf(prefs.getString("strictness", Strictness.NORMAL.name)!!),
                emergencyEnabled = prefs.getBoolean("emergency", true),
                emergencyUnlockMinutes = prefs.getInt("unlock", DEFAULT_UNLOCK),
                endAction = CoverEndAction.valueOf(prefs.getString("endAction", CoverEndAction.CLOSE.name)!!),
                allowedPackages = prefs.getString("allowed", "").orEmpty().split(',').filter { it.isNotBlank() },
                scopePackages = prefs.getString("scope", "").orEmpty().split(',').filter { it.isNotBlank() },
                pausedUntilElapsed = prefs.getLong("pausedUntil", 0),
                awaitingCheckIn = prefs.getBoolean("checkIn", false),
                pomodoro = prefs.getBoolean("pomodoro", false),
            )
        }.getOrNull() // a file from an older version that no longer parses: drop it rather than crash
    }

    fun clear() = prefs.edit { clear() }

    private fun encode(m: CoverMessage) = when (m) {
        is CoverMessage.BuiltIn -> "builtin:${m.id}"
        CoverMessage.RandomVerse -> "verse"
        is CoverMessage.Custom -> "custom:${m.text}"
    }

    private fun decode(text: String?): CoverMessage = when {
        text == null || text == "verse" -> CoverMessage.RandomVerse
        text.startsWith("builtin:") -> CoverMessage.BuiltIn(text.removePrefix("builtin:"))
        text.startsWith("custom:") -> CoverMessage.Custom(text.removePrefix("custom:"))
        else -> CoverMessage.RandomVerse
    }

    private companion object {
        const val DEFAULT_UNLOCK = 5
    }
}
