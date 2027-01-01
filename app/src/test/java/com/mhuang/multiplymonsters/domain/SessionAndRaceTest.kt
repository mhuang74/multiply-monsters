package com.mhuang.multiplymonsters.domain

import java.time.ZoneId
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SessionEngineTest {
    private val t0 = 1_700_000_000_000L
    private val day = Mastery.DAY_MS
    private val zone = ZoneId.of("UTC")

    private fun engine(
        progress: Map<Int, FactProgress> = emptyMap(),
        seed: Int = 11,
        target: Int = 15,
        clock: () -> Long = { t0 },
    ) = SessionEngine(progress, clock, zone, Random(seed), target)

    private fun correct(e: SessionEngine) = e.answer(Catalog.fact(e.state.factId).answer)
    private fun wrong(e: SessionEngine): Int {
        val answer = Catalog.fact(e.state.factId).answer
        return if (answer == 1) 2 else 1
    }

    @Test
    fun firstSessionStartsWithMultipleChoiceAndCorrectRaisesLevel() {
        val e = engine()
        var s = e.start()
        assertEquals(SessionPhase.ASK, s.phase)
        assertEquals(AnswerMode.CHOICE, s.mode)
        assertEquals(4, s.options.size)
        assertTrue(s.options.contains(Catalog.fact(s.factId).answer))
        assertEquals(15, s.target)

        s = correct(e)
        assertEquals(SessionPhase.CORRECT_BRIEF, s.phase)
        assertEquals(true, s.lastCorrect)
        assertEquals(1, s.scored)
        val p = e.progressSnapshot().getValue(s.factId)
        assertEquals(1, p.level)
        assertEquals(1, p.attempts)
        assertEquals(1, s.levelUps)

        s = e.advance()
        assertEquals(SessionPhase.ASK, s.phase)
    }

    @Test
    fun missShowsCorrectionThenReasksLaterAndRetryDoesNotChangeMastery() {
        // target 6 -> retry inserted 3 questions later
        val e = engine(target = 6)
        var s = e.start()
        val missedFact = s.factId
        s = e.answer(wrong(e))
        assertEquals(SessionPhase.CORRECTING, s.phase)
        assertEquals(missedFact, s.factId)
        assertEquals(false, s.lastCorrect)
        assertEquals(1, s.misses)
        val afterMiss = e.progressSnapshot().getValue(missedFact)
        assertEquals(0, afterMiss.level)
        assertEquals(1, afterMiss.attempts)
        assertEquals(0, afterMiss.correct)
        val attemptsAfterMiss = afterMiss.attempts

        // Wrong correction stays in CORRECTING
        s = e.answer(wrong(e))
        assertEquals(SessionPhase.CORRECTING, s.phase)
        // Correct answer moves on
        s = correct(e)
        assertEquals(SessionPhase.CORRECT_BRIEF, s.phase)
        assertEquals(true, s.lastCorrect)
        s = e.advance()

        // Next 3 questions are the planned ones, then the retry of the missed fact
        var retrySeen = false
        for (i in 0 until 3) {
            assertFalse("retry came too early at $i", s.retry)
            s = correct(e)
            s = e.advance()
        }
        assertTrue("retry should be asked a few questions later", s.retry)
        assertEquals(missedFact, s.factId)
        val beforeRetry = e.progressSnapshot().getValue(missedFact)
        s = correct(e)
        val afterRetry = e.progressSnapshot().getValue(missedFact)
        assertEquals(beforeRetry, afterRetry)
        assertEquals(attemptsAfterMiss, afterRetry.attempts)
        assertTrue(s.scored >= 1)
        assertNotNull(s)
    }

    @Test
    fun levelTwoAndAboveUseNumberPad() {
        val factId = Catalog.factId(3, 7)
        val progress = mapOf(
            factId to FactProgress(
                factId = factId, level = 2, attempts = 3, correct = 3,
                lastSeenAt = t0 - day, nextDueAt = t0 + 2 * day,
            )
        )
        val e = engine(progress = progress, target = 4)
        var s = e.start()
        var found = false
        var guard = 0
        while (!s.finished && guard++ < 20) {
            assertEquals(SessionPhase.ASK, s.phase)
            if (s.factId == factId) {
                assertEquals(AnswerMode.NUMPAD, s.mode)
                assertTrue(s.options.isEmpty())
                found = true
            } else {
                assertEquals(AnswerMode.CHOICE, s.mode)
                assertEquals(4, s.options.size)
            }
            s = correct(e)
            if (s.phase == SessionPhase.CORRECT_BRIEF) s = e.advance()
        }
        assertTrue("level-2 fact should appear in the session", found)
        assertTrue(s.finished)
    }

    @Test
    fun wrongAnswerLowersExistingLevel() {
        val factId = Catalog.factId(3, 7)
        val progress = mapOf(
            factId to FactProgress(
                factId = factId, level = 3, attempts = 4, correct = 4,
                lastSeenAt = t0 - 5 * day, nextDueAt = t0 - day,
            )
        )
        val e = engine(progress = progress, target = 4)
        var s = e.start()
        // The due fact will be asked (plan is shuffled) -> loop until we see it
        var guard = 0
        while (s.factId != factId && guard++ < 10) {
            s = correct(e)
            if (s.phase == SessionPhase.CORRECT_BRIEF) s = e.advance()
        }
        assertEquals(factId, s.factId)
        s = e.answer(wrong(e))
        assertEquals(SessionPhase.CORRECTING, s.phase)
        assertEquals(2, e.progressSnapshot().getValue(factId).level)
    }

    @Test
    fun sessionAlwaysEndsOnACorrectAnswerEvenAfterLastMiss() {
        val e = engine(seed = 5)
        var s = e.start()
        var finishedOnCorrect = false
        var guard = 0
        while (!s.finished && guard++ < 200) {
            when (s.phase) {
                SessionPhase.ASK -> {
                    if (!s.retry && s.scored == 14) {
                        // Miss on the 15th scored question
                        s = e.answer(wrong(e))
                        assertEquals(SessionPhase.CORRECTING, s.phase)
                        assertFalse(s.finished)
                    } else {
                        val wasRetry = s.retry
                        val scoredBefore = s.scored
                        s = correct(e)
                        if (s.finished) {
                            finishedOnCorrect = true
                            assertEquals(true, s.lastCorrect)
                            assertTrue(wasRetry || scoredBefore == 14)
                        }
                    }
                }
                SessionPhase.CORRECTING -> {
                    s = correct(e)
                    assertFalse("must not finish before the retry", s.finished)
                }
                SessionPhase.CORRECT_BRIEF -> s = e.advance()
                SessionPhase.DONE -> Unit
            }
        }
        assertTrue("session did not finish", s.finished)
        assertEquals(SessionPhase.DONE, s.phase)
        assertEquals(true, s.lastCorrect)
        assertEquals(15, s.scored)
        assertEquals(15, s.target)
        assertTrue(s.misses >= 1)
        assertTrue("must end on a correct answer", finishedOnCorrect)
        // Input is ignored after finishing
        val fin = s
        assertEquals(fin, e.answer(1))
    }

    @Test
    fun firstQuestionHasNoHintWithoutKnownNeighbor() {
        val e = engine(seed = 1)
        val s = e.start()
        assertTrue(s.introducing)
        assertEquals(null, s.hint)
    }

    @Test
    fun introducingNewFactShowsNeighborHintOnceNeighborIsKnown() {
        val known = Catalog.factId(1, 1)
        val progress = mapOf(
            known to FactProgress(
                factId = known, level = 2, attempts = 2, correct = 2,
                lastSeenAt = t0, nextDueAt = t0 + 2 * day,
            )
        )
        val e = engine(progress = progress, target = 15, seed = 3)
        var s = e.start()
        var checkedNewFact = false
        var guard = 0
        while (!s.finished && guard++ < 100) {
            if (s.phase == SessionPhase.ASK && s.factId == Catalog.factId(1, 2)) {
                assertTrue("1x2 with known 1x1 should be an introduction", s.introducing)
                val hint = requireNotNull(s.hint)
                assertEquals(known, hint.neighborFactId)
                assertTrue(hint.adding)
                assertEquals(Catalog.fact(Catalog.factId(1, 2)).answer, hint.targetRows * hint.cols)
                checkedNewFact = true
            }
            if (s.phase == SessionPhase.ASK && s.factId == known) {
                assertFalse("seen fact should not be an introduction", s.introducing)
                assertEquals(null, s.hint)
            }
            s = when (s.phase) {
                SessionPhase.ASK, SessionPhase.CORRECTING -> correct(e)
                SessionPhase.CORRECT_BRIEF -> e.advance()
                SessionPhase.DONE -> s
            }
        }
        assertTrue("new fact 1x2 should appear in the session", checkedNewFact)
    }

    @Test
    fun missShowsNeighborHintDuringCorrection() {
        val factId = Catalog.factId(7, 4)
        val neighbor = Catalog.factId(7, 3)
        val progress = mapOf(
            factId to FactProgress(
                factId = factId, level = 3, attempts = 4, correct = 4,
                lastSeenAt = t0 - 5 * day, nextDueAt = t0 - day,
            ),
            neighbor to FactProgress(
                factId = neighbor, level = 2, attempts = 2, correct = 2,
                lastSeenAt = t0 - 2 * day, nextDueAt = t0 + 2 * day,
            ),
        )
        val e = engine(progress = progress, target = 4, seed = 5)
        var s = e.start()
        var guard = 0
        while (s.factId != factId && guard++ < 10) {
            s = correct(e)
            if (s.phase == SessionPhase.CORRECT_BRIEF) s = e.advance()
        }
        assertEquals(factId, s.factId)
        assertEquals(null, s.hint)
        s = e.answer(wrong(e))
        assertEquals(SessionPhase.CORRECTING, s.phase)
        val hint = requireNotNull(s.hint)
        assertEquals(neighbor, hint.neighborFactId)
        assertEquals(21, hint.neighborAnswer)
        assertEquals(28, hint.factAnswer)
        assertEquals(3, hint.baseRows)
        assertEquals(7, hint.cols)
        assertTrue(hint.adding)
        // Still shown after another wrong correction attempt
        s = e.answer(wrong(e))
        assertEquals(SessionPhase.CORRECTING, s.phase)
        assertNotNull(s.hint)
        s = correct(e)
        assertEquals(SessionPhase.CORRECT_BRIEF, s.phase)
        assertEquals(null, s.hint)
    }

    @Test
    fun dailyCapAppliesWithinRepeatedFacts() {
        // First session repeats 3 new facts five times each; each can level up only once/day
        val e = engine(seed = 2)
        var s = e.start()
        while (!s.finished) {
            when (s.phase) {
                SessionPhase.ASK, SessionPhase.CORRECTING -> s = correct(e)
                SessionPhase.CORRECT_BRIEF -> s = e.advance()
                SessionPhase.DONE -> Unit
            }
        }
        val levels = e.progressSnapshot().values
        assertEquals(3, levels.size)
        levels.forEach { p ->
            assertEquals(1, p.level)
            assertEquals(5, p.attempts)
            assertEquals(5, p.correct)
        }
        assertEquals(3, s.levelUps)
    }
}

