package com.ochedarts.app.data.repository

import com.ochedarts.app.data.local.MatchEntity
import com.ochedarts.app.data.local.VisitEntity
import com.ochedarts.app.domain.model.OutRule
import com.ochedarts.app.domain.model.Player
import com.ochedarts.app.domain.model.PlayerLifetimeStats

internal fun computeLifetimeStats(
    player: Player,
    completedMatches: List<MatchEntity>,
    visitsByMatch: Map<Long, List<VisitEntity>>
): PlayerLifetimeStats {
    val playerMatches = completedMatches.filter { it.player1Id == player.id || it.player2Id == player.id }
    val matchesPlayed = playerMatches.size
    val matchesWon = playerMatches.count { it.winnerPlayerId == player.id }
    val matchesLost = matchesPlayed - matchesWon

    var legsWon = 0
    var legsPlayed = 0
    var totalDarts = 0
    var totalPoints = 0
    var firstNineDarts = 0
    var firstNinePoints = 0
    var highestVisit = 0
    var highestCheckout = 0
    var checkoutsHit = 0
    var dartsAtDouble = 0
    var bestLegDarts: Int? = null
    var count100Plus = 0
    var count140Plus = 0
    var count180 = 0

    for (match in playerMatches) {
        val isP1 = match.player1Id == player.id
        legsWon += if (isP1) match.player1Legs else match.player2Legs
        legsPlayed += match.player1Legs + match.player2Legs

        val myVisits = visitsByMatch[match.id].orEmpty()
            .filter { it.playerId == player.id }
            .map { it.toDomain() }

        totalDarts += myVisits.sumOf { it.dartsThrown }
        totalPoints += myVisits.sumOf { if (it.isBust) 0 else it.score }

        val byLeg = myVisits.groupBy { it.setNumber to it.legNumber }.values
        for (legVisits in byLeg) {
            val sorted = legVisits.sortedBy { it.visitIndex }
            val f9 = sorted.take(3)
            firstNineDarts += f9.sumOf { it.dartsThrown }
            firstNinePoints += f9.sumOf { if (it.isBust) 0 else it.score }
            if (sorted.any { it.isCheckout }) {
                val legDarts = sorted.sumOf { it.dartsThrown }
                bestLegDarts = if (bestLegDarts == null) legDarts else minOf(bestLegDarts, legDarts)
            }
        }

        if (match.outRule == OutRule.DOUBLE_OUT.name) {
            dartsAtDouble += myVisits.sumOf { it.dartsAtDouble }
            checkoutsHit += myVisits.count { it.isCheckout }
        }

        for (v in myVisits) {
            if (!v.isBust) {
                if (v.score > highestVisit) highestVisit = v.score
                if (v.score == 180) count180++
                else if (v.score >= 140) count140Plus++
                else if (v.score >= 100) count100Plus++
            }
            if (v.isCheckout) {
                if (v.score > highestCheckout) highestCheckout = v.score
            }
        }
    }

    val winRate = if (matchesPlayed > 0) (matchesWon.toDouble() / matchesPlayed) * 100.0 else 0.0
    val threeDartAvg = if (totalDarts > 0) (totalPoints.toDouble() / totalDarts) * 3.0 else 0.0
    val firstNineAvg = if (firstNineDarts > 0) (firstNinePoints.toDouble() / firstNineDarts) * 3.0 else 0.0
    val checkoutPct = if (dartsAtDouble > 0) (checkoutsHit.toDouble() / dartsAtDouble) * 100.0 else null

    return PlayerLifetimeStats(
        player = player,
        matchesPlayed = matchesPlayed,
        matchesWon = matchesWon,
        matchesLost = matchesLost,
        legsWon = legsWon,
        legsPlayed = legsPlayed,
        winRate = winRate,
        threeDartAverage = threeDartAvg,
        firstNineAverage = firstNineAvg,
        highestVisit = highestVisit,
        highestCheckout = highestCheckout,
        checkoutsHit = checkoutsHit,
        dartsAtDouble = dartsAtDouble,
        checkoutPercentage = checkoutPct,
        bestLegDarts = bestLegDarts,
        totalDarts = totalDarts,
        count100Plus = count100Plus,
        count140Plus = count140Plus,
        count180 = count180
    )
}
