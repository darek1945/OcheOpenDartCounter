package com.ochedarts.app.data.repository

import androidx.room.withTransaction
import com.ochedarts.app.data.local.*
import com.ochedarts.app.domain.engine.DartEngine
import com.ochedarts.app.domain.engine.StatsCalculator
import com.ochedarts.app.domain.model.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class OcheRepository(private val db: OcheDatabase) {

    private val playerDao = db.playerDao()
    private val matchDao = db.matchDao()
    private val visitDao = db.visitDao()

    val avatarPalette: List<Long> = listOf(
        0xFF22C55E, // Emerald
        0xFF3B82F6, // Royal Blue
        0xFFF59E0B, // Amber
        0xFFEF4444, // Crimson
        0xFFA855F7, // Purple
        0xFF06B6D4, // Cyan
        0xFFEC4899, // Pink
        0xFF84CC16  // Lime
    )

    suspend fun ensureDefaultPlayers() {
        if (playerDao.countAll() == 0) {
            playerDao.insert(PlayerEntity(name = "Player 1", avatarColorHex = avatarPalette[0]))
            playerDao.insert(PlayerEntity(name = "Player 2", avatarColorHex = avatarPalette[1]))
        }
    }

    fun observeActivePlayers(): Flow<List<Player>> =
        playerDao.observeActivePlayers().map { list -> list.map { it.toDomain() } }

    suspend fun addPlayer(name: String, colorHex: Long): Long {
        val clean = name.trim()
        require(clean.isNotEmpty()) { "Player name cannot be empty" }
        return playerDao.insert(PlayerEntity(name = clean, avatarColorHex = colorHex))
    }

    suspend fun updatePlayer(player: Player) {
        val existing = playerDao.getById(player.id) ?: return
        playerDao.update(
            existing.copy(
                name = player.name.trim(),
                avatarColorHex = player.avatarColorHex
            )
        )
    }

    suspend fun removePlayer(playerId: Long) {
        val matchCount = playerDao.matchCountForPlayer(playerId)
        if (matchCount > 0) {
            playerDao.archive(playerId)
        } else {
            playerDao.deleteById(playerId)
        }
    }

    suspend fun createMatch(
        config: GameConfig,
        player1: Player,
        player2: Player,
        startingPlayerIndex: Int = 0
    ): Long {
        return matchDao.insert(
            MatchEntity(
                gameType = config.gameType.name,
                inRule = config.inRule.name,
                outRule = config.outRule.name,
                format = config.format.name,
                setsCount = config.setsCount,
                legsCount = config.legsCount,
                player1Id = player1.id,
                player2Id = player2.id,
                startingPlayerIndex = startingPlayerIndex
            )
        )
    }

    suspend fun persistVisit(state: MatchState, newVisit: Visit) {
        db.withTransaction {
            val match = matchDao.getById(state.matchId) ?: return@withTransaction
            visitDao.insert(VisitEntity.fromDomain(state.matchId, newVisit))
            updateMatchHeader(match, state)
        }
    }

    suspend fun persistUndo(state: MatchState) {
        db.withTransaction {
            val match = matchDao.getById(state.matchId) ?: return@withTransaction
            visitDao.deleteLastVisit(state.matchId)
            updateMatchHeader(match, state)
        }
    }

    suspend fun persistStarterChange(state: MatchState) {
        val match = matchDao.getById(state.matchId) ?: return
        matchDao.update(match.copy(startingPlayerIndex = state.startingPlayerIndex))
    }

    private suspend fun updateMatchHeader(existing: MatchEntity, state: MatchState) {
        val winnerId = state.winnerIndex?.let { state.players[it].player.id }
        val completed = state.isFinished
        matchDao.update(
            existing.copy(
                startingPlayerIndex = state.startingPlayerIndex,
                player1Sets = state.players[0].setsWon,
                player2Sets = state.players[1].setsWon,
                player1Legs = state.players[0].totalLegsWon,
                player2Legs = state.players[1].totalLegsWon,
                winnerPlayerId = winnerId,
                isCompleted = completed,
                finishedAt = if (completed) (existing.finishedAt ?: System.currentTimeMillis()) else null
            )
        )
    }

    suspend fun loadMatchState(matchId: Long): MatchState? {
        val match = matchDao.getById(matchId) ?: return null
        val p1 = playerDao.getById(match.player1Id)?.toDomain() ?: return null
        val p2 = playerDao.getById(match.player2Id)?.toDomain() ?: return null
        val visits = visitDao.getVisitsForMatch(matchId).map { it.toDomain() }
        return DartEngine.reconstructMatch(
            matchId = match.id,
            config = match.toGameConfig(),
            player1 = p1,
            player2 = p2,
            startingPlayerIndex = match.startingPlayerIndex,
            visits = visits
        )
    }

    suspend fun deleteMatch(matchId: Long) {
        matchDao.deleteById(matchId)
    }

    fun observeLatestIncompleteMatch(): Flow<MatchSummary?> {
        return observeMatchSummaries().map { list ->
            list.firstOrNull { !it.isCompleted && it.totalVisits > 0 }
        }
    }

    suspend fun getMatchSummary(matchId: Long): MatchSummary? {
        val match = matchDao.getById(matchId) ?: return null
        val p1 = playerDao.getById(match.player1Id)?.toDomain() ?: return null
        val p2 = playerDao.getById(match.player2Id)?.toDomain() ?: return null
        val visits = visitDao.getVisitsForMatch(matchId).map { it.toDomain() }
        return buildSummary(match, p1, p2, visits)
    }

    fun observeMatchSummaries(): Flow<List<MatchSummary>> {
        return combine(
            playerDao.observeAllPlayers(),
            matchDao.observeAllMatches(),
            visitDao.observeAllVisits()
        ) { players, matches, visits ->
            val playerMap = players.associate { it.id to it.toDomain() }
            val visitsByMatch = visits.groupBy { it.matchId }
            matches.mapNotNull { match ->
                val p1 = playerMap[match.player1Id] ?: return@mapNotNull null
                val p2 = playerMap[match.player2Id] ?: return@mapNotNull null
                val matchVisits = visitsByMatch[match.id].orEmpty().map { it.toDomain() }
                buildSummary(match, p1, p2, matchVisits)
            }
        }
    }

    private fun buildSummary(
        match: MatchEntity,
        p1: Player,
        p2: Player,
        visits: List<Visit>
    ): MatchSummary {
        val p1Stats = StatsCalculator.calculatePlayerMatchStats(
            player = p1,
            playerIndex = 0,
            setsWon = match.player1Sets,
            legsWon = match.player1Legs,
            allMatchVisits = visits
        )
        val p2Stats = StatsCalculator.calculatePlayerMatchStats(
            player = p2,
            playerIndex = 1,
            setsWon = match.player2Sets,
            legsWon = match.player2Legs,
            allMatchVisits = visits
        )
        return MatchSummary(
            matchId = match.id,
            config = match.toGameConfig(),
            startedAt = match.startedAt,
            finishedAt = match.finishedAt,
            isCompleted = match.isCompleted,
            winnerPlayerId = match.winnerPlayerId,
            player1Stats = p1Stats,
            player2Stats = p2Stats,
            totalVisits = visits.size
        )
    }

    fun observeAllPlayerLifetimeStats(gameFilter: GameFilter = GameFilter.ALL): Flow<List<PlayerLifetimeStats>> {
        return combine(
            playerDao.observeActivePlayers(),
            matchDao.observeAllMatches(),
            visitDao.observeAllVisits()
        ) { activePlayers, matches, allVisits ->
            val filteredMatches = matches.filter { m ->
                m.isCompleted && (gameFilter.gameType == null || m.gameType == gameFilter.gameType.name)
            }
            val matchIds = filteredMatches.map { it.id }.toSet()
            val visitsByMatch = allVisits.filter { it.matchId in matchIds }.groupBy { it.matchId }

            activePlayers.map { entity ->
                val player = entity.toDomain()
                computeLifetimeStats(player, filteredMatches, visitsByMatch)
            }
        }
    }

    fun observePlayerLifetimeStats(playerId: Long, gameFilter: GameFilter = GameFilter.ALL): Flow<PlayerLifetimeStats?> {
        return combine(
            playerDao.observeAllPlayers(),
            matchDao.observeAllMatches(),
            visitDao.observeAllVisits()
        ) { allPlayers, matches, allVisits ->
            val player = allPlayers.firstOrNull { it.id == playerId }?.toDomain() ?: return@combine null
            val filteredMatches = matches.filter { m ->
                m.isCompleted && (gameFilter.gameType == null || m.gameType == gameFilter.gameType.name)
            }
            val matchIds = filteredMatches.map { it.id }.toSet()
            val visitsByMatch = allVisits.filter { it.matchId in matchIds }.groupBy { it.matchId }
            computeLifetimeStats(player, filteredMatches, visitsByMatch)
        }
    }

    fun observeLeaderboard(
        gameFilter: GameFilter,
        sort: LeaderboardSort
    ): Flow<List<PlayerLifetimeStats>> {
        return observeAllPlayerLifetimeStats(gameFilter).map { list ->
            val active = list.filter { it.matchesPlayed > 0 }
            when (sort) {
                LeaderboardSort.WINS -> active.sortedWith(
                    compareByDescending<PlayerLifetimeStats> { it.matchesWon }
                        .thenByDescending { it.winRate }
                        .thenByDescending { it.threeDartAverage }
                )
                LeaderboardSort.WIN_RATE -> active.sortedWith(
                    compareByDescending<PlayerLifetimeStats> { it.winRate }
                        .thenByDescending { it.matchesWon }
                        .thenByDescending { it.threeDartAverage }
                )
                LeaderboardSort.AVERAGE -> active.sortedWith(
                    compareByDescending<PlayerLifetimeStats> { it.threeDartAverage }
                        .thenByDescending { it.matchesPlayed }
                )
                LeaderboardSort.HIGHEST_CHECKOUT -> active.sortedWith(
                    compareByDescending<PlayerLifetimeStats> { it.highestCheckout }
                        .thenByDescending { it.checkoutPercentage ?: -1.0 }
                )
                LeaderboardSort.TON_EIGHTIES -> active.sortedWith(
                    compareByDescending<PlayerLifetimeStats> { it.count180 }
                        .thenByDescending { it.count140Plus }
                        .thenByDescending { it.count100Plus }
                )
            }
        }
    }

    private fun computeLifetimeStats(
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

            for (v in myVisits) {
                dartsAtDouble += v.dartsAtDouble
                if (!v.isBust) {
                    if (v.score > highestVisit) highestVisit = v.score
                    if (v.score == 180) count180++
                    else if (v.score >= 140) count140Plus++
                    else if (v.score >= 100) count100Plus++
                }
                if (v.isCheckout) {
                    checkoutsHit++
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
}
