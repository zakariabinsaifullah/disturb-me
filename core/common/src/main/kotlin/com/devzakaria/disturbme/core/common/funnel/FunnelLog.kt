package com.devzakaria.disturbme.core.common.funnel

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log
import com.devzakaria.disturbme.core.common.Dispatcher
import com.devzakaria.disturbme.core.common.DmDispatcher
import com.devzakaria.disturbme.core.model.time.DmClock
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Local-only onboarding funnel (P3.14): which step people reach and how long they stay, to find drop-off
 * while testing. Written to a small file in the app's private storage and Logcat; never sent anywhere.
 *
 * Debug builds only: release builds record nothing (the Privacy page promises no analytics), and R8 strips
 * the Logcat call from them as well.
 */
@Singleton
class FunnelLog @Inject constructor(
    @param:ApplicationContext context: Context,
    @param:Dispatcher(DmDispatcher.IO) private val io: CoroutineDispatcher,
    private val clock: DmClock,
) {
    private val enabled = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    private val file = File(context.filesDir, "funnel.log")
    private val mutex = Mutex()

    suspend fun event(name: String, detail: String = "") {
        if (enabled) record(name, detail)
    }

    private suspend fun record(name: String, detail: String) = withContext(io) {
        val line = "${clock.now()} $name${if (detail.isNotEmpty()) " $detail" else ""}"
        Log.d(TAG, line)
        mutex.withLock {
            val kept = if (file.exists()) file.readLines().takeLast(MAX_LINES - 1) else emptyList()
            file.writeText((kept + line).joinToString("\n", postfix = "\n"))
        }
    }

    suspend fun read(): List<String> = withContext(io) { if (file.exists()) file.readLines() else emptyList() }

    private companion object {
        const val TAG = "DM-Funnel"
        const val MAX_LINES = 300
    }
}
