package com.devzakaria.disturbme.feature.home

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.edit
import com.google.android.play.core.ktx.launchReview
import com.google.android.play.core.ktx.requestReview
import com.google.android.play.core.review.ReviewManagerFactory

/**
 * P11.12: ask for a Play review once, after a good moment: the first time all five prayers were on time for
 * [STREAK_DAYS] days in a row. Google decides whether the dialog actually shows; if Play isn't available,
 * nothing happens. Uses the Play Store app on the phone; Disturb Me itself still has no internet access.
 */
internal object ReviewPrompt {
    const val STREAK_DAYS = 7

    fun shouldAsk(streak: Int, alreadyAsked: Boolean): Boolean = streak >= STREAK_DAYS && !alreadyAsked
}

@Composable
internal fun ReviewPromptEffect(streak: Int) {
    val context = LocalContext.current
    LaunchedEffect(streak) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val activity = context.findActivity() ?: return@LaunchedEffect
        if (!ReviewPrompt.shouldAsk(streak, prefs.getBoolean(KEY_ASKED, false))) return@LaunchedEffect
        prefs.edit { putBoolean(KEY_ASKED, true) }
        runCatching {
            val manager = ReviewManagerFactory.create(context)
            manager.launchReview(activity, manager.requestReview())
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private const val PREFS = "review_prompt"
private const val KEY_ASKED = "asked"
