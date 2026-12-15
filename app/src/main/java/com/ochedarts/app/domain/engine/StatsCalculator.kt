package com.ochedarts.app.domain.engine

import com.ochedarts.app.domain.model.Player
import com.ochedarts.app.domain.model.PlayerMatchStats
import com.ochedarts.app.domain.model.Visit

/**
 * Pure statistics calculator for both live in-match metrics (3-dart avg, first-9)
 * and full post-match / lifetime player breakdowns.
 */
object StatsCalculator {

    fun calculateLiveAverage(visits: List<Visit>, playerIndex: Int): Double {
        val playerVisits = visits.filter { it.playerIndex == playerIndex }
        val totalDarts = playerVisits.sumOf { it.dartsThrown }
        if (totalDarts == 0) return 0.0
        val totalPoints = playerVisits.sumOf { if (it.isBust) 0 else it.score }
        return (totalPoints.toDouble() / totalDarts.toDouble()) * 3.0
    }

    fun calculateCurrentLegAverage(
        visits: List<Visit>,
        playerIndex: Int,
        setNumber: Int,
        legNumber: Int
    ): Double {
        val legVisits = visits.filter {
            it.playerIndex == playerIndex &&
                it.setNumber == setNumber &&
                it.legNumber == legNumber
        }
        val totalDarts = legVisits.sumOf { it.dartsThrown }
        if (totalDarts == 0) return 0.0
        val totalPoints = legVisits.sumOf { if (it.isBust) 0 else it.score }
        return (totalPoints.toDouble() / totalDarts.toDouble()) * 3.0
    }

    fun calculateFirstNineAverage(visits: List<Visit>, playerIndex: Int): Double {
        val playerVisits = visits.filter { it.playerIndex == playerIndex }
        if (playerVisits.isEmpty()) return 0.0
        // Group by (setNumber, legNumber), take first 3 visits (9 darts) of each leg
        val firstNineVisits = playerVisits
            .groupBy { it.setNumber to it.legNumber }
            .values
            .flatMap { legVisits -> legVisits.sortedBy { it.visitIndex }.take(3) }
        val totalDarts = firstNineVisits.sumOf { it.dartsThrown }
        if (totalDarts == 0) return 0.0
        val totalPoints = firstNineVisits.sumOf { if (it.isBust) 0 else it.score }
        return (totalPoints.toDouble() / totalDarts.toDouble()) * 3.0
    }

    fun calculatePlayerMatchStats(
        player: Player,
        playerIndex: Int,
        setsWon: Int,
        legsWon: Int,
        allMatchVisits: List<Visit>
    ): PlayerMatchStats {
        val visits = allMatchVisits.filter { it.playerIndex == playerIndex }
        val totalDarts = visits.sumOf { it.dartsThrown }
        val totalPoints = visits.sumOf { if (it.isBust) 0 else it.score }
        val threeDartAvg = if (totalDarts > 0) (totalPoints.toDouble() / totalDarts) * 3.0 else 0.0
        val firstNineAvg = calculateFirstNineAverage(allMatchVisits, playerIndex)

        val validScores = visits.filter { !it.isBust }.map { it.score }
        val highestVisit = validScores.maxOrNull() ?: 0
        val checkouts = visits.filter { it.isCheckout }
        val highestCheckout = checkouts.maxOfOrNull { it.score } ?: 0
        val checkoutsHit = checkouts.size
        val dartsAtDouble = visits.sumOf { it.dartsAtDouble }
        val checkoutPct = if (dartsAtDouble > 0) {
            (checkoutsHit.toDouble() / dartsAtDouble.toDouble()) * 100.0
        } else null

        // Fewest darts in any leg won by this player
        val bestLegDarts = visits
            .groupBy { it.setNumber to it.legNumber }
            .values
            .filter { legVisits -> legVisits.any { it.isCheckout } }
            .map { legVisits -> legVisits.sumOf { it.dartsThrown } }
            .minOrNull()

        return PlayerMatchStats(
            player = player,
            setsWon = setsWon,
            legsWon = legsWon,
            threeDartAverage = threeDartAvg,
            firstNineAverage = firstNineAvg,
            highestVisit = highestVisit,
            highestCheckout = highestCheckout,
            checkoutsHit = checkoutsHit,
            dartsAtDouble = dartsAtDouble,
            checkoutPercentage = checkoutPct,
            bestLegDarts = bestLegDarts,
            totalDarts = totalDarts,
            totalPoints = totalPoints,
            count60Plus = validScores.count { it in 60..79 },
            count80Plus = validScores.count { it in 80..99 },
            count100Plus = validScores.count { it in 100..139 },
            count140Plus = validScores.count { it in 140..179 },
            count180 = validScores.count { it == 180 },
            bustCount = visits.count { it.isBust }
        )
    }
}
