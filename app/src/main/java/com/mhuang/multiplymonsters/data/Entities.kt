package com.mhuang.multiplymonsters.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.mhuang.multiplymonsters.domain.FactProgress
import com.mhuang.multiplymonsters.domain.GhostRun

@Entity(tableName = "fact_progress")
data class FactProgressEntity(
    @PrimaryKey val factId: Int,
    val level: Int,
    val attempts: Int,
    val correct: Int,
    val totalResponseMs: Long,
    val lastSeenAt: Long,
    val nextDueAt: Long,
    val lastLevelUpDay: Long,
)

fun FactProgressEntity.toDomain(): FactProgress = FactProgress(
    factId = factId,
    level = level,
    attempts = attempts,
    correct = correct,
    totalResponseMs = totalResponseMs,
    lastSeenAt = lastSeenAt,
    nextDueAt = nextDueAt,
    lastLevelUpDay = lastLevelUpDay,
)

fun FactProgress.toEntity(): FactProgressEntity = FactProgressEntity(
    factId = factId,
    level = level,
    attempts = attempts,
    correct = correct,
    totalResponseMs = totalResponseMs,
    lastSeenAt = lastSeenAt,
    nextDueAt = nextDueAt,
    lastLevelUpDay = lastLevelUpDay,
)

@Entity(tableName = "ghost_runs")
data class GhostRunEntity(
    @PrimaryKey val trackKey: String,
    val totalMs: Long,
    /** Cumulative split times in ms, comma separated. */
    val splits: String,
    val wrongCount: Int,
    val achievedAt: Long,
)

fun GhostRunEntity.toDomain(): GhostRun = GhostRun(
    trackKey = trackKey,
    totalMs = totalMs,
    splitsMs = splits.split(",").mapNotNull { it.trim().toLongOrNull() },
    wrongCount = wrongCount,
    achievedAt = achievedAt,
)

fun GhostRun.toEntity(): GhostRunEntity = GhostRunEntity(
    trackKey = trackKey,
    totalMs = totalMs,
    splits = splitsMs.joinToString(","),
    wrongCount = wrongCount,
    achievedAt = achievedAt,
)

@Entity(tableName = "race_attempts")
data class RaceAttemptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackKey: String,
    val totalMs: Long,
    val wrongCount: Int,
    val finishedAt: Long,
)
