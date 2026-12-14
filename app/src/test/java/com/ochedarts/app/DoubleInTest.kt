package com.ochedarts.app

import com.ochedarts.app.domain.engine.DartEngine
import com.ochedarts.app.domain.engine.ScoreEvaluation
import com.ochedarts.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class DoubleInTest {
    private val first = Player(1, "A")
    private val second = Player(2, "B")
    private val config = GameConfig(inRule = InRule.DOUBLE_IN)
    private val initial = DartEngine.createNewMatch(1, config, first, second)

    @Test
    fun openingTotalsMatchAllLegalDartCombinations() {
        val doubles = (1..20).map { it * 2 } + 50
        val scores = (1..20).flatMap { listOf(it, it * 2, it * 3) } + listOf(0, 25, 50)
        val possible = mutableSetOf(0)
        for (opening in doubles) {
            for (second in scores) {
                for (third in scores) possible.add(opening + second + third)
            }
        }

        for (score in 0..180) {
            val result = DartEngine.evaluateTurnScore(initial, score)
            assertEquals("Opening score $score", score in possible, result is ScoreEvaluation.Valid)
        }
    }

    @Test
    fun previewIgnoresPointsBeforeOpeningAndMatchesSavedVisit() {
        val darts = listOf(Dart(20, 3), Dart(16, 2))
        assertEquals(501, DartEngine.previewRemaining(initial, darts.take(1)))
        assertEquals(469, DartEngine.previewRemaining(initial, darts))
        val outcome = requireNotNull(DartEngine.submitVisit(initial, 92, darts = darts))
        assertEquals(469, outcome.visit.remainingAfter)
        assertTrue(outcome.newState.players.first().hasOpened)
    }

    @Test
    fun zeroDoesNotOpenButBullAllowsNormalScoringOnNextTurn() {
        val opened = requireNotNull(DartEngine.submitVisit(initial, 50, darts = listOf(Dart.BULLSEYE)))
        val next = requireNotNull(DartEngine.submitVisit(opened.newState, 0)).newState
        assertFalse(next.players[1].hasOpened)
        assertNotNull(DartEngine.submitVisit(next, 180))
    }

    @Test
    fun resumeAndUndoPreserveLegacyOpeningWithoutAllowingNewInvalidScores() {
        assertNull(DartEngine.submitVisit(initial, 159))
        val legacy = requireNotNull(DartEngine.submitVisit(initial, 160)).visit
            .copy(score = 159, enteredScore = 159, remainingAfter = 342)
        val resumed = DartEngine.reconstructMatch(1, config, first, second, 0, listOf(legacy))
        assertEquals(342, resumed.players.first().remaining)
        assertEquals(1, resumed.currentPlayerIndex)
        val next = requireNotNull(DartEngine.submitVisit(resumed, 100))
        assertEquals(resumed, DartEngine.undoLastVisit(next.newState))
    }
}
