package com.devzakaria.disturbme.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Everything about how a rule's Cover screen looks and how it can be left. */
@Serializable
data class CoverScreenConfig(
    val durationMinutes: Int = 10,
    val message: CoverMessage = CoverMessage.RandomVerse,
    val look: CoverLook = CoverLook.SKY,
    /** Apps usable while covered, besides Phone and SMS which always work. */
    val allowedPackages: List<String> = emptyList(),
    val emergencyEnabled: Boolean = true,
    /** How long an Emergency unlock lasts before the rule continues. */
    val emergencyUnlockMinutes: Int = 5,
    val endAction: CoverEndAction = CoverEndAction.CLOSE,
) {
    init {
        require(durationMinutes in 1..MAX_DURATION_MINUTES) { "Cover duration must be 1–$MAX_DURATION_MINUTES min" }
    }

    companion object {
        const val MAX_DURATION_MINUTES = 240
        val DURATION_PRESETS = listOf(5, 10, 15, 20, 30)
    }
}

@Serializable
sealed interface CoverMessage {
    /** One of the built-in Bangla/English messages (see BuiltInContent). */
    @Serializable
    @SerialName("built_in")
    data class BuiltIn(val id: String) : CoverMessage

    /** A random ayah from the reviewed list. */
    @Serializable
    @SerialName("random_verse")
    data object RandomVerse : CoverMessage

    /** The user's own words. */
    @Serializable
    @SerialName("custom")
    data class Custom(val text: String) : CoverMessage
}

@Serializable
enum class CoverLook {
    /** The gradient of the current prayer time. */
    SKY,
    DARK,
    LIGHT,
}

@Serializable
enum class CoverEndAction {
    CLOSE,

    /** Ask "Did you pray?" when the timer ends. */
    CHECK_IN,
}
