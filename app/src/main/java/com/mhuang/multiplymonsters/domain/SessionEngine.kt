package com.mhuang.multiplymonsters.domain

import java.time.ZoneId
import kotlin.random.Random

enum class AnswerMode { CHOICE, NUMPAD }

enum class SessionPhase {
    /** Waiting for the child's first answer to the current question. */
    ASK,

    /** The child missed; dot array is shown and they must enter the correct answer. */
    CORRECTING,

    /** Answer was correct; brief feedback before the next question. */
    CORRECT_BRIEF,

    /** Session finished on a correct answer. */
    DONE,
}

data class SessionState(
    val factId: Int = -1,
    val phase: SessionPhase = SessionPhase.ASK,
    val mode: AnswerMode = AnswerMode.CHOICE,
    val options: List<Int> = emptyList(),
    val scored: Int = 0,
    val target: Int = LearningEngine.SESSION_LENGTH,
    val misses: Int = 0,
    val retry: Boolean = false,
    val levelUps: Int = 0,
    val lastElapsedMs: Long = 0,
    val feedbackTick: Int = 0,
    val lastCorrect: Boolean? = null,
    val finished: Boolean = false,
    /** True while a brand-new fact is being introduced. */
    val introducing: Boolean = false,
    /** Known-neighbor row hint for introductions and miss corrections. */
    val hint: NeighborHint? = null,
)

/**
 * Pure state machine for one Creature mode session.
 *
 * Rules implemented here:
 * - 15 scored questions; at most 3 new facts (selection lives in LearningEngine).
 * - Levels 0-1 ask multiple choice; level 2+ uses the number pad.
 * - Correct first try raises mastery (max once per day), wrong lowers it by 1.
 * - A miss shows the dot array for correction, then re-asks the fact a few
 *   questions later. Retries never change mastery again.
 * - The session only ends on a correct answer.
 */
class SessionEngine(
    initialProgress: Map<Int, FactProgress>,
    private val clock: () -> Long,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val random: Random = Random(0),
    private val target: Int = LearningEngine.SESSION_LENGTH,
    private val maxNewFacts: Int = LearningEngine.MAX_NEW_PER_SESSION,
) {
    private data class Item(val factId: Int, val retry: Boolean)

    private val learning = LearningEngine(clock, zone, random)
    private val progress = initialProgress.toMutableMap()
    private val queue = ArrayDeque<Item>()
    private var questionStartAt = 0L
    private var started = false

    var state: SessionState = SessionState(target = target)
        private set

    /** Latest mastery map (changed by first-try answers only). */
    fun progressSnapshot(): Map<Int, FactProgress> = progress.toMap()

    fun start(): SessionState {
        if (started) return state
        started = true
        val plan = learning.selectSessionFacts(progress, clock(), target, maxNewFacts, random)
        plan.forEach { queue.addLast(Item(it, retry = false)) }
        nextQuestion()
        return state
    }

    fun answer(value: Int): SessionState {
        if (!started || state.finished) return state
        val now = clock()
        val fact = Catalog.fact(state.factId)
        val elapsed = (now - questionStartAt).coerceAtLeast(0)

        when (state.phase) {
            SessionPhase.ASK -> {
                state = state.copy(feedbackTick = state.feedbackTick + 1, lastElapsedMs = elapsed)
                if (!state.retry) {
                    state = state.copy(scored = state.scored + 1)
                }
                if (value == fact.answer) {
                    if (!state.retry) {
                        val before = progress[fact.id]
                        val after = learning.applyAnswer(before, fact.id, true, elapsed, now)
                        progress[fact.id] = after
                        if (after.level > (before?.level ?: 0)) {
                            state = state.copy(levelUps = state.levelUps + 1)
                        }
                    }
                    state = state.copy(lastCorrect = true, hint = null, introducing = false)
                    state = if (state.scored >= target) {
                        state.copy(phase = SessionPhase.DONE, finished = true)
                    } else {
                        state.copy(phase = SessionPhase.CORRECT_BRIEF)
                    }
                } else {
                    if (!state.retry) {
                        progress[fact.id] = learning.applyAnswer(progress[fact.id], fact.id, false, elapsed, now)
                        state = state.copy(misses = state.misses + 1)
                    }
                    state = state.copy(
                        phase = SessionPhase.CORRECTING,
                        lastCorrect = false,
                        introducing = false,
                        hint = learning.neighborHint(fact, progress),
                    )
                }
            }

            SessionPhase.CORRECTING -> {
                state = state.copy(feedbackTick = state.feedbackTick + 1)
                if (value == fact.answer) {
                    // Re-ask a few questions later (or immediately when the session
                    // is already at its question target and must end on a correct answer).
                    val retryItem = Item(fact.id, retry = true)
                    queue.add(minOf(3, queue.size), retryItem)
                    state = state.copy(
                        phase = SessionPhase.CORRECT_BRIEF,
                        lastCorrect = true,
                        hint = null,
                        introducing = false,
                    )
                } else {
                    state = state.copy(lastCorrect = false)
                }
            }

            else -> Unit
        }
        return state
    }

    /** Called after the brief correct-answer feedback. */
    fun advance(): SessionState {
        if (!started || state.phase != SessionPhase.CORRECT_BRIEF) return state
        nextQuestion()
        return state
    }

    private fun nextQuestion() {
        if (queue.isEmpty()) {
            if (state.scored >= target) {
                state = state.copy(phase = SessionPhase.DONE, finished = true)
                return
            }
            // Safety net: should not normally happen because the plan has `target` items.
            val plan = learning.selectSessionFacts(progress, clock(), target, maxNewFacts, random)
            plan.forEach { queue.addLast(Item(it, retry = false)) }
            if (queue.isEmpty()) {
                state = state.copy(phase = SessionPhase.DONE, finished = true)
                return
            }
        }
        val item = queue.removeFirst()
        val level = progress[item.factId]?.level ?: 0
        val fact = Catalog.fact(item.factId)
        val mode = if (level <= 1) AnswerMode.CHOICE else AnswerMode.NUMPAD
        val options = if (mode == AnswerMode.CHOICE) {
            learning.multipleChoiceOptions(fact, random)
        } else {
            emptyList()
        }
        questionStartAt = clock()
        val isNewFact = (progress[item.factId]?.attempts ?: 0) == 0
        val introducing = isNewFact && !item.retry
        state = state.copy(
            factId = item.factId,
            phase = SessionPhase.ASK,
            mode = mode,
            options = options,
            retry = item.retry,
            lastCorrect = null,
            lastElapsedMs = 0,
            introducing = introducing,
            hint = if (introducing) learning.neighborHint(fact, progress) else null,
        )
    }
}
