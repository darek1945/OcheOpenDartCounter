package com.ochedarts.app.domain.engine

import com.ochedarts.app.domain.model.*

sealed class ScoreEvaluation {
    data class Valid(
        val score: Int,
        val remainingAfter: Int,
        val isBust: Boolean,
        val isCheckout: Boolean
    ) : ScoreEvaluation()

    data class Invalid(val reason: String) : ScoreEvaluation()
}

data class VisitOutcome(
    val newState: MatchState,
    val visit: Visit,
    val legWon: Boolean,
    val setWon: Boolean,
    val matchWon: Boolean
)

/**
 * Pure, deterministic 1v1 Darts rules engine (301 / 501).
 * Handles Straight/Double In, Straight/Double Out, Sets & Legs, First To / Best Of,
 * standard tournament starter alternation, per-turn and per-dart submission, full Undo, and replay from DB.
 */
object DartEngine {

    val IMPOSSIBLE_TURN_SCORES = setOf(163, 166, 169, 172, 173, 175, 176, 178, 179)

    fun isValidTurnScore(score: Int): Boolean =
        score in 0..180 && score !in IMPOSSIBLE_TURN_SCORES

    fun createNewMatch(
        matchId: Long = 0,
        config: GameConfig,
        player1: Player,
        player2: Player,
        startingPlayerIndex: Int = 0
    ): MatchState {
        val starter = startingPlayerIndex.coerceIn(0, 1)
        val opened = config.inRule == InRule.STRAIGHT_IN
        return MatchState(
            matchId = matchId,
            config = config,
            players = listOf(
                PlayerBoardState(
                    player = player1,
                    remaining = config.gameType.startScore,
                    hasOpened = opened
                ),
                PlayerBoardState(
                    player = player2,
                    remaining = config.gameType.startScore,
                    hasOpened = opened
                )
            ),
            currentPlayerIndex = starter,
            currentSetNumber = 1,
            currentLegNumber = 1,
            setStarterIndex = starter,
            legStarterIndex = starter,
            startingPlayerIndex = starter,
            visits = emptyList(),
            winnerIndex = null
        )
    }

    fun switchStarter(state: MatchState): MatchState {
        if (!state.canSwitchStarter) return state
        val nextStarter = 1 - state.startingPlayerIndex
        return state.copy(
            currentPlayerIndex = nextStarter,
            setStarterIndex = nextStarter,
            legStarterIndex = nextStarter,
            startingPlayerIndex = nextStarter
        )
    }

    /**
     * Evaluates a turn score before committing (useful to decide whether to show the
     * checkout / darts-at-double prompt).
     */
    fun evaluateTurnScore(state: MatchState, rawScore: Int): ScoreEvaluation {
        if (state.isFinished) return ScoreEvaluation.Invalid("Match is already finished")
        if (!isValidTurnScore(rawScore)) return ScoreEvaluation.Invalid("Impossible 3-dart score: $rawScore")

        val active = state.activePlayer
        // Reversing a legal opening gives a legal double finish with the same total.
        if (!active.hasOpened && rawScore > 0 &&
            !CheckoutCalculator.isCheckoutPossible(rawScore, OutRule.DOUBLE_OUT)
        ) {
            return ScoreEvaluation.Invalid("Cannot open with $rawScore in Double In")
        }

        val after = active.remaining - rawScore
        return when (state.config.outRule) {
            OutRule.DOUBLE_OUT -> when {
                after < 0 || after == 1 -> ScoreEvaluation.Valid(
                    score = 0,
                    remainingAfter = active.remaining,
                    isBust = true,
                    isCheckout = false
                )
                after == 0 -> {
                    if (!CheckoutCalculator.isCheckoutPossible(active.remaining, OutRule.DOUBLE_OUT)) {
                        ScoreEvaluation.Invalid("${active.remaining} cannot be checked out on a double")
                    } else {
                        ScoreEvaluation.Valid(
                            score = rawScore,
                            remainingAfter = 0,
                            isBust = false,
                            isCheckout = true
                        )
                    }
                }
                else -> ScoreEvaluation.Valid(
                    score = rawScore,
                    remainingAfter = after,
                    isBust = false,
                    isCheckout = false
                )
            }
            OutRule.STRAIGHT_OUT -> when {
                after < 0 -> ScoreEvaluation.Valid(
                    score = 0,
                    remainingAfter = active.remaining,
                    isBust = true,
                    isCheckout = false
                )
                after == 0 -> ScoreEvaluation.Valid(
                    score = rawScore,
                    remainingAfter = 0,
                    isBust = false,
                    isCheckout = true
                )
                else -> ScoreEvaluation.Valid(
                    score = rawScore,
                    remainingAfter = after,
                    isBust = false,
                    isCheckout = false
                )
            }
        }
    }

