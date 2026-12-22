package com.devzakaria.disturbme.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import java.time.Instant

/**
 * A rule. The trigger, cover settings and escalation are JSON (kotlinx.serialization) because their shape
 * differs per rule type; everything that is queried or sorted on is a real column.
 */
@Entity(tableName = "rules")
data class RuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** PRAYER, APP_LIMIT or SCHEDULE: lets queries filter without reading the JSON. */
    val triggerKind: String,
    val triggerJson: String,
    val strictness: String,
    val activeDaysMask: Int,
    val activeStartMinute: Int?,
    val activeEndMinute: Int?,
    val enabled: Boolean,
    val coverJson: String,
    val escalationJson: String,
    /** Alarm sound settings (v3). Rules saved before v3 read '{}', which means the defaults. */
    @ColumnInfo(defaultValue = "{}") val alarmJson: String = "{}",
    val pausedUntil: Instant?,
    val createdAt: Instant,
)

@Entity(
    tableName = "disturb_steps",
    foreignKeys = [
        ForeignKey(
            entity = RuleEntity::class,
            parentColumns = ["id"],
            childColumns = ["ruleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("ruleId")],
)
data class DisturbStepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ruleId: Long,
    /** Keeps the user's order. */
    val position: Int,
    val type: String,
    val offsetMinutes: Int,
    val waqt: String?,
)

data class RuleWithSteps(
    @Embedded val rule: RuleEntity,
    @Relation(parentColumn = "id", entityColumn = "ruleId")
    val steps: List<DisturbStepEntity>,
)