class RaceEngineTest {
    private val t0 = 1_700_000_000_000L
    private val zone = ZoneId.of("UTC")

    private fun unlockedProgress(count: Int = 10, extra: Map<Int, FactProgress> = emptyMap()): Map<Int, FactProgress> {
        var m = extra
        var id = 0
        var added = 0
        while (added < count && id < 99) {
            val f = Catalog.fact(id)
            if (m[id] == null && f.a != f.b) {
                m = m + (id to FactProgress(factId = id, level = 3, attempts = 5, correct = 5, lastSeenAt = t0, nextDueAt = t0 + 4 * Mastery.DAY_MS))
                added++
            }
            id++
        }
        return m
    }

    @Test
    fun unlockNeedsTenFactsAtLevelThree() {
        assertFalse(RaceRules.isUnlocked(unlockedProgress(9)))
        assertEquals(9, RaceRules.level3Count(unlockedProgress(9)))
        assertTrue(RaceRules.isUnlocked(unlockedProgress(10)))
        assertEquals(10, RaceRules.level3Count(unlockedProgress(10)))
        // Level 2 does not count
        val level2 = mapOf(0 to FactProgress(factId = 0, level = 2, attempts = 5, correct = 5))
        assertFalse(RaceRules.isUnlocked(level2))
    }

