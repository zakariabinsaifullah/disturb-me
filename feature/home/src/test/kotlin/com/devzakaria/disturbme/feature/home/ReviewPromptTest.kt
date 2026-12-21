package com.devzakaria.disturbme.feature.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ReviewPromptTest {
    @Test
    fun asksOnceAfterASevenDayStreak() {
        assertThat(ReviewPrompt.shouldAsk(streak = 6, alreadyAsked = false)).isFalse()
        assertThat(ReviewPrompt.shouldAsk(streak = 7, alreadyAsked = false)).isTrue()
        assertThat(ReviewPrompt.shouldAsk(streak = 30, alreadyAsked = true)).isFalse()
    }
}
