package com.ochedarts.app

import com.ochedarts.app.data.local.MatchEntity
import com.ochedarts.app.data.local.VisitEntity
import com.ochedarts.app.data.repository.computeLifetimeStats
import com.ochedarts.app.domain.engine.DartEngine
import com.ochedarts.app.domain.model.*
import org.junit.Assert.*
import org.junit.Test

class LifetimeStatsTest {
    private val player = Player(1, "A")

    private fun match(id: Long, rule: OutRule) = MatchEntity(
        id = id,
        gameType = GameType.X301.name,
        inRule = InRule.STRAIGHT_IN.name,
        outRule = rule.name,
        format = MatchFormat.FIRST_TO.name,
        setsCount = 1,
        legsCount = 1,
        player1Id = player.id,
        player2Id = 2,
        startingPlayerIndex = 0,
        isCompleted = true,
        winnerPlayerId = player.id,
        player1Legs = 1
    )

    private fun visits(match: MatchEntity): List<VisitEntity> {
        val start = DartEngine.createNewMatch(match.id, match.toGameConfig(), player, Player(2, "B"))
        val afterFirst = requireNotNull(DartEngine.submitVisit(start, 180)).newState
        val afterSecond = requireNotNull(DartEngine.submitVisit(afterFirst, 0)).newState
        val attempts = if (match.outRule == OutRule.DOUBLE_OUT.name) 1 else 0
        val end = requireNotNull(DartEngine.submitVisit(afterSecond, 121, dartsAtDouble = attempts))
        return end.newState.visits.map { VisitEntity.fromDomain(match.id, it) }
    }

    @Test
    fun onlyDoubleOutMatchesContributeToCheckoutRate() {
        val matches = listOf(match(1, OutRule.DOUBLE_OUT), match(2, OutRule.STRAIGHT_OUT))
        val stats = computeLifetimeStats(player, matches, matches.associate { it.id to visits(it) })
        assertEquals(2, stats.matchesWon)
        assertEquals(2, stats.count180)
        assertEquals(1, stats.checkoutsHit)
        assertEquals(1, stats.dartsAtDouble)
        assertEquals(100.0, stats.checkoutPercentage!!, 0.001)
    }

    @Test
    fun straightOutStillCountsHighestFinishWithoutInventingARate() {
        val match = match(1, OutRule.STRAIGHT_OUT)
        val stats = computeLifetimeStats(player, listOf(match), mapOf(match.id to visits(match)))
        assertNull(stats.checkoutPercentage)
        assertEquals(121, stats.highestCheckout)
    }
}
