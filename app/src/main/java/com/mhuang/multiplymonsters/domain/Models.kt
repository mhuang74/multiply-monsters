package com.mhuang.multiplymonsters.domain

/** Growth stage of a creature, derived from its fact mastery level (0-5). */
enum class Stage { EGG, BABY, TEEN, ADULT }

/**
 * Mastery record for one ordered fact (a x b). Pure Kotlin so the learning
 * engine can be unit-tested without Android.
 */
data class FactProgress(
    val factId: Int,
    val level: Int = 0,
    val attempts: Int = 0,
    val correct: Int = 0,
    val totalResponseMs: Long = 0,
    val lastSeenAt: Long = 0,
    val nextDueAt: Long = 0,
    val lastLevelUpDay: Long = Long.MIN_VALUE,
) {
    val isNew: Boolean get() = attempts == 0

    /** A fact is due when it was seen and its review interval has elapsed. */
    fun isDue(now: Long): Boolean = when {
        attempts == 0 -> false
        level == 0 -> true
        else -> now >= nextDueAt
    }

    fun accuracy(): Float = if (attempts == 0) 0f else correct.toFloat() / attempts

    val stage: Stage get() = Mastery.stage(level)
}

/** Runtime view of one of the 55 creatures, combining both fact orders. */
data class CreatureStatus(
    val creature: Catalog.Creature,
    val level: Int,
    val stage: Stage,
    val hungry: Boolean,
    val discovered: Boolean,
)

/**
 * Links a fact to a known neighbor fact by adding or removing one row of dots.
 * Example: fact 7x4, known neighbor 7x3 = 21 -> 3 rows of 7, add one row -> 28.
 * The array is drawn as [baseRows] rows of [cols] dots for the neighbor; the
 * target fact has (baseRows + 1) rows when [adding], otherwise (baseRows - 1).
 */
data class NeighborHint(
    val factId: Int,
    val factA: Int,
    val factB: Int,
    val factAnswer: Int,
    val neighborFactId: Int,
    val neighborA: Int,
    val neighborB: Int,
    val neighborAnswer: Int,
    val baseRows: Int,
    val cols: Int,
    val adding: Boolean,
) {
    val targetRows: Int get() = if (adding) baseRows + 1 else baseRows - 1
}

object Mastery {
    const val MAX_LEVEL = 5
    const val DAY_MS = 24L * 60L * 60L * 1000L

    /** Review interval in days for levels 1-5. Level 0 is never "scheduled". */
    val reviewIntervalDays = listOf(0, 1, 2, 4, 7, 14)

    fun stage(level: Int): Stage = when (level.coerceIn(0, MAX_LEVEL)) {
        0 -> Stage.EGG
        1, 2 -> Stage.BABY
        3, 4 -> Stage.TEEN
        else -> Stage.ADULT
    }

    fun intervalMs(level: Int): Long = reviewIntervalDays[level.coerceIn(0, MAX_LEVEL)] * DAY_MS

    fun epochDay(now: Long, zone: java.time.ZoneId): Long =
        java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate().toEpochDay()
}
