package com.devzakaria.disturbme.core.model

import com.google.common.truth.Truth.assertThat
import kotlinx.serialization.json.Json
import org.junit.Test

class AlarmConfigTest {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun rulesSavedBeforeAlarmsReadAsTheDefaults() {
        assertThat(json.decodeFromString(AlarmConfig.serializer(), "{}")).isEqualTo(AlarmConfig())
        assertThat(AlarmConfig().sound).isEqualTo(AlarmSound.BuiltIn(AlarmTone.DAWN))
        assertThat(AlarmConfig().rampUp).isTrue()
    }

    @Test
    fun soundsRoundTrip() {
        listOf(
            AlarmConfig(),
            AlarmConfig(AlarmSound.BuiltIn(AlarmTone.CHIME), rampUp = false, vibrate = false),
            AlarmConfig(AlarmSound.Device("content://media/internal/audio/media/12", "Morning")),
        ).forEach { config ->
            val text = json.encodeToString(AlarmConfig.serializer(), config)
            assertThat(json.decodeFromString(AlarmConfig.serializer(), text)).isEqualTo(config)
        }
    }
}