    /**
     * Evaluates a sequence of 1..3 individual darts (Per-Dart S/D/T mode), automatically
     * validating Double-In, Double-Out, bust mid-visit, and counting darts at double.
     */
    fun evaluateDarts(state: MatchState, darts: List<Dart>): Pair<ScoreEvaluation, Int> {
        if (state.isFinished) return ScoreEvaluation.Invalid("Match is already finished") to 0
        if (darts.isEmpty() || darts.size > 3) return ScoreEvaluation.Invalid("Enter 1 to 3 darts") to 0

        val active = state.activePlayer
        var remaining = active.remaining
        var opened = active.hasOpened
        var totalScored = 0
        var dartsAtDouble = 0

        for (dart in darts) {
            // Check if this dart was an attempt at double (when remaining is a 1-dart double finish)
            if (state.config.outRule == OutRule.DOUBLE_OUT && opened && isOneDartDoubleFinish(remaining)) {
                dartsAtDouble++
            }

            if (!opened) {
                if (dart.isDouble) {
                    opened = true
                } else {
                    // Doesn't score until a double is hit
                    continue
                }
            }

            val nextRemaining = remaining - dart.points
            if (state.config.outRule == OutRule.DOUBLE_OUT) {
                when {
                    nextRemaining < 0 || nextRemaining == 1 -> {
                        return ScoreEvaluation.Valid(
                            score = 0,
                            remainingAfter = active.remaining,
                            isBust = true,
                            isCheckout = false
                        ) to dartsAtDouble
                    }
                    nextRemaining == 0 -> {
                        return if (dart.isDouble) {
                            ScoreEvaluation.Valid(
                                score = totalScored + dart.points,
                                remainingAfter = 0,
                                isBust = false,
                                isCheckout = true
                            ) to dartsAtDouble
                        } else {
                            ScoreEvaluation.Valid(
                                score = 0,
                                remainingAfter = active.remaining,
                                isBust = true,
                                isCheckout = false
                            ) to dartsAtDouble
                        }
                    }
                    else -> {
                        remaining = nextRemaining
                        totalScored += dart.points
                    }
                }
            } else {
                when {
                    nextRemaining < 0 -> {
                        return ScoreEvaluation.Valid(
                            score = 0,
                            remainingAfter = active.remaining,
                            isBust = true,
                            isCheckout = false
                        ) to dartsAtDouble
                    }
                    nextRemaining == 0 -> {
                        return ScoreEvaluation.Valid(
                            score = totalScored + dart.points,
                            remainingAfter = 0,
                            isBust = false,
                            isCheckout = true
                        ) to dartsAtDouble
                    }
                    else -> {
                        remaining = nextRemaining
                        totalScored += dart.points
                    }
                }
            }
        }

        return ScoreEvaluation.Valid(
            score = totalScored,
            remainingAfter = remaining,
            isBust = false,
            isCheckout = false
        ) to dartsAtDouble
    }

    fun isOneDartDoubleFinish(remaining: Int): Boolean =
        remaining == 50 || (remaining in 2..40 && remaining % 2 == 0)

