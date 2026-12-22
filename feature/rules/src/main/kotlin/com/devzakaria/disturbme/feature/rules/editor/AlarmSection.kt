package com.devzakaria.disturbme.feature.rules.editor

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.devzakaria.disturbme.core.designsystem.component.DmChip
import com.devzakaria.disturbme.core.model.AlarmSound
import com.devzakaria.disturbme.core.model.AlarmTone
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.ui.labelRes
import com.devzakaria.disturbme.engine.disturb.alarm.rawRes
import com.devzakaria.disturbme.feature.rules.R
import kotlinx.coroutines.delay

/**
 * The Alarm part of "How it disturbs" (P12.1–P12.3): which prayers ring and when, the sound, and how it rings.
 * Tapping a tone plays a few seconds of it on the alarm volume, so the user hears what they'll wake up to.
 */
@Composable
internal fun AlarmSection(draft: RuleDraft, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    val body = if (draft.kind ==
        TriggerKind.PRAYER
    ) {
        R.string.editor_alarm_body_prayer
    } else {
        R.string.editor_alarm_body_focus
    }
    SwitchRow(R.string.editor_alarm, body, draft.alarm) { on -> onChange { it.copy(alarm = on) } }
    if (!draft.alarm) return
    if (draft.kind == TriggerKind.PRAYER) {
        Labeled(R.string.editor_alarm_ring_for) {
            Chips {
                draft.waqts.sorted().forEach { w ->
                    DmChip(stringResource(w.labelRes), w in draft.alarmWaqts, {
                        onChange {
                            it.copy(alarmWaqts = if (w in it.alarmWaqts) it.alarmWaqts - w else it.alarmWaqts + w)
                        }
                    })
                }
            }
        }
        Labeled(R.string.editor_alarm_ring_at) {
            Options(ALARM_BEFORE, draft.alarmBeforeMinutes, zeroLabel = R.string.editor_at_time) { m ->
                onChange { it.copy(alarmBeforeMinutes = m ?: 0) }
            }
        }
    }
    AlarmSoundOptions(draft, onChange)
}

/** The sound and how it rings. Also shown when only the escalation rings ("Alarm 2 min later, then cover"). */
@Composable
internal fun AlarmSoundOptions(draft: RuleDraft, onChange: ((RuleDraft) -> RuleDraft) -> Unit) {
    val context = LocalContext.current
    val preview = rememberTonePreview()
    val config = draft.alarmConfig
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.pickedUri()
        if (result.resultCode == Activity.RESULT_OK && uri != null) {
            val sound = AlarmSound.Device(uri.toString(), soundTitle(context, uri))
            onChange { it.copy(alarmConfig = it.alarmConfig.copy(sound = sound)) }
        }
    }
    Labeled(R.string.editor_alarm_sound) {
        Chips {
            AlarmTone.entries.forEach { tone ->
                DmChip(stringResource(tone.labelRes), config.sound == AlarmSound.BuiltIn(tone), {
                    onChange { it.copy(alarmConfig = it.alarmConfig.copy(sound = AlarmSound.BuiltIn(tone))) }
                    preview.play("android.resource://${context.packageName}/${tone.rawRes}".toUri())
                })
            }
            val device = config.sound as? AlarmSound.Device
            DmChip(device?.title ?: stringResource(R.string.editor_alarm_phone_sound), device != null, {
                preview.stop()
                picker.launch(pickerIntent(device?.uri?.let(Uri::parse)))
            })
        }
    }
    SwitchRow(R.string.editor_alarm_ramp, R.string.editor_alarm_ramp_body, config.rampUp) { on ->
        onChange { it.copy(alarmConfig = it.alarmConfig.copy(rampUp = on)) }
    }
    SwitchRow(R.string.editor_alarm_vibrate, R.string.editor_alarm_vibrate_body, config.vibrate) { on ->
        onChange { it.copy(alarmConfig = it.alarmConfig.copy(vibrate = on)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Chips(content: @Composable () -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        content()
    }
}

/** Plays a few seconds of a sound on the alarm stream; stops when the screen goes away. */
private class TonePreview(private val context: Context) {
    var playing by mutableStateOf<Uri?>(null)
        private set
    private var player: MediaPlayer? = null

    fun play(uri: Uri) {
        stop()
        player = runCatching {
            MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                setDataSource(context, uri)
                prepare()
                start()
            }
        }.getOrNull()
        playing = uri.takeIf { player != null }
    }

    fun stop() {
        player?.runCatching {
            stop()
            release()
        }
        player = null
        playing = null
    }
}

@Composable
private fun rememberTonePreview(): TonePreview {
    val context = LocalContext.current
    val preview = remember { TonePreview(context.applicationContext) }
    DisposableEffect(preview) { onDispose { preview.stop() } }
    LaunchedEffect(preview.playing) {
        if (preview.playing != null) {
            delay(PREVIEW_MS)
            preview.stop()
        }
    }
    return preview
}

private fun pickerIntent(current: Uri?): Intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM)
    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
    .putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
    .putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, current)

private fun Intent.pickedUri(): Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
    getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
} else {
    @Suppress("DEPRECATION")
    getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
}

private fun soundTitle(context: Context, uri: Uri): String =
    runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }.getOrNull()
        ?: context.getString(R.string.editor_alarm_phone_sound)

@get:StringRes
internal val AlarmTone.labelRes: Int
    get() = when (this) {
        AlarmTone.DAWN -> R.string.tone_dawn
        AlarmTone.BELL -> R.string.tone_bell
        AlarmTone.CHIME -> R.string.tone_chime
    }

private val ALARM_BEFORE = listOf(0, 10, 20, 30)
private const val PREVIEW_MS = 4_000L
