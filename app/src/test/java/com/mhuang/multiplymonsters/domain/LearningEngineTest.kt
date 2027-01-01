package com.mhuang.multiplymonsters.domain

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LearningEngineTest {
    private val t0 = 1_700_000_000_000L
    private val day = Mastery.DAY_MS
    private val zone = java.time.ZoneId.of("UTC")

    private fun engine(now: Long = t0, seed: Int = 7) =
        LearningEngine({ now }, zone, Random(seed))

    @Test
    fun firstSessionUsesAtMostThreeNewFactsInTableOrder() {
        val plan = engine().selectSessionFacts(emptyMap(), t0)
        assertEquals(15, plan.size)
        val distinct = plan.toSet()
        assertEquals(3, distinct.size)
        val expected = (1..3).map { Catalog.factId(1, it) }
        assertEquals(expected.toSet(), distinct)
        // no adjacent duplicates where avoidable
        for (i in 1 until plan.size) assertTrue(plan[i] != plan[i - 1])
    }

    @Test
    fun newFactsFollowTableOrderAfterTableOneIsSeen() {
        var progress = emptyMap<Int, FactProgress>()
        for (b in 1..10) {
            progress = progress + (Catalog.factId(1, b) to
                FactProgress(factId = Catalog.factId(1, b), level = 3, attempts = 1, correct = 1, lastSeenAt = t0, nextDueAt = t0 + 30 * day))
        }
        val plan = engine().selectSessionFacts(progress, t0)
        val newInPlan = plan.filter { progress[it] == null }.toSet()
        assertEquals(
            setOf(Catalog.factId(2, 1), Catalog.factId(2, 2), Catalog.factId(2, 3)),
            newInPlan,
        )
        assertEquals(15, plan.size)
    }

    @Test
    fun sessionNeverAddsMoreThanThreeNewFacts() {
        var progress = emptyMap<Int, FactProgress>()
        for (i in 0 until 30) {
            progress = progress + (i to FactProgress(factId = i, level = 4, attempts = 2, correct = 2, lastSeenAt = t0 - i, nextDueAt = t0 + 10 * day))
        }
        for (seed in 1..20) {
            val plan = engine(seed = seed).selectSessionFacts(progress, t0)
            assertEquals(15, plan.size)
            val newCount = plan.count { progress[it] == null }
            assertTrue("seed $seed added $newCount new facts", newCount <= 3)
            assertTrue(plan.any { progress[it] == null })
        }
    }

    @Test
    fun dueFactsAreIncludedBeforeFamiliarOnes() {
        var progress = emptyMap<Int, FactProgress>()
        // 20 familiar, not due facts
        for (i in 0 until 20) {
            progress = progress + (i to FactProgress(factId = i, level = 4, attempts = 1, correct = 1, lastSeenAt = t0, nextDueAt = t0 + 5 * day))
        }
        // one overdue fact
        val dueId = 40
        progress = progress + (dueId to FactProgress(factId = dueId, level = 2, attempts = 1, correct = 1, lastSeenAt = t0 - 10 * day, nextDueAt = t0 - day))
        // one weak unseen-but-seen fact
        val weakId = 41
        progress = progress + (weakId to FactProgress(factId = weakId, level = 0, attempts = 1, correct = 0, lastSeenAt = t0))

        val plan = engine(seed = 3).selectSessionFacts(progress, t0)
        assertTrue(plan.contains(dueId))
        assertTrue(plan.contains(weakId))
        // 12 seen slots -> both due and weak present
        assertEquals(15, plan.size)
    }

    @Test
    fun multipleChoiceHasFourUniquePlausibleOptions() {
        for (fact in Catalog.facts) {
            for (seed in 1..5) {
                val options = engine(seed = seed).multipleChoiceOptions(fact, Random(seed))
                assertEquals(4, options.size)
                assertEquals(4, options.toSet().size)
                assertTrue(options.contains(fact.answer))
                options.forEach { v ->
                    assertTrue("$v out of range for ${fact.a}x${fact.b}", v in 1..100)
                }
                // Distractors are close to the answer, not random numbers
                options.filter { it != fact.answer }.forEach { v ->
                    assertTrue("$v too far from ${fact.answer}", kotlin.math.abs(v - fact.answer) <= 20)
                }
            }
        }
        // 1x1 has few natural candidates, still four unique positive options
        val one = engine().multipleChoiceOptions(Catalog.fact(Catalog.factId(1, 1)), Random(1))
        assertEquals(4, one.toSet().size)
        assertTrue(one.contains(1))
        assertTrue(one.all { it in 1..100 })
    }

    @Test
    fun neighborHintAddsARowFor7x4FromKnown7x3() {
        val fact = Catalog.fact(Catalog.factId(7, 4))
        val neighbor = Catalog.factId(7, 3)
        val progress = mapOf(
            neighbor to FactProgress(
                factId = neighbor, level = 2, attempts = 2, correct = 2,
                lastSeenAt = t0, nextDueAt = t0 + 2 * day,
            )
        )
        val hint = engine().neighborHint(fact, progress)!!
        assertEquals(neighbor, hint.neighborFactId)
        assertEquals(7, hint.neighborA)
        assertEquals(3, hint.neighborB)
        assertEquals(21, hint.neighborAnswer)
        assertEquals(28, hint.factAnswer)
        assertEquals(3, hint.baseRows)
        assertEquals(7, hint.cols)
        assertTrue(hint.adding)
        assertEquals(4, hint.targetRows)
        assertEquals(hint.factAnswer, hint.targetRows * hint.cols)
    }

    @Test
    fun neighborHintRemovesARowFor7x3FromKnown7x4() {
        val fact = Catalog.fact(Catalog.factId(7, 3))
        val neighbor = Catalog.factId(7, 4)
        val progress = mapOf(
            neighbor to FactProgress(
                factId = neighbor, level = 3, attempts = 3, correct = 3,
                lastSeenAt = t0, nextDueAt = t0 + 4 * day,
            )
        )
        val hint = engine().neighborHint(fact, progress)!!
        assertEquals(neighbor, hint.neighborFactId)
        assertEquals(28, hint.neighborAnswer)
        assertEquals(21, hint.factAnswer)
        assertEquals(4, hint.baseRows)
        assertEquals(7, hint.cols)
        assertFalse(hint.adding)
        assertEquals(3, hint.targetRows)
        assertEquals(hint.factAnswer, hint.targetRows * hint.cols)
    }

    @Test
    fun neighborHintUsesSameSecondFactorNeighbors() {
        val fact = Catalog.fact(Catalog.factId(7, 3))
        val lower = Catalog.factId(6, 3)
        val lowerHint = engine().neighborHint(
            fact,
            mapOf(lower to FactProgress(factId = lower, level = 2, attempts = 2, correct = 2, lastSeenAt = t0)),
        )!!
        assertEquals(lower, lowerHint.neighborFactId)
        assertEquals(6, lowerHint.baseRows)
        assertEquals(3, lowerHint.cols)
        assertTrue(lowerHint.adding)
        assertEquals(21, lowerHint.targetRows * lowerHint.cols)

        val higher = Catalog.factId(8, 3)
        val higherHint = engine().neighborHint(
            fact,
            mapOf(higher to FactProgress(factId = higher, level = 2, attempts = 2, correct = 2, lastSeenAt = t0)),
        )!!
        assertEquals(higher, higherHint.neighborFactId)
        assertEquals(8, higherHint.baseRows)
        assertEquals(3, higherHint.cols)
        assertFalse(higherHint.adding)
        assertEquals(21, higherHint.targetRows * higherHint.cols)
    }

    @Test
    fun neighborHintPrefersStrongestKnownNeighborAndIgnoresUnknown() {
        val fact = Catalog.fact(Catalog.factId(7, 4))
        val weak = Catalog.factId(7, 3)
        val strong = Catalog.factId(7, 5)
        val progress = mapOf(
            weak to FactProgress(factId = weak, level = 1, attempts = 5, correct = 5, lastSeenAt = t0),
            strong to FactProgress(factId = strong, level = 4, attempts = 2, correct = 2, lastSeenAt = t0),
        )
        val hint = engine().neighborHint(fact, progress)!!
        assertEquals(strong, hint.neighborFactId)
        assertFalse(hint.adding)
        assertEquals(35, hint.neighborAnswer)
        assertEquals(28, hint.factAnswer)

        // Unknown or level-0 neighbors do not count as known
        val seenButMissed = Catalog.factId(7, 3)
        val levelZero = mapOf(
            seenButMissed to FactProgress(factId = seenButMissed, level = 0, attempts = 1, correct = 0, lastSeenAt = t0)
        )
        assertEquals(null, engine().neighborHint(fact, levelZero))
        assertEquals(null, engine().neighborHint(fact, emptyMap()))
        assertEquals(null, engine().neighborHint(Catalog.fact(Catalog.factId(1, 1)), emptyMap()))
    }

    @Test
    fun neighborHintIsConsistentForEveryFactWithAllNeighborsKnown() {
        val allKnown = Catalog.facts.associate { f ->
            f.id to FactProgress(factId = f.id, level = 3, attempts = 2, correct = 2, lastSeenAt = t0)
        }
        for (fact in Catalog.facts) {
            val hint = engine().neighborHint(fact, allKnown)
            requireNotNull(hint) { "missing hint for ${fact.a}x${fact.b}" }
            assertEquals(fact.answer, hint.factAnswer)
            assertEquals(fact.answer, hint.targetRows * hint.cols)
            assertEquals(hint.neighborAnswer, hint.baseRows * hint.cols)
            assertTrue(hint.baseRows in 1..10)
            assertTrue(hint.cols in 1..10)
            assertTrue(hint.targetRows in 1..10)
            assertTrue(hint.neighborFactId != fact.id)
        }
    }

    @Test
    fun sessionPlanIsMixedNeverIntroSequence() {
        val seqIndex = Catalog.newFactSequence().withIndex().associate { (i, id) -> id to i }
        for (seed in 1..20) {
            val e = engine(seed = seed)
            val plan = e.selectSessionFacts(emptyMap(), t0)
            assertEquals(15, plan.size)
            // Not in introduction order, and no adjacent facts from consecutive sequence positions
            assertFalse(plan == plan.sortedBy { seqIndex.getValue(it) })
            for (i in 1 until plan.size) {
                assertTrue("seed $seed repeated ${plan[i]}", plan[i] != plan[i - 1])
                assertFalse(
                    "seed $seed asked ${plan[i - 1]} then ${plan[i]} in sequence",
                    seqIndex.getValue(plan[i]) == seqIndex.getValue(plan[i - 1]) + 1,
                )
            }
        }
    }

    @Test
    fun sessionPlanWithManyKnownFactsMixesTablesAndOrders() {
        val seqIndex = Catalog.newFactSequence().withIndex().associate { (i, id) -> id to i }
        var progress = emptyMap<Int, FactProgress>()
        for (i in 0 until 25) {
            progress = progress + (i to FactProgress(
                factId = i, level = 4, attempts = 2, correct = 2,
                lastSeenAt = t0 - i * 1000, nextDueAt = t0 + 10 * day,
            ))
        }
        for (seed in 1..10) {
            val plan = engine(seed = seed).selectSessionFacts(progress, t0)
            assertEquals(15, plan.size)
            assertTrue(plan.zipWithNext().any { (a, b) -> seqIndex.getValue(b) < seqIndex.getValue(a) })
            for (i in 1 until plan.size) {
                assertTrue(plan[i] != plan[i - 1])
                assertFalse(seqIndex.getValue(plan[i]) == seqIndex.getValue(plan[i - 1]) + 1)
            }
        }
    }

    @Test
    fun creatureStageUsesLowerFactLevelAndHungerIsDue() {
        val a = Catalog.factId(3, 7)
        val b = Catalog.factId(7, 3)
        val now = t0
        val progress = mapOf(
            a to FactProgress(factId = a, level = 5, attempts = 2, correct = 2, lastSeenAt = now - 20 * day, nextDueAt = now + 5 * day),
            b to FactProgress(factId = b, level = 3, attempts = 2, correct = 2, lastSeenAt = now - 10 * day, nextDueAt = now - 1),
        )
        val statuses = engine().creatureStatuses(progress, now)
        val creature = statuses.first { it.creature.factIds.contains(a) }
        assertEquals(3, creature.level)
        assertEquals(Stage.TEEN, creature.stage)
        assertTrue(creature.discovered)
        assertTrue(creature.hungry)

        // Not hungry when both facts are in the future
        val calm = progress + (b to progress.getValue(b).copy(nextDueAt = now + day))
        val calmStatus = engine().creatureStatuses(calm, now).first { it.creature.factIds.contains(a) }
        assertFalse(calmStatus.hungry)

        // Undiscovered creature is an egg, not hungry
        val untouched = engine().creatureStatuses(emptyMap(), now).first { it.creature.id == 0 }
        assertEquals(Stage.EGG, untouched.stage)
        assertFalse(untouched.discovered)
        assertFalse(untouched.hungry)
    }
}
