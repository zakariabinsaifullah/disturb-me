package com.devzakaria.disturbme.feature.rules.editor

import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.AlarmConfig
import com.devzakaria.disturbme.core.model.AlarmSound
import com.devzakaria.disturbme.core.model.CoverLook
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EscalationChoice
import com.devzakaria.disturbme.core.model.StarterRules
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.TriggerKind
import com.devzakaria.disturbme.core.model.Waqt
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RuleDraftTest {
    private val apps = listOf("com.facebook.katana", "com.google.android.youtube")

    @Test
    fun starterRulesSurviveARoundTrip() {
        listOf(
            StarterRules.prayer("5 waqt Salah"),
            StarterRules.lessSocial("Less social", apps),
            StarterRules.focus("Study", apps),
        ).forEach { rule ->
            assertThat(RuleDraft.from(rule).toRule()).isEqualTo(rule)
        }
    }

    @Test
    fun newPrayerRuleRemindsBeforeAndCoversAtTheTime() {
        val rule = RuleDraft.new(TriggerKind.PRAYER, "Salah").copy(waqts = setOf(Waqt.FAJR, Waqt.ISHA)).toRule()
        assertThat((rule.trigger as Trigger.Prayer).waqts).containsExactly(Waqt.FAJR, Waqt.ISHA)
        assertThat(rule.steps).containsExactly(
            DisturbStep(DisturbType.NOTIFICATION, -10),
            DisturbStep(DisturbType.COVER_SCREEN),
        ).inOrder()
        assertThat(rule.strictness).isEqualTo(Strictness.NORMAL)
    }

    @Test
    fun newAppLimitStartsEasyWithADarkLimitCover() {
        val rule = RuleDraft.new(TriggerKind.APP_LIMIT, "Less YouTube")
            .copy(packages = apps, continuousMinutes = 30, dailyMinutes = 60).toRule()
        val t = rule.trigger as Trigger.AppLimit
        assertThat(t.continuousLimitMinutes).isEqualTo(30)
        assertThat(t.dailyLimitMinutes).isEqualTo(60)
        assertThat(rule.strictness).isEqualTo(Strictness.EASY)
        assertThat(rule.cover.look).isEqualTo(CoverLook.DARK)
    }

    @Test
    fun problemsListWhatIsMissing() {
        val draft = RuleDraft.new(TriggerKind.APP_LIMIT, " ")
            .copy(continuousMinutes = null, notify = false, cover = false, days = ActiveDays.NONE)
        assertThat(draft.problems).containsExactly(
            DraftProblem.NO_APPS,
            DraftProblem.NO_LIMIT,
            DraftProblem.NO_DISTURB,
            DraftProblem.NO_DAYS,
            DraftProblem.NO_NAME,
        ).inOrder()
        assertThat(RuleDraft.new(TriggerKind.PRAYER, "Salah").isValid).isTrue()
    }

    @Test
    fun escalationIsDroppedWhenTheRuleCovers() {
        val draft = RuleDraft.new(TriggerKind.PRAYER, "Salah").copy(escalation = EscalationChoice.THEN_COVER)
        assertThat(draft.toRule().escalation).isEmpty()
        assertThat(draft.copy(cover = false).toRule().escalation).isEqualTo(EscalationChoice.THEN_COVER.steps)
    }

    @Test
    fun editingKeepsWhatTheEditorDoesNotShow() {
        val original = StarterRules.focus("Study", apps)
        val edited = RuleDraft.from(
            original,
        ).copy(name = "Deep work", startMinute = 9 * 60, endMinute = 12 * 60).toRule()
        assertThat(edited.cover.message).isEqualTo(original.cover.message)
        assertThat(edited.id).isEqualTo(original.id)
        assertThat((edited.trigger as Trigger.Schedule).window.startMinute).isEqualTo(540)
    }

    @Test
    fun appLimitWithoutCoverNotifiesAtTheLimitAndWarnsBefore() {
        val rule = RuleDraft.new(TriggerKind.APP_LIMIT, "YouTube").copy(packages = apps, cover = false).toRule()
        assertThat(rule.steps).containsExactly(DisturbStep(DisturbType.NOTIFICATION, 0))
        assertThat((rule.trigger as Trigger.AppLimit).warningMinutes).isEqualTo(Trigger.DEFAULT_WARNING_MINUTES)
        val quiet = RuleDraft.from(rule).copy(notify = false, cover = true).toRule()
        assertThat((quiet.trigger as Trigger.AppLimit).warningMinutes).isEmpty()
    }

    @Test
    fun fajrWakeUpOnlyRingsAnAlarmAtFajr() {
        val rule = RuleDraft.fajrWakeUp("Fajr wake-up").toRule()
        assertThat((rule.trigger as Trigger.Prayer).waqts).containsExactly(Waqt.FAJR)
        assertThat(rule.steps).containsExactly(DisturbStep(DisturbType.ALARM, 0, Waqt.FAJR))
        assertThat(rule.strictness).isEqualTo(Strictness.NORMAL)
        assertThat(rule.escalation).isEmpty()
    }

    @Test
    fun alarmRingsOnlyForChosenPrayersThatAreInTheRule() {
        val rule = RuleDraft.new(TriggerKind.PRAYER, "Salah").copy(
            waqts = setOf(Waqt.FAJR, Waqt.ASR),
            alarm = true,
            alarmWaqts = setOf(Waqt.FAJR, Waqt.ISHA),
            alarmBeforeMinutes = 20,
        ).toRule()
        assertThat(rule.steps.filter { it.type == DisturbType.ALARM })
            .containsExactly(DisturbStep(DisturbType.ALARM, -20, Waqt.FAJR))
    }

    @Test
    fun alarmWithNoRingingPrayerIsAProblem() {
        val draft = RuleDraft.new(TriggerKind.PRAYER, "Salah").copy(
            waqts = setOf(Waqt.ASR),
            alarm = true,
            alarmWaqts = setOf(Waqt.FAJR),
        )
        assertThat(draft.problems).containsExactly(DraftProblem.NO_ALARM_PRAYERS)
    }

    @Test
    fun anAlarmAloneIsEnoughToDisturb() {
        val draft = RuleDraft.fajrWakeUp("Fajr")
        assertThat(draft.notify || draft.cover).isFalse()
        assertThat(draft.isValid).isTrue()
    }

    @Test
    fun focusAlarmRingsWhenTheWindowStartsAndAppLimitsNeverRing() {
        val focus = RuleDraft.new(TriggerKind.SCHEDULE, "Study").copy(alarm = true).toRule()
        assertThat(focus.steps).contains(DisturbStep(DisturbType.ALARM))
        val limit = RuleDraft.new(TriggerKind.APP_LIMIT, "Less").copy(packages = apps, alarm = true)
        assertThat(limit.canAlarm).isFalse()
        assertThat(limit.toRule().disturbTypes).doesNotContain(DisturbType.ALARM)
    }

    @Test
    fun alarmSettingsSurviveARoundTrip() {
        val rule = RuleDraft.fajrWakeUp("Fajr").copy(
            alarmBeforeMinutes = 10,
            alarmConfig = AlarmConfig(AlarmSound.Device("content://media/1", "Morning"), rampUp = false),
        ).toRule()
        val draft = RuleDraft.from(rule)
        assertThat(draft.alarm).isTrue()
        assertThat(draft.alarmWaqts).containsExactly(Waqt.FAJR)
        assertThat(draft.alarmBeforeMinutes).isEqualTo(10)
        assertThat(draft.toRule()).isEqualTo(rule)
    }

    @Test
    fun escalatingToAnAlarmShowsItsSoundSettings() {
        val draft = RuleDraft.new(TriggerKind.PRAYER, "Salah").copy(
            cover = false,
            escalation = EscalationChoice.THEN_ALARM_THEN_COVER,
        )
        assertThat(draft.rings).isTrue()
        assertThat(draft.toRule().escalation.first().type).isEqualTo(DisturbType.ALARM)
    }

    @Test
    fun timerBubbleSurvivesARoundTrip() {
        val rule = RuleDraft.new(TriggerKind.APP_LIMIT, "Less").copy(packages = apps, showTimer = true).toRule()
        assertThat((rule.trigger as Trigger.AppLimit).showTimer).isTrue()
        assertThat(RuleDraft.from(rule).showTimer).isTrue()
        assertThat(RuleDraft.from(rule).toRule()).isEqualTo(rule)
    }

    @Test
    fun pomodoroNeedsTheCoverAndSurvivesARoundTrip() {
        val focus = RuleDraft.new(TriggerKind.SCHEDULE, "Study").copy(pomodoro = true).toRule()
        assertThat((focus.trigger as Trigger.Schedule).pomodoro).isTrue()
        assertThat(RuleDraft.from(focus).toRule()).isEqualTo(focus)
        val noCover = RuleDraft.new(TriggerKind.SCHEDULE, "Study").copy(pomodoro = true, cover = false).toRule()
        assertThat((noCover.trigger as Trigger.Schedule).pomodoro).isFalse()
    }
}