    fun previewRemaining(state: MatchState, pendingDarts: List<Dart>): Int {
        if (pendingDarts.isEmpty()) return state.activePlayer.remaining
        val evaluation = evaluateDarts(state, pendingDarts).first
        return (evaluation as? ScoreEvaluation.Valid)?.remainingAfter ?: state.activePlayer.remaining
    }

    /**
     * Returns true if a non-finishing visit in Turn-Score mode could reasonably have included
     * attempts at a double (used to optionally prompt "Darts at double?" in Turn mode).
     */
    fun couldHaveAttemptedDouble(
        remainingBefore: Int,
        remainingAfter: Int,
        outRule: OutRule
    ): Boolean {
        if (outRule != OutRule.DOUBLE_OUT) return false
        return remainingBefore <= 170 &&
            remainingBefore !in CheckoutCalculator.IMPOSSIBLE_DOUBLE_OUT_SCORES &&
            (isOneDartDoubleFinish(remainingBefore) || remainingAfter <= 50)
    }

    /**
     * Converts a "Remaining" target (like the POZOSTAŁO button) into a turn score.
     */
    fun remainingToTurnScore(currentRemaining: Int, targetRemaining: Int): Int? {
        if (targetRemaining < 0 || targetRemaining > currentRemaining) return null
        val diff = currentRemaining - targetRemaining
        return if (isValidTurnScore(diff)) diff else null
    }

    /**
     * Commits a visit (from either Turn-Score or Per-Dart mode) and advances leg / set / match state.
     */
    fun submitVisit(
        state: MatchState,
        enteredScore: Int,
        dartsThrown: Int = 3,
        dartsAtDouble: Int = 0,
        darts: List<Dart>? = null,
        timestamp: Long = System.currentTimeMillis()
    ): VisitOutcome? {
        val evaluation = if (!darts.isNullOrEmpty()) {
            evaluateDarts(state, darts).first
        } else {
            evaluateTurnScore(state, enteredScore)
        }
        val valid = evaluation as? ScoreEvaluation.Valid ?: return null

        val pIdx = state.currentPlayerIndex
        val active = state.players[pIdx]
        val clampedDartsThrown = if (valid.isCheckout) dartsThrown.coerceIn(1, 3) else 3
        val clampedDartsAtDouble = dartsAtDouble.coerceIn(0, clampedDartsThrown)

        val visit = Visit(
            visitIndex = state.visits.size,
            playerIndex = pIdx,
            playerId = active.player.id,
            setNumber = state.currentSetNumber,
            legNumber = state.currentLegNumber,
            score = valid.score,
            enteredScore = enteredScore,
            remainingBefore = active.remaining,
            remainingAfter = valid.remainingAfter,
            dartsThrown = clampedDartsThrown,
            dartsAtDouble = clampedDartsAtDouble,
            isBust = valid.isBust,
            isCheckout = valid.isCheckout,
            darts = darts,
            timestamp = timestamp
        )

        return applyVisit(state, visit)
    }

