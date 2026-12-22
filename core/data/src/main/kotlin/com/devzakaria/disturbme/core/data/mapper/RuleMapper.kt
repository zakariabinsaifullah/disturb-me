package com.devzakaria.disturbme.core.data.mapper

import com.devzakaria.disturbme.core.database.entity.DisturbStepEntity
import com.devzakaria.disturbme.core.database.entity.RuleEntity
import com.devzakaria.disturbme.core.database.entity.RuleWithSteps
import com.devzakaria.disturbme.core.model.ActiveDays
import com.devzakaria.disturbme.core.model.ActiveHours
import com.devzakaria.disturbme.core.model.AlarmConfig
import com.devzakaria.disturbme.core.model.CoverScreenConfig
import com.devzakaria.disturbme.core.model.DisturbStep
import com.devzakaria.disturbme.core.model.DisturbType
import com.devzakaria.disturbme.core.model.EscalationStep
import com.devzakaria.disturbme.core.model.Rule
import com.devzakaria.disturbme.core.model.Strictness
import com.devzakaria.disturbme.core.model.Trigger
import com.devzakaria.disturbme.core.model.Waqt
import com.devzakaria.disturbme.core.model.kind
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** Lenient so fields added in later versions don't break older stored rules (missing fields use defaults). */
internal val RuleJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
}

private val escalationSerializer = ListSerializer(EscalationStep.serializer())

internal fun RuleWithSteps.toModel(): Rule = Rule(
    id = rule.id,
    name = rule.name,
    trigger = RuleJson.decodeFromString(Trigger.serializer(), rule.triggerJson),
    steps = steps.sortedBy { it.position }.map {
        DisturbStep(
            type = DisturbType.valueOf(it.type),
            offsetMinutes = it.offsetMinutes,
            waqt = it.waqt?.let(Waqt::valueOf),
        )
    },
    strictness = Strictness.valueOf(rule.strictness),
    activeDays = ActiveDays(rule.activeDaysMask),
    activeHours = if (rule.activeStartMinute != null && rule.activeEndMinute != null) {
        ActiveHours(rule.activeStartMinute!!, rule.activeEndMinute!!)
    } else {
        null
    },
    enabled = rule.enabled,
    cover = RuleJson.decodeFromString(CoverScreenConfig.serializer(), rule.coverJson),
    escalation = RuleJson.decodeFromString(escalationSerializer, rule.escalationJson),
    alarm = RuleJson.decodeFromString(AlarmConfig.serializer(), rule.alarmJson),
    pausedUntil = rule.pausedUntil,
    createdAt = rule.createdAt,
)

internal fun Rule.toEntity(): RuleEntity = RuleEntity(
    id = id,
    name = name.trim(),
    triggerKind = trigger.kind.name,
    triggerJson = RuleJson.encodeToString(Trigger.serializer(), trigger),
    strictness = strictness.name,
    activeDaysMask = activeDays.mask,
    activeStartMinute = activeHours?.startMinute,
    activeEndMinute = activeHours?.endMinute,
    enabled = enabled,
    coverJson = RuleJson.encodeToString(CoverScreenConfig.serializer(), cover),
    escalationJson = RuleJson.encodeToString(escalationSerializer, escalation),
    alarmJson = RuleJson.encodeToString(AlarmConfig.serializer(), alarm),
    pausedUntil = pausedUntil,
    createdAt = createdAt,
)

internal fun Rule.stepEntities(): List<DisturbStepEntity> = steps.mapIndexed { index, step ->
    DisturbStepEntity(
        ruleId = id,
        position = index,
        type = step.type.name,
        offsetMinutes = step.offsetMinutes,
        waqt = step.waqt?.name,
    )
}
