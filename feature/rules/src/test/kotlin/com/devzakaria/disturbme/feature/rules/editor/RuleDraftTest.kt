package com.devzakaria.disturbme.feature.rules.editor

import com.devzakaria.disturbme.core.model.ActiveDays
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
}
