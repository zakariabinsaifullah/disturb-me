package com.devzakaria.disturbme.engine.disturb.focus

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.devzakaria.disturbme.core.common.ApplicationScope
import com.devzakaria.disturbme.engine.disturb.R
import com.devzakaria.disturbme.engine.disturb.cover.CoverActivity
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * P12.12: the Quick Settings tile "Focus now". Tap: 30 minutes of focus start (the panel closes as the cover
 * appears). While it runs the tile shows On, and a tap brings the cover back to the front.
 * Without "Display over other apps" it opens the app instead.
 */
@AndroidEntryPoint
class FocusTileService : TileService() {
    @Inject lateinit var focusNow: FocusNow

    @Inject @ApplicationScope
    lateinit var scope: CoroutineScope

    override fun onStartListening() = refresh()

    override fun onClick() {
        // Already focusing: show the cover (it can't be switched off from here; that's what Emergency is for).
        if (focusNow.isRunning) return collapseTo(Intent(this, CoverActivity::class.java))
        if (!Settings.canDrawOverlays(this)) return openApp()
        scope.launch {
            val started = focusNow.start()
            withContext(Dispatchers.Main) {
                if (started) {
                    refresh()
                    // Close the Quick Settings panel by opening the cover's own screen; it closes itself when the
                    // focus ends, which leaves the user where they were.
                    collapseTo(Intent(this@FocusTileService, CoverActivity::class.java))
                } else {
                    openApp()
                }
            }
        }
    }

    private fun refresh() {
        val tile = qsTile ?: return
        val on = focusNow.isRunning
        tile.state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        // The manifest label is read in the phone's language; this one follows the app's.
        tile.label = getString(R.string.tile_focus)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = getString(if (on) R.string.tile_focus_on else R.string.tile_focus_length)
        }
        tile.updateTile()
    }

    private fun openApp() {
        packageManager.getLaunchIntentForPackage(packageName)?.let(::collapseTo)
    }

    private fun collapseTo(intent: Intent) {
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE))
        } else {
            collapseAndOpen(intent)
        }
    }

    /** Below Android 14 the Intent form is the only one there is (only the newer form exists from 14). */
    @SuppressLint("StartActivityAndCollapseDeprecated")
    @Suppress("DEPRECATION")
    private fun collapseAndOpen(intent: Intent) = startActivityAndCollapse(intent)
}
