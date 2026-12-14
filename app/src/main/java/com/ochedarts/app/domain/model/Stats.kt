package com.ochedarts.app.domain.model

data class PlayerMatchStats(
    val player: Player,
    val setsWon: Int,
    val legsWon: Int,
    val threeDartAverage: Double,
    val firstNineAverage: Double,
    val highestVisit: Int,
    val highestCheckout: Int,
    val checkoutsHit: Int,
    val dartsAtDouble: Int,
    val checkoutPercentage: Double?, // null when dartsAtDouble == 0
    val bestLegDarts: Int?, // fewest darts in a won leg
    val totalDarts: Int,
    val totalPoints: Int,
    val count60Plus: Int,
    val count80Plus: Int,
    val count100Plus: Int,
    val count140Plus: Int,
    val count180: Int,
    val bustCount: Int
)

data class MatchSummary(
    val matchId: Long,
    val config: GameConfig,
    val startedAt: Long,
    val finishedAt: Long?,
    val isCompleted: Boolean,
    val winnerPlayerId: Long?,
    val player1Stats: PlayerMatchStats,
    val player2Stats: PlayerMatchStats,
    val totalVisits: Int
)

data class PlayerLifetimeStats(
    val player: Player,
    val matchesPlayed: Int,
    val matchesWon: Int,
    val matchesLost: Int,
    val legsWon: Int,
    val legsPlayed: Int,
    val winRate: Double,
    val threeDartAverage: Double,
    val firstNineAverage: Double,
    val highestVisit: Int,
    val highestCheckout: Int,
    val checkoutsHit: Int,
    val dartsAtDouble: Int,
    val checkoutPercentage: Double?,
    val bestLegDarts: Int?,
    val totalDarts: Int,
    val count100Plus: Int,
    val count140Plus: Int,
    val count180: Int
)

enum class LeaderboardSort(val label: String) {
    WINS("Wins"),
    WIN_RATE("Win %"),
    AVERAGE("3-Dart Avg"),
    HIGHEST_CHECKOUT("Best Out"),
    TON_EIGHTIES("180s")
}

enum class GameFilter(val label: String, val gameType: GameType?) {
    ALL("All Games", null),
    X501("501", GameType.X501),
    X301("301", GameType.X301)
}
