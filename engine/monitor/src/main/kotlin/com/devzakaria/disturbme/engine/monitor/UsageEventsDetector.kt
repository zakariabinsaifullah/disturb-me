package com.devzakaria.disturbme.engine.monitor

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import com.devzakaria.disturbme.core.common.apps.ForegroundApps
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * P6.2: which app is on screen, from usage events (needs Usage access, no Accessibility). Android delivers
 * these events with up to about a second of delay, so the cover can appear a moment after the app opens (P6.12).
 *
 * Events also arrive *late*: an event can become visible after we already asked for its time range. So each
 * poll looks back a little before the previous poll ([LATE_SLACK_MS]) and takes the latest relevant
 * event, instead of reading only "new" ones (which silently lost late events). Reading from there, not a whole
 * 2-minute window, keeps the once-a-second query small.
 */
@Singleton
class UsageEventsDetector @Inject constructor(@param:ApplicationContext context: Context) : ForegroundApps {
    private val usage = context.getSystemService(UsageStatsManager::class.java)
    private val _current = MutableStateFlow<String?>(null)
    override val current: StateFlow<String?> = _current.asStateFlow()

    private var firstPoll = true
    private var lastPollEnd = 0L

    /** Updates [current] from recent events. Usage events use wall-clock time. */
    fun poll(): String? {
        val end = System.currentTimeMillis()
        val begin = if (firstPoll) {
            end - FIRST_LOOKBACK_MS
        } else {
            maxOf(end - LOOKBACK_MS, lastPollEnd - LATE_SLACK_MS)
        }
        firstPoll = false
        lastPollEnd = end
        latestForeground(begin, end)?.let { _current.value = it.packageName }
        // No event in the window: nothing changed, keep what we had.
        return _current.value
    }

    /** The latest event that tells us what's in front, as (package or null for "nothing", time). */
    private fun latestForeground(begin: Long, end: Long): Latest? {
        val events = runCatching { usage.queryEvents(begin, end) }.getOrNull() ?: return null
        val event = UsageEvents.Event()
        var latest: Latest? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            val found = when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> Latest(event.packageName, event.timeStamp)

                UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.KEYGUARD_SHOWN -> Latest(
                    null,
                    event.timeStamp,
                )

                else -> null
            }
            if (found != null && (latest == null || found.time >= latest.time)) latest = found
        }
        return latest
    }

    private data class Latest(val packageName: String?, val time: Long)

    /** Screen went off or monitoring stopped: we no longer know what's on screen. */
    fun clear() {
        _current.value = null
        firstPoll = true
        lastPollEnd = 0L
    }

    private companion object {
        const val FIRST_LOOKBACK_MS = 30 * 60_000L
        const val LOOKBACK_MS = 2 * 60_000L
        const val LATE_SLACK_MS = 15_000L
    }
}
