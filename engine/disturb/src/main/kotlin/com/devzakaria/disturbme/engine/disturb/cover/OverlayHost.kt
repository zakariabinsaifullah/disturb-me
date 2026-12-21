package com.devzakaria.disturbme.engine.disturb.cover

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.view.WindowManager
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * P5.5: draws Compose content in a full-screen window above every app (TYPE_APPLICATION_OVERLAY). Call on the
 * main thread. The window takes focus so Back can't reach the app underneath; Home and the status bar still
 * work, and system windows (incoming call heads-up, the power menu) stay above it.
 */
@Singleton
class OverlayHost @Inject constructor(@param:ApplicationContext private val appContext: Context) {
    private val windowManager = appContext.getSystemService(WindowManager::class.java)
    private var view: ComposeView? = null
    private var owner: OverlayOwner? = null

    val isShowing: Boolean get() = view != null

    fun canShow(): Boolean = Settings.canDrawOverlays(appContext)

    fun show(content: @Composable () -> Unit): Boolean = when {
        view != null -> true
        !canShow() -> false
        else -> addWindow(content)
    }

    private fun addWindow(content: @Composable () -> Unit): Boolean {
        val context = localizedContext()
        val newOwner = OverlayOwner().also { it.start() }
        val composeView = ComposeView(context).apply {
            setViewTreeLifecycleOwner(newOwner)
            setViewTreeSavedStateRegistryOwner(newOwner)
            setViewTreeViewModelStoreOwner(newOwner)
            setContent(content)
        }
        return try {
            windowManager.addView(composeView, layoutParams())
            view = composeView
            owner = newOwner
            true
        } catch (_: RuntimeException) {
            // Permission revoked a moment ago, or the window manager refused: fall back to notifications.
            newOwner.stop()
            false
        }
    }

    /** Status and navigation bar heights in dp, read from the system (overlay windows may not get insets). */
    fun systemBarHeightsDp(): Pair<Float, Float> {
        val res = appContext.resources
        fun dimen(name: String): Float {
            @Suppress("DiscouragedApi") // the only way to read the bar heights outside an Activity window
            val id = res.getIdentifier(name, "dimen", "android")
            return if (id > 0) res.getDimension(id) / res.displayMetrics.density else 0f
        }
        return dimen("status_bar_height") to dimen("navigation_bar_height")
    }

    fun hide() {
        val v = view ?: return
        runCatching { windowManager.removeViewImmediate(v) }
        owner?.stop()
        view = null
        owner = null
    }

    private fun layoutParams() = WindowManager.LayoutParams(
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.MATCH_PARENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.START
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
    }

    /**
     * The application context ignores the per-app language below Android 13; apply it by hand. Safe with app
     * bundles because the app ships every language (bundle { language { enableSplit = false } }).
     */
    @SuppressLint("AppBundleLocaleChanges")
    private fun localizedContext(): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        if (locales.isEmpty) return appContext
        val config = Configuration(appContext.resources.configuration).apply {
            setLocales(android.os.LocaleList.forLanguageTags(locales.toLanguageTags()))
        }
        return appContext.createConfigurationContext(config)
    }
}

/** The lifecycle a Compose window needs when it isn't inside an Activity. */
private class OverlayOwner :
    LifecycleOwner,
    SavedStateRegistryOwner,
    ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val savedState = SavedStateRegistryController.create(this)
    override val viewModelStore = ViewModelStore()
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = savedState.savedStateRegistry

    fun start() {
        savedState.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun stop() {
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}
