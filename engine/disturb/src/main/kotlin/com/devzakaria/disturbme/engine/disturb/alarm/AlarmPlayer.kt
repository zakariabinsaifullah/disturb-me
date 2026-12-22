package com.devzakaria.disturbme.engine.disturb.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.net.toUri
import com.devzakaria.disturbme.core.model.AlarmConfig
import com.devzakaria.disturbme.core.model.AlarmSound
import com.devzakaria.disturbme.core.model.AlarmTone
import com.devzakaria.disturbme.engine.disturb.R
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/**
 * Plays an Alarm: loops the chosen sound on the alarm stream (so it follows the phone's alarm volume and rings in
 * Do Not Disturb when alarms are allowed), grows from quiet to full over 30 seconds, and vibrates. If a sound
 * picked from the phone is gone, it falls back to the phone's alarm sound, then to a built-in tone.
 */
class AlarmPlayer @Inject constructor(@param:ApplicationContext private val context: Context) {
    private var player: MediaPlayer? = null
    private var focus: AudioFocusRequest? = null
    private var vibrating = false
    private val audio = context.getSystemService(AudioManager::class.java)
    private val vibrator: Vibrator? =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Vibrator::class.java)
        }

    val isPlaying: Boolean get() = player != null

    fun start(config: AlarmConfig, vibrate: Boolean = config.vibrate) {
        stop()
        player = candidates(config.sound).firstNotNullOfOrNull(::prepare)?.also { p ->
            val volume = if (config.rampUp) START_VOLUME else 1f
            p.setVolume(volume, volume)
            requestFocus()
            p.start()
        }
        if (vibrate) startVibration()
    }

    /** Called every second with how long it has rung: grows the volume while ramping. */
    fun onTick(ringingMillis: Long, config: AlarmConfig) {
        if (!config.rampUp) return
        val fraction = (ringingMillis / (AlarmConfig.RAMP_SECONDS * MILLIS)).toFloat().coerceIn(0f, 1f)
        val volume = START_VOLUME + (1f - START_VOLUME) * fraction
        player?.setVolume(volume, volume)
    }

    /** Silences sound and vibration for a moment (a phone call) without losing the place in the ramp. */
    fun setMuted(muted: Boolean, config: AlarmConfig) {
        val p = player
        if (muted) {
            if (p?.isPlaying == true) p.pause()
            stopVibration()
        } else {
            if (p != null && !p.isPlaying) p.start()
            if (config.vibrate && !vibrating) startVibration()
        }
    }

    fun stop() {
        player?.runCatching {
            stop()
            release()
        }
        player = null
        focus?.let(audio::abandonAudioFocusRequest)
        focus = null
        stopVibration()
    }

    /** In a call (or ringing for one), the alarm must not talk over it. */
    fun inCall(): Boolean = audio.mode == AudioManager.MODE_IN_CALL ||
        audio.mode == AudioManager.MODE_IN_COMMUNICATION ||
        audio.mode == AudioManager.MODE_RINGTONE

    private fun candidates(sound: AlarmSound): List<Uri> = buildList {
        if (sound is AlarmSound.Device) add(sound.uri.toUri())
        if (sound is AlarmSound.Device) RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)?.let(::add)
        add(rawUri((sound as? AlarmSound.BuiltIn)?.tone ?: AlarmTone.DAWN))
        add(rawUri(AlarmTone.DAWN))
    }

    private fun rawUri(tone: AlarmTone): Uri = "android.resource://${context.packageName}/${tone.rawRes}".toUri()

    private fun prepare(uri: Uri): MediaPlayer? {
        val p = MediaPlayer()
        return try {
            p.setAudioAttributes(ALARM_ATTRIBUTES)
            p.setDataSource(context, uri)
            p.isLooping = true
            p.prepare()
            p
        } catch (_: Exception) {
            // Missing file, no permission to read it, unsupported format: try the next sound.
            p.release()
            null
        }
    }

    private fun requestFocus() {
        focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
            .setAudioAttributes(ALARM_ATTRIBUTES)
            .build()
            .also(audio::requestAudioFocus)
    }

    private fun startVibration() {
        val v = vibrator?.takeIf { it.hasVibrator() } ?: return
        val effect = VibrationEffect.createWaveform(VIBRATION, 0)
        // Alarm usage, so it still vibrates in Do Not Disturb when alarms are allowed.
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            v.vibrate(effect, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        } else {
            @Suppress("DEPRECATION")
            v.vibrate(effect, ALARM_ATTRIBUTES)
        }
        vibrating = true
    }

    private fun stopVibration() {
        if (vibrating) vibrator?.cancel()
        vibrating = false
    }

    private companion object {
        const val START_VOLUME = 0.15f
        const val MILLIS = 1000.0

        val ALARM_ATTRIBUTES: AudioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        /** Wait, buzz, pause, buzz: repeats from the start. */
        val VIBRATION = longArrayOf(0, 600, 400, 600, 1400)
    }
}

/** The raw resource for each built-in tone. */
val AlarmTone.rawRes: Int
    get() = when (this) {
        AlarmTone.DAWN -> R.raw.tone_dawn
        AlarmTone.BELL -> R.raw.tone_bell
        AlarmTone.CHIME -> R.raw.tone_chime
    }