    @Test
    fun trackIsDeterministicTenQuestionsFromKnownFacts() {
        val p = unlockedProgress(14)
        val t1 = RaceRules.trackFor(p)!!
        val t2 = RaceRules.trackFor(p)!!
        assertEquals(t1, t2)
        assertEquals(10, t1.questionIds.size)
        assertEquals(10, t1.questionIds.toSet().size)
        val known = RaceRules.knownFactIds(p).toSet()
        assertTrue(t1.questionIds.all { it in known })
        assertTrue(t1.key.startsWith("v1:"))

        // Learning one more fact at level 3 creates a new track (new ghost to set)
        val newFactId = Catalog.facts.first { p[it.id] == null && it.a != it.b }.id
        val p2 = p + (newFactId to FactProgress(factId = newFactId, level = 3, attempts = 1, correct = 1, lastSeenAt = t0))
        val t3 = RaceRules.trackFor(p2)!!
        assertTrue(t3.key != t1.key)
        val known2 = RaceRules.knownFactIds(p2).toSet()
        assertEquals(10, t3.questionIds.toSet().size)
        assertTrue(t3.questionIds.all { it in known2 })
    }

    @Test
    fun lockedProgressHasNoTrack() {
        assertEquals(null, RaceRules.trackFor(unlockedProgress(9)))
        assertEquals(null, RaceRules.trackFor(emptyMap()))
    }

