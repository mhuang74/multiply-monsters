package com.mhuang.multiplymonsters.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    @Test
    fun catalogHas100FactsAnd55Creatures() {
        assertEquals(100, Catalog.facts.size)
        assertEquals(55, Catalog.creatures.size)
        assertEquals(100, Catalog.facts.map { it.id }.toSet().size)
        Catalog.facts.forEach { fact ->
            assertEquals((fact.a - 1) * 10 + (fact.b - 1), fact.id)
            assertEquals(fact.a * fact.b, fact.answer)
            assertTrue(fact.a in 1..10 && fact.b in 1..10)
        }
    }

    @Test
    fun bothOrdersShareOneCreature() {
        val f37 = Catalog.fact(Catalog.factId(3, 7))
        val f73 = Catalog.fact(Catalog.factId(7, 3))
        assertEquals(f37.creatureId, f73.creatureId)
        assertEquals(listOf(f37.id, f73.id), Catalog.creature(f37.creatureId).factIds.toSet().toList().sorted())
        // 55 creatures: 45 pairs + 10 squares
        val squares = Catalog.creatures.count { it.a == it.b }
        assertEquals(10, squares)
        Catalog.creatures.forEach { c ->
            assertTrue(c.a <= c.b)
            assertEquals(if (c.a == c.b) 1 else 2, c.factIds.size)
            c.factIds.forEach { assertEquals(c.id, Catalog.fact(it).creatureId) }
        }
    }

    @Test
    fun tableIntroductionOrder() {
        assertEquals(listOf(1, 2, 10, 5, 3, 4, 6, 7, 8, 9), Catalog.tableOrder)
        val seq = Catalog.newFactSequence()
        assertEquals(100, seq.size)
        assertEquals(100, seq.toSet().size)
        // First table introduced is 1, so the first 10 new facts are 1x1..1x10
        assertEquals((1..10).map { Catalog.factId(1, it) }, seq.take(10))
        // Next table is 2: 2x1..2x10 (2x1 is a different ordered fact from 1x2)
        assertEquals((1..10).map { Catalog.factId(2, it) }, seq.drop(10).take(10))
        // After the 8 tables ... check table 10 appears third
        assertEquals((1..10).map { Catalog.factId(10, it) }, seq.drop(20).take(10))
    }
}

class MasteryTest {
    private val zone = java.time.ZoneId.of("UTC")
    private val t0 = 1_700_000_000_000L
    private val day = Mastery.DAY_MS

    private fun engine(now: () -> Long) = LearningEngine(now, zone, kotlin.random.Random(1))

    @Test
    fun stagesAndIntervals() {
        assertEquals(Stage.EGG, Mastery.stage(0))
        assertEquals(Stage.BABY, Mastery.stage(1))
        assertEquals(Stage.BABY, Mastery.stage(2))
        assertEquals(Stage.TEEN, Mastery.stage(3))
        assertEquals(Stage.TEEN, Mastery.stage(4))
        assertEquals(Stage.ADULT, Mastery.stage(5))
        assertEquals(listOf(0, 1, 2, 4, 7, 14), Mastery.reviewIntervalDays)
        assertEquals(14 * day, Mastery.intervalMs(5))
    }

    @Test
    fun correctRaisesLevelOncePerDay() {
        var now = t0
        val e = engine { now }
        var p = e.applyAnswer(null, 0, true, 1200, now)
        assertEquals(1, p.level)
        assertEquals(1, p.attempts)
        assertEquals(1, p.correct)
        assertEquals(1200, p.totalResponseMs)
        assertEquals(now + 1 * day, p.nextDueAt)

        // Same day: correct again, level stays, stats still accumulate
        now += 60_000
        p = e.applyAnswer(p, 0, true, 800, now)
        assertEquals(1, p.level)
        assertEquals(2, p.correct)
        assertEquals(2000, p.totalResponseMs)
        assertEquals(now + 1 * day, p.nextDueAt)

        // Next day: can level again
        now += day
        p = e.applyAnswer(p, 0, true, 900, now)
        assertEquals(2, p.level)
        assertEquals(now + 2 * day, p.nextDueAt)
    }

    @Test
    fun missLowersLevelButNeverBelowZero() {
        var now = t0
        val e = engine { now }
        var p = FactProgress(factId = 5, level = 3, attempts = 4, correct = 4)
        p = e.applyAnswer(p, 5, false, 2500, now)
        assertEquals(2, p.level)
        assertEquals(5, p.attempts)
        assertEquals(4, p.correct)
        assertTrue(p.isDue(now))
        assertEquals(2500, p.totalResponseMs)

        p = e.applyAnswer(p.copy(level = 0), 5, false, 1000, now)
        assertEquals(0, p.level)
        assertTrue(p.isDue(now))
        assertFalse(FactProgress(factId = 6).isDue(now))
    }

    @Test
    fun levelFiveStaysFiveAndSchedulesFourteenDays() {
        var now = t0
        val e = engine { now }
        var p = FactProgress(factId = 3, level = 5, attempts = 9, correct = 9, lastLevelUpDay = 1)
        p = e.applyAnswer(p, 3, true, 500, now)
        assertEquals(5, p.level)
        assertEquals(now + 14 * day, p.nextDueAt)
        assertFalse(p.isDue(now + 13 * day))
        assertTrue(p.isDue(now + 14 * day))
    }

    @Test
    fun dueIntervalsFollowEachLevel() {
        val e = engine { t0 }
        val expected = mapOf(1 to 1, 2 to 2, 3 to 4, 4 to 7, 5 to 14)
        for ((level, days) in expected) {
            val p = e.applyAnswer(
                FactProgress(factId = 1, level = level, attempts = 3, correct = 3, lastLevelUpDay = -5),
                1, true, 100, t0,
            )
            val newLevel = if (level < 5) level + 1 else 5
            val expectedDays = expected.getValue(newLevel)
            assertEquals(t0 + expectedDays * day, p.nextDueAt)
            assertEquals(newLevel, p.level)
        }
    }
}
