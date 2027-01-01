package com.mhuang.multiplymonsters.domain

import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Pure learning rules: mastery changes, review scheduling, session content
 * selection, multiple-choice distractors and creature states.
 * The clock, time zone and random source are injected for deterministic tests.
 */
class LearningEngine(
    private val clock: () -> Long,
    private val zone: ZoneId = ZoneId.systemDefault(),
    private val random: Random = Random(0),
) {
    companion object {
        const val SESSION_LENGTH = 15
        const val MAX_NEW_PER_SESSION = 3
        /** Roughly this share of session slots is reserved for already-seen facts. */
        const val FAMILIAR_SHARE = 0.7
    }

    fun now(): Long = clock()

    /**
     * Apply one first-try answer.
     * Correct: +1 level, at most once per calendar day (per fact).
     * Miss: -1 level, never below 0. Review intervals follow the new level.
     */
    fun applyAnswer(
        progress: FactProgress?,
        factId: Int,
        correct: Boolean,
        elapsedMs: Long,
        at: Long = clock(),
    ): FactProgress {
        val p = progress ?: FactProgress(factId)
        val safeElapsed = elapsedMs.coerceAtLeast(0)
        return if (correct) {
            val day = Mastery.epochDay(at, zone)
            val canLevelUp = p.level < Mastery.MAX_LEVEL && p.lastLevelUpDay != day
            val newLevel = if (canLevelUp) p.level + 1 else p.level
            p.copy(
                level = newLevel,
                attempts = p.attempts + 1,
                correct = p.correct + 1,
                totalResponseMs = p.totalResponseMs + safeElapsed,
                lastSeenAt = at,
                nextDueAt = at + Mastery.intervalMs(newLevel),
                lastLevelUpDay = if (canLevelUp) day else p.lastLevelUpDay,
            )
        } else {
            val newLevel = (p.level - 1).coerceAtLeast(0)
            p.copy(
                level = newLevel,
                attempts = p.attempts + 1,
                totalResponseMs = p.totalResponseMs + safeElapsed,
                lastSeenAt = at,
                nextDueAt = if (newLevel == 0) 0L else at,
            )
        }
    }

    /**
     * Build the 15-question plan for a session.
     * - at most [maxNew] unseen facts, introduced in table order;
     * - seen facts fill the rest, due first, then weak, then the rest by age;
     * - facts repeat when the pool is small so every session has [target] questions.
     */
    fun selectSessionFacts(
        progress: Map<Int, FactProgress>,
        now: Long = clock(),
        target: Int = SESSION_LENGTH,
        maxNew: Int = MAX_NEW_PER_SESSION,
        rng: Random = random,
    ): List<Int> {
        val seen = Catalog.facts.mapNotNull { progress[it.id] }.filter { it.attempts > 0 }
        val due = seen.filter { it.isDue(now) }
            .sortedWith(compareBy({ it.level }, { it.nextDueAt }, { -it.attempts }, { it.factId }))
        val weak = seen.filter { !it.isDue(now) && it.level in 1..2 }
            .sortedWith(compareBy({ it.level }, { it.accuracy() }, { it.lastSeenAt }, { it.factId }))
        val familiar = seen.filter { !it.isDue(now) && it.level >= 3 }
            .sortedWith(compareBy({ it.lastSeenAt }, { it.level }, { it.factId }))

        val unseen = Catalog.newFactSequence().filter { (progress[it]?.attempts ?: 0) == 0 }
        val newFacts = unseen.take(maxNew.coerceAtLeast(0))

        val seenOrder = (due.map { it.factId } + weak.map { it.factId } + familiar.map { it.factId }).distinct()
        val familiarQuota = (target * FAMILIAR_SHARE).roundToInt()
        val newSlots = minOf(newFacts.size, target)
        val seenSlots = (target - newSlots).coerceAtLeast(0)

        val result = mutableListOf<Int>()
        if (seenOrder.isNotEmpty()) {
            // At most 3 new facts leave at least 12 of 15 slots for seen facts,
            // which covers the ~70% familiar-share target.
            var i = 0
            while (result.size < seenSlots) {
                result.add(seenOrder[i % seenOrder.size])
                i++
            }
        }
        result.addAll(newFacts)

        // Very first sessions have no seen facts: repeat the few new facts.
        var j = 0
        while (result.size < target && newFacts.isNotEmpty()) {
            result.add(newFacts[j % newFacts.size])
            j++
        }

        val shuffled = mixOrder(result, rng)
        return shuffled.take(target)
    }

    /**
     * Mixed quiz order: never asks facts in introduction sequence or repeats
     * the same fact twice in a row when another ordering is possible.
     */
    fun mixOrder(items: List<Int>, rng: Random = random): List<Int> {
        if (items.size <= 2) return items.shuffled(rng)
        val seqIndex = Catalog.newFactSequence().withIndex().associate { (i, id) -> id to i }
        fun bad(prev: Int, cur: Int): Boolean =
            prev == cur || seqIndex[cur] == (seqIndex[prev] ?: -100) + 1

        var best: List<Int>? = null
        var bestViolations = Int.MAX_VALUE
        repeat(400) {
            val pool = items.toMutableList()
            val out = ArrayList<Int>(items.size)
            var prev = -1
            var violations = 0
            while (pool.isNotEmpty()) {
                val allowed = pool.indices.filter { i -> !bad(prev, pool[i]) }
                val pick = if (allowed.isEmpty()) {
                    violations++
                    pool.indices.random(rng)
                } else {
                    allowed.random(rng)
                }
                prev = pool.removeAt(pick)
                out.add(prev)
            }
            if (violations == 0) return out
            if (violations < bestViolations) {
                bestViolations = violations
                best = out
            }
        }
        return best ?: items
    }

    /**
     * Pick a known neighbor fact for [fact] to teach it by adding or removing
     * one row. "Known" means the neighbor has been answered and has level >= 1.
     * Prefers the strongest neighbor (level, attempts), then building up.
     */
    fun neighborHint(fact: Catalog.Fact, progress: Map<Int, FactProgress>): NeighborHint? {
        data class Cand(
            val id: Int,
            val baseRows: Int,
            val cols: Int,
            val adding: Boolean,
        )

        val a = fact.a
        val b = fact.b
        val candidates = buildList {
            // Same first factor: rows of a. (7x4 learns from 7x3 by adding a row of 7.)
            if (b > 1) add(Cand(Catalog.factId(a, b - 1), b - 1, a, adding = true))
            // Same second factor: rows of b.
            if (a < Catalog.MAX_FACTOR) add(Cand(Catalog.factId(a + 1, b), a + 1, b, adding = false))
            if (b < Catalog.MAX_FACTOR) add(Cand(Catalog.factId(a, b + 1), b + 1, a, adding = false))
            if (a > 1) add(Cand(Catalog.factId(a - 1, b), a - 1, b, adding = true))
        }

        val known = candidates.mapIndexedNotNull { index, cand ->
            val p = progress[cand.id]
            if (p == null || p.attempts == 0 || p.level < 1) {
                null
            } else {
                Triple(cand, p, index)
            }
        }
        val best = known.sortedWith(
            compareByDescending<Triple<Cand, FactProgress, Int>> { it.second.level }
                .thenByDescending { it.second.attempts }
                .thenByDescending { it.first.adding }
                .thenBy { it.third }
        ).firstOrNull() ?: return null

        val cand = best.first
        val neighbor = Catalog.fact(cand.id)
        val finalRows = if (cand.adding) cand.baseRows + 1 else cand.baseRows - 1
        check(finalRows > 0 && finalRows * cand.cols == fact.answer) {
            "bad neighbor hint for ${fact.a}x${fact.b}: rows=$finalRows cols=${cand.cols}"
        }
        return NeighborHint(
            factId = fact.id,
            factA = fact.a,
            factB = fact.b,
            factAnswer = fact.answer,
            neighborFactId = cand.id,
            neighborA = neighbor.a,
            neighborB = neighbor.b,
            neighborAnswer = neighbor.answer,
            baseRows = cand.baseRows,
            cols = cand.cols,
            adding = cand.adding,
        )
    }

    /**
     * Multiple choice for levels 0-1: the answer plus three plausible mistakes
     * (off-by-one-factor, off-by-one-table, nearby numbers).
     */
    fun multipleChoiceOptions(fact: Catalog.Fact, rng: Random = random): List<Int> {
        val correct = fact.answer
        val candidates = linkedSetOf<Int>()
        fun add(v: Int) {
            if (v in 1..100 && v != correct) candidates.add(v)
        }
        add(correct + fact.a)
        add(correct - fact.a)
        add(correct + fact.b)
        add(correct - fact.b)
        add(fact.a * (fact.b + 1))
        add(fact.a * (fact.b - 1))
        add((fact.a + 1) * fact.b)
        add((fact.a - 1) * fact.b)
        add(correct + 1)
        add(correct - 1)
        add(correct + 2)
        add(correct - 2)
        add(correct + 10)
        add(correct - 10)

        val picked = candidates.shuffled(rng).take(3).toMutableList()
        var filler = 1
        while (picked.size < 3) {
            if (filler != correct && filler !in picked) picked.add(filler)
            filler++
        }
        return (picked + correct).shuffled(rng)
    }

    /** Creature growth uses the LOWER of its two fact levels. */
    fun creatureStatuses(progress: Map<Int, FactProgress>, now: Long = clock()): List<CreatureStatus> =
        Catalog.creatures.map { creature ->
            val facts = creature.factIds
            val levels = facts.map { progress[it]?.level ?: 0 }
            val level = levels.min()
            CreatureStatus(
                creature = creature,
                level = level,
                stage = Mastery.stage(level),
                hungry = facts.any { progress[it]?.isDue(now) == true },
                discovered = facts.any { (progress[it]?.attempts ?: 0) > 0 },
            )
        }
}
