package com.mhuang.multiplymonsters.domain

import kotlin.random.Random

/** A fixed set of 10 race questions. Its key identifies the ghost to race. */
data class RaceTrack(val key: String, val questionIds: List<Int>)

/** Best (or most recent) run on a track, with cumulative splits in ms. */
data class GhostRun(
    val trackKey: String,
    val totalMs: Long,
    val splitsMs: List<Long>,
    val wrongCount: Int,
    val achievedAt: Long,
)

enum class RacePhase { ASK, CORRECT_BRIEF, DONE }

data class RaceState(
    val track: RaceTrack,
    val phase: RacePhase = RacePhase.ASK,
    val index: Int = 0,
    val total: Int = 10,
    val splits: List<Long> = emptyList(),
    val wrongCount: Int = 0,
    val wrongTick: Int = 0,
    val startedAt: Long = 0,
    val questionStartedAt: Long = 0,
    val totalMs: Long = 0,
    val ghost: GhostRun? = null,
    val beatGhost: Boolean? = null,
    val newBest: Boolean = false,
    val ghostSaved: Boolean = false,
    val previousAttemptMs: Long? = null,
    val improvementMs: Long? = null,
    val finishedAt: Long = 0,
    val tick: Int = 0,
)

object RaceRules {
    const val UNLOCK_FACTS = 10
    const val QUESTION_COUNT = 10

    fun level3Count(progress: Map<Int, FactProgress>): Int =
        progress.values.count { it.level >= 3 }

    fun isUnlocked(progress: Map<Int, FactProgress>): Boolean =
        level3Count(progress) >= UNLOCK_FACTS

    fun knownFactIds(progress: Map<Int, FactProgress>): List<Int> =
        Catalog.facts.filter { (progress[it.id]?.level ?: 0) >= 3 }.map { it.id }

    /**
     * The track uses ALL facts at level 3+. The key fingerprints that pool, so
     * every newly learned level-3 fact creates a fresh track (and a fresh ghost
     * to set). The 10 questions are a deterministic shuffle of the pool.
     */
    fun trackFor(progress: Map<Int, FactProgress>): RaceTrack? {
        val ids = knownFactIds(progress)
        if (ids.size < UNLOCK_FACTS) return null
        val key = "v1:" + ids.joinToString(",")
        val shuffled = ids.toMutableList()
        shuffled.shuffle(Random(key.hashCode().toLong()))
        return RaceTrack(key, shuffled.take(QUESTION_COUNT))
    }
}

/**
 * Pure state machine for one Ghost Race.
 * - 10 questions, number pad only.
 * - Wrong answers must be corrected (the question stays until correct).
 * - Splits are cumulative times from race start; they are replayed as the ghost.
 * - Races never touch mastery.
 */
class RaceEngine(
    private val track: RaceTrack,
    private val ghost: GhostRun?,
    private val previousAttemptMs: Long?,
    private val clock: () -> Long,
) {
    private var started = false

    var state: RaceState = RaceState(track = track, ghost = ghost, previousAttemptMs = previousAttemptMs)
        private set

    fun start(): RaceState {
        if (!started) {
            started = true
            val now = clock()
            state = state.copy(startedAt = now, questionStartedAt = now)
        }
        return state
    }

    fun currentFact(): Catalog.Fact = Catalog.fact(state.track.questionIds[state.index])

    fun answer(value: Int): RaceState {
        if (!started || state.phase != RacePhase.ASK) return state
        val fact = currentFact()
        val now = clock()
        return if (value == fact.answer) {
            val cumulative = (now - state.startedAt).coerceAtLeast(0)
            val newSplits = state.splits + cumulative
            if (state.index >= state.total - 1) {
                finish(newSplits, now)
            } else {
                state = state.copy(
                    phase = RacePhase.CORRECT_BRIEF,
                    splits = newSplits,
                    tick = state.tick + 1,
                )
            }
            state
        } else {
            state = state.copy(wrongCount = state.wrongCount + 1, wrongTick = state.wrongTick + 1)
            state
        }
    }

    /** Called after the brief correct-answer feedback. */
    fun advance(): RaceState {
        if (!started || state.phase != RacePhase.CORRECT_BRIEF) return state
        state = state.copy(
            index = state.index + 1,
            phase = RacePhase.ASK,
            questionStartedAt = clock(),
            tick = state.tick + 1,
        )
        return state
    }

    private fun finish(splits: List<Long>, now: Long) {
        val total = splits.last()
        val g = state.ghost
        val beat = if (g != null) total < g.totalMs else null
        val newBest = g == null || total < g.totalMs
        val improvement = state.previousAttemptMs?.let { it - total }
        state = state.copy(
            phase = RacePhase.DONE,
            splits = splits,
            totalMs = total,
            finishedAt = now,
            beatGhost = beat,
            newBest = newBest,
            ghostSaved = g == null,
            improvementMs = improvement,
            tick = state.tick + 1,
        )
    }

    /** Ghost position (0..1) after [elapsedMs] of race time, interpolated over splits. */
    fun ghostFraction(elapsedMs: Long): Float {
        val splits = state.ghost?.splitsMs ?: return 0f
        if (splits.isEmpty()) return 0f
        if (elapsedMs >= splits.last()) return 1f
        if (elapsedMs <= 0) return 0f
        var segStart = 0L
        for (i in splits.indices) {
            val segEnd = splits[i]
            if (elapsedMs < segEnd) {
                val span = (segEnd - segStart).coerceAtLeast(1)
                val within = ((elapsedMs - segStart).toFloat() / span).coerceIn(0f, 1f)
                return (i + within) / splits.size
            }
            segStart = segEnd
        }
        return 1f
    }

    /** Runner position (0..1) for the child, including live progress in the current question. */
    fun childFraction(now: Long): Float {
        if (state.phase == RacePhase.DONE) return 1f
        if (!started) return 0f
        val ghostSegments = state.ghost?.splitsMs
        val expectedSegment = when {
            ghostSegments != null && state.index < ghostSegments.size -> {
                val prev = if (state.index == 0) 0L else ghostSegments[state.index - 1]
                (ghostSegments[state.index] - prev).coerceAtLeast(500)
            }
            else -> 2500L
        }
        val elapsedInQuestion = (now - state.questionStartedAt).coerceAtLeast(0)
        val partial = (elapsedInQuestion.toFloat() / expectedSegment).coerceIn(0f, 0.95f)
        return ((state.index + partial) / state.total).coerceIn(0f, 1f)
    }
}
