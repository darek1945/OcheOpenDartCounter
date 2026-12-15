package com.ochedarts.app

import com.ochedarts.app.domain.engine.CheckoutCalculator
import com.ochedarts.app.domain.engine.DartEngine
import com.ochedarts.app.domain.engine.ScoreEvaluation
import com.ochedarts.app.domain.engine.StatsCalculator
import com.ochedarts.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class DartEngineTest {

    private val p1 = Player(id = 1, name = "Jan")
    private val p2 = Player(id = 2, name = "Wlad")

    @Test
    fun impossibleTurnScoresAreRejected() {
        for (impossible in listOf(-1, 163, 166, 169, 172, 173, 175, 176, 178, 179, 181)) {
            assertFalse("Expected $impossible to be invalid", DartEngine.isValidTurnScore(impossible))
        }
        for (valid in listOf(0, 1, 26, 41, 45, 60, 85, 100, 140, 170, 171, 174, 177, 180)) {
            assertTrue("Expected $valid to be valid", DartEngine.isValidTurnScore(valid))
        }
    }

    @Test
    fun doubleOutBustsOnRemainingOneOrNegative() {
        var state = DartEngine.createNewMatch(
            config = GameConfig(GameType.X301, InRule.STRAIGHT_IN, OutRule.DOUBLE_OUT, MatchFormat.FIRST_TO, 1, 1),
            player1 = p1,
            player2 = p2
        )
        // Take P1 down to 41
        state = DartEngine.submitVisit(state, 180)!!.newState // P1 -> 121
        state = DartEngine.submitVisit(state, 60)!!.newState  // P2 -> 241
        state = DartEngine.submitVisit(state, 80)!!.newState  // P1 -> 41
        state = DartEngine.submitVisit(state, 60)!!.newState  // P2 -> 181

        // P1 throws 40 -> remaining 1 -> BUST!
        val bustOutcome = DartEngine.submitVisit(state, 40)!!
        assertTrue(bustOutcome.visit.isBust)
        assertEquals(0, bustOutcome.visit.score)
        assertEquals(41, bustOutcome.newState.players[0].remaining)
        assertEquals(1, bustOutcome.newState.currentPlayerIndex)
    }

    @Test
    fun nineDarter501AndStatsAccuracy() {
        var state = DartEngine.createNewMatch(
            config = GameConfig(GameType.X501, InRule.STRAIGHT_IN, OutRule.DOUBLE_OUT, MatchFormat.FIRST_TO, 1, 1),
            player1 = p1,
            player2 = p2
        )
        state = DartEngine.submitVisit(state, 180)!!.newState // P1 -> 321
        state = DartEngine.submitVisit(state, 60)!!.newState  // P2 -> 441
        state = DartEngine.submitVisit(state, 180)!!.newState // P1 -> 141
        state = DartEngine.submitVisit(state, 60)!!.newState  // P2 -> 381

        val winOutcome = DartEngine.submitVisit(state, 141, dartsThrown = 3, dartsAtDouble = 1)!!
        assertTrue(winOutcome.legWon)
        assertTrue(winOutcome.matchWon)
        assertEquals(0, winOutcome.newState.winnerIndex)

        val stats = StatsCalculator.calculatePlayerMatchStats(
            player = p1,
            playerIndex = 0,
            setsWon = winOutcome.newState.players[0].setsWon,
            legsWon = winOutcome.newState.players[0].totalLegsWon,
            allMatchVisits = winOutcome.newState.visits
        )
        assertEquals(167.0, stats.threeDartAverage, 0.01)
        assertEquals(167.0, stats.firstNineAverage, 0.01)
        assertEquals(9, stats.bestLegDarts)
        assertEquals(141, stats.highestCheckout)
        assertEquals(2, stats.count180)
        assertEquals(100.0, stats.checkoutPercentage!!, 0.01)
    }

    @Test
    fun setsAndLegsBestOfWithStarterAlternationAndUndoAcrossLegBoundary() {
        val config = GameConfig(
            gameType = GameType.X301,
            format = MatchFormat.BEST_OF,
            setsCount = 3, // Best of 3 sets -> 2 sets to win
            legsCount = 3  // Best of 3 legs per set -> 2 legs to win a set
        )
        var state = DartEngine.createNewMatch(config = config, player1 = p1, player2 = p2, startingPlayerIndex = 0)
        assertEquals(2, config.setsToWin)
        assertEquals(2, config.legsToWinSet)

        // Leg 1 of Set 1: P1 starts, P1 wins in 6 darts (180 + 121)
        state = DartEngine.submitVisit(state, 180)!!.newState
        state = DartEngine.submitVisit(state, 60)!!.newState
        val leg1 = DartEngine.submitVisit(state, 121, dartsThrown = 3, dartsAtDouble = 1)!!
        assertTrue(leg1.legWon)
        assertFalse(leg1.setWon)
        state = leg1.newState

        // Leg 2 of Set 1 should start with P2!
        assertEquals(1, state.currentPlayerIndex)
        assertEquals(1, state.players[0].legsWonInSet)
        assertEquals(0, state.players[1].legsWonInSet)
        assertEquals(301, state.players[0].remaining)

        // Undo across leg boundary restores Leg 1 with P1 on 121!
        val undone = DartEngine.undoLastVisit(state)
        assertEquals(0, undone.currentPlayerIndex)
        assertEquals(121, undone.players[0].remaining)
        assertEquals(0, undone.players[0].legsWonInSet)
    }

    @Test
    fun currentLegAverageResetsEachLegWhileMatchAverageCumulates() {
        val config = GameConfig(GameType.X301, format = MatchFormat.FIRST_TO, setsCount = 1, legsCount = 2)
        var state = DartEngine.createNewMatch(config = config, player1 = p1, player2 = p2, startingPlayerIndex = 0)
        // Leg 1: P1 wins in 6 darts (180 + 121 -> avg 150.5)
        state = DartEngine.submitVisit(state, 180)!!.newState
        state = DartEngine.submitVisit(state, 60)!!.newState
        state = DartEngine.submitVisit(state, 121, dartsThrown = 3, dartsAtDouble = 1)!!.newState

        // Start of Leg 2: Leg avg is 0.0 for both, Match avg preserves Leg 1
        assertEquals(0.0, StatsCalculator.calculateCurrentLegAverage(state.visits, 0, state.currentSetNumber, state.currentLegNumber), 0.01)
        assertEquals(150.5, StatsCalculator.calculateLiveAverage(state.visits, 0), 0.01)

        // Leg 2: P2 starts with 45, P1 throws 21 -> P1's Leg avg MUST be 21.0, Match avg = (322/9)*3 = 107.33
        state = DartEngine.submitVisit(state, 45)!!.newState
        state = DartEngine.submitVisit(state, 21)!!.newState
        assertEquals(21.0, StatsCalculator.calculateCurrentLegAverage(state.visits, 0, state.currentSetNumber, state.currentLegNumber), 0.01)
        assertEquals(107.33, StatsCalculator.calculateLiveAverage(state.visits, 0), 0.05)
    }

    @Test
    fun perDartModeDetectsNonDoubleCheckoutAsBustAndCountsDoubleAttempts() {
        var state = DartEngine.createNewMatch(
            config = GameConfig(GameType.X301, InRule.STRAIGHT_IN, OutRule.DOUBLE_OUT, MatchFormat.FIRST_TO, 1, 1),
            player1 = p1,
            player2 = p2
        )
        // Take P1 to 32
        state = DartEngine.submitVisit(state, 180)!!.newState
        state = DartEngine.submitVisit(state, 0)!!.newState
        state = DartEngine.submitVisit(state, 89)!!.newState
        state = DartEngine.submitVisit(state, 0)!!.newState
        assertEquals(32, state.players[0].remaining)

        // Miss D16, hit S16 (leaves 16), hit S16 (0, not double -> BUST!)
        val darts = listOf(Dart.MISS, Dart(16, 1), Dart(16, 1))
        val (eval, dartsAtDouble) = DartEngine.evaluateDarts(state, darts)
        assertTrue(eval is ScoreEvaluation.Valid && eval.isBust)
        assertEquals(3, dartsAtDouble) // 32 -> 32 -> 16, all 3 were on a 1-dart double finish!

        // Now hit D16 on first dart
        val (winEval, winDoubles) = DartEngine.evaluateDarts(state, listOf(Dart(16, 2)))
        assertTrue(winEval is ScoreEvaluation.Valid && winEval.isCheckout && !winEval.isBust)
        assertEquals(1, winDoubles)
    }

    @Test
    fun checkoutChartCoverageAndMinDarts() {
        assertEquals(listOf("T20", "T20", "BULL"), CheckoutCalculator.suggest(170, OutRule.DOUBLE_OUT))
        assertNull(CheckoutCalculator.suggest(169, OutRule.DOUBLE_OUT))
        assertEquals(1, CheckoutCalculator.minDartsForCheckout(40, OutRule.DOUBLE_OUT))
        assertEquals(1, CheckoutCalculator.minDartsForCheckout(50, OutRule.DOUBLE_OUT))
        assertEquals(2, CheckoutCalculator.minDartsForCheckout(100, OutRule.DOUBLE_OUT))
        assertEquals(3, CheckoutCalculator.minDartsForCheckout(141, OutRule.DOUBLE_OUT))
        assertEquals(3, CheckoutCalculator.minDartsForCheckout(99, OutRule.DOUBLE_OUT))
        // Every possible score 2..170 should have a valid suggestion whose sum equals the score
        for (score in 2..170) {
            if (score in CheckoutCalculator.IMPOSSIBLE_DOUBLE_OUT_SCORES) {
                assertNull(CheckoutCalculator.suggest(score, OutRule.DOUBLE_OUT))
            } else {
                val route = CheckoutCalculator.suggest(score, OutRule.DOUBLE_OUT)
                assertNotNull("Missing checkout route for $score", route)
                val sum = route!!.sumOf { token ->
                    when {
                        token == "BULL" -> 50
                        token == "25" -> 25
                        token.startsWith("T") -> token.drop(1).toInt() * 3
                        token.startsWith("D") -> token.drop(1).toInt() * 2
                        else -> token.toInt()
                    }
                }
                assertEquals("Checkout route $route doesn't sum to $score", score, sum)
                val last = route.last()
                assertTrue("Checkout $score route $route must end on a double", last == "BULL" || last.startsWith("D"))
            }
        }
    }
}