    // Stored visits already contain the adjudicated result, even for older rule versions.
    private fun applyVisit(state: MatchState, visit: Visit): VisitOutcome {
        val pIdx = state.currentPlayerIndex
        val active = state.activePlayer
        val updatedVisits = state.visits + visit
        val openedNow = active.hasOpened || (!visit.isBust && visit.score > 0)

        if (!visit.isCheckout) {
            val updatedPlayers = state.players.mapIndexed { idx, p ->
                if (idx == pIdx) {
                    p.copy(
                        remaining = visit.remainingAfter,
                        hasOpened = openedNow,
                        dartsInCurrentLeg = p.dartsInCurrentLeg + visit.dartsThrown,
                        lastVisitScore = if (visit.isBust) 0 else visit.score,
                        lastVisitWasBust = visit.isBust
                    )
                } else p
            }
            val nextState = state.copy(
                players = updatedPlayers,
                currentPlayerIndex = 1 - pIdx,
                visits = updatedVisits
            )
            return VisitOutcome(nextState, visit, legWon = false, setWon = false, matchWon = false)
        }

        // Checkout! Player pIdx wins the leg.
        val newLegsInSet = active.legsWonInSet + 1
        val newTotalLegs = active.totalLegsWon + 1
        val setWon = newLegsInSet >= state.config.legsToWinSet
        val newSetsWon = if (setWon) active.setsWon + 1 else active.setsWon
        val matchWon = newSetsWon >= state.config.setsToWin

        if (matchWon) {
            val finalPlayers = state.players.mapIndexed { idx, p ->
                if (idx == pIdx) {
                    p.copy(
                        remaining = 0,
                        setsWon = newSetsWon,
                        legsWonInSet = newLegsInSet,
                        totalLegsWon = newTotalLegs,
                        hasOpened = true,
                        dartsInCurrentLeg = p.dartsInCurrentLeg + visit.dartsThrown,
                        lastVisitScore = visit.score,
                        lastVisitWasBust = false
                    )
                } else p
            }
            val nextState = state.copy(
                players = finalPlayers,
                visits = updatedVisits,
                winnerIndex = pIdx
            )
            return VisitOutcome(nextState, visit, legWon = true, setWon = setWon, matchWon = true)
        }

        // Start next leg (and possibly next set) with standard tournament starter alternation
        val nextSetNumber = if (setWon) state.currentSetNumber + 1 else state.currentSetNumber
        val nextLegNumber = if (setWon) 1 else state.currentLegNumber + 1
        val nextSetStarter = if (setWon) 1 - state.setStarterIndex else state.setStarterIndex
        val nextLegStarter = if (setWon) nextSetStarter else 1 - state.legStarterIndex
        val defaultOpened = state.config.inRule == InRule.STRAIGHT_IN

        val resetPlayers = state.players.mapIndexed { idx, p ->
            val updatedSets = if (idx == pIdx) newSetsWon else p.setsWon
            val updatedLegsInSet = when {
                setWon -> 0
                idx == pIdx -> newLegsInSet
                else -> p.legsWonInSet
            }
            val updatedTotalLegs = if (idx == pIdx) newTotalLegs else p.totalLegsWon
            p.copy(
                remaining = state.config.gameType.startScore,
                setsWon = updatedSets,
                legsWonInSet = updatedLegsInSet,
                totalLegsWon = updatedTotalLegs,
                hasOpened = defaultOpened,
                dartsInCurrentLeg = 0,
                lastVisitScore = null,
                lastVisitWasBust = false
            )
        }

        val nextState = state.copy(
            players = resetPlayers,
            currentPlayerIndex = nextLegStarter,
            currentSetNumber = nextSetNumber,
            currentLegNumber = nextLegNumber,
            setStarterIndex = nextSetStarter,
            legStarterIndex = nextLegStarter,
            visits = updatedVisits
        )
        return VisitOutcome(nextState, visit, legWon = true, setWon = setWon, matchWon = false)
    }

    /**
     * Undoes the most recent visit cleanly (even across leg and set boundaries)
     * by replaying visits[0..last-1] deterministically.
     */
    fun undoLastVisit(state: MatchState): MatchState {
        if (state.visits.isEmpty()) return state
        return reconstructMatch(
            matchId = state.matchId,
            config = state.config,
            player1 = state.players[0].player,
            player2 = state.players[1].player,
            startingPlayerIndex = state.startingPlayerIndex,
            visits = state.visits.dropLast(1)
        )
    }

    /**
     * Reconstructs exact MatchState from saved DB visits (used for Resume Match & Undo).
     */
    fun reconstructMatch(
        matchId: Long,
        config: GameConfig,
        player1: Player,
        player2: Player,
        startingPlayerIndex: Int,
        visits: List<Visit>
    ): MatchState {
        var state = createNewMatch(
            matchId = matchId,
            config = config,
            player1 = player1,
            player2 = player2,
            startingPlayerIndex = startingPlayerIndex
        )
        for (visit in visits.sortedBy { it.visitIndex }) {
            state = applyVisit(state, visit).newState
        }
        return state
    }
}
