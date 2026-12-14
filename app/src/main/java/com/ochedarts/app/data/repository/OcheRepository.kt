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
            val match = checkNotNull(matchDao.getById(state.matchId))
            visitDao.insert(VisitEntity.fromDomain(state.matchId, newVisit))
            updateMatchHeader(match, state)
        }
    }

    suspend fun persistUndo(state: MatchState) {
        db.withTransaction {
            val match = checkNotNull(matchDao.getById(state.matchId))
            visitDao.deleteLastVisit(state.matchId)
            updateMatchHeader(match, state)
        }
    }

    suspend fun persistStarterChange(state: MatchState) {
        db.withTransaction {
            val match = checkNotNull(matchDao.getById(state.matchId))
            matchDao.update(match.copy(startingPlayerIndex = state.startingPlayerIndex))
        }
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
}