    @Test
    fun raceWrongAnswersMustBeCorrectedBeforeAdvancing() {
        var now = t0
        val p = unlockedProgress(10)
        val track = RaceRules.trackFor(p)!!
        val engine = RaceEngine(track, ghost = null, previousAttemptMs = null, clock = { now })
        var s = engine.start()
        val answer = Catalog.fact(track.questionIds[0]).answer
        val wrong = if (answer == 1) 2 else 1
        s = engine.answer(wrong)
        assertEquals(RacePhase.ASK, s.phase)
        assertEquals(0, s.index)
        assertEquals(1, s.wrongCount)
        assertEquals(0, s.splits.size)
        // Repeated wrong still stays
        s = engine.answer(wrong)
        assertEquals(2, s.wrongCount)
        assertEquals(0, s.index)

        now += 1_500
        s = engine.answer(answer)
        assertEquals(RacePhase.CORRECT_BRIEF, s.phase)
        assertEquals(listOf(1_500L), s.splits)
        s = engine.advance()
        assertEquals(1, s.index)
        assertEquals(RacePhase.ASK, s.phase)
    }

    @Test
    fun firstRunRecordsGhostAndLaterRunsRaceIt() {
        var now = t0
        val p = unlockedProgress(10)
        val track = RaceRules.trackFor(p)!!

        // First run: no ghost, 10 x 1s = 10s
        val first = RaceEngine(track, ghost = null, previousAttemptMs = null, clock = { now })
        var s = first.start()
        repeat(10) { i ->
            now += 1_000
            s = first.answer(Catalog.fact(track.questionIds[i]).answer)
            if (i < 9) s = first.advance()
        }
        assertEquals(RacePhase.DONE, s.phase)
        assertTrue(s.ghostSaved)
        assertTrue(s.newBest)
        assertEquals(null, s.beatGhost)
        assertEquals(10_000, s.totalMs)
        assertEquals(10, s.splits.size)
        assertEquals(10_000, s.splits.last())

        val ghost = GhostRun(track.key, s.totalMs, s.splits, s.wrongCount, now)

        // Second run: 800ms per question = 8s -> beats ghost, new best, improves on last run
        val second = RaceEngine(track, ghost = ghost, previousAttemptMs = 10_000, clock = { now })
        var r = second.start()
        repeat(10) { i ->
            now += 800
            r = second.answer(Catalog.fact(track.questionIds[i]).answer)
            if (i < 9) r = second.advance()
        }
        assertEquals(RacePhase.DONE, r.phase)
        assertEquals(true, r.beatGhost)
        assertTrue(r.newBest)
        assertEquals(8_000L, r.totalMs)
        assertEquals(2_000L, r.improvementMs)
        assertFalse(r.ghostSaved)

        // Third run: 12s -> slower than ghost, not a new best, but still a valid finish
        val third = RaceEngine(track, ghost = ghost, previousAttemptMs = 8_000, clock = { now })
        var q = third.start()
        repeat(10) { i ->
            now += 1_200
            q = third.answer(Catalog.fact(track.questionIds[i]).answer)
            if (i < 9) q = third.advance()
        }
        assertEquals(RacePhase.DONE, q.phase)
        assertEquals(false, q.beatGhost)
        assertFalse(q.newBest)
        assertEquals(12_000L, q.totalMs)
        assertEquals(-4_000L, q.improvementMs)
    }

    @Test
    fun ghostFractionInterpolatesSplits() {
        var now = t0
        val track = RaceTrack("k", (0 until 10).map { it })
        val ghost = GhostRun("k", 20_000, listOf(1_000, 2_000, 4_000, 6_000, 8_000, 10_000, 12_000, 14_000, 16_000, 20_000), 0, now)
        val engine = RaceEngine(track, ghost, null, clock = { now })
        engine.start()
        assertEquals(0f, engine.ghostFraction(0), 0.0001f)
        assertEquals(0.05f, engine.ghostFraction(500), 0.0001f) // halfway through first of 10 segments
        assertEquals(0.6f, engine.ghostFraction(10_000), 0.0001f) // six questions done at 10s
        assertEquals(1f, engine.ghostFraction(20_000), 0.0001f)
        assertEquals(1f, engine.ghostFraction(30_000), 0.0001f)
        // No ghost -> 0
        val noGhost = RaceEngine(track, null, null, clock = { now })
        noGhost.start()
        assertEquals(0f, noGhost.ghostFraction(1_000), 0.0001f)
    }
}
