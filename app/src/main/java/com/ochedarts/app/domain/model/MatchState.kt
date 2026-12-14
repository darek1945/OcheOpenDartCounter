package com.ochedarts.app.domain.model

data class Player(
    val id: Long = 0,
    val name: String,
    val avatarColorHex: Long = 0xFF22C55E,
    val createdAt: Long = System.currentTimeMillis()
) {
    val initials: String
        get() = name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "?" }
}

data class Visit(
    val visitIndex: Int,
    val playerIndex: Int, // 0 or 1
    val playerId: Long,
    val setNumber: Int, // 1-based
    val legNumber: Int, // 1-based within set
    val score: Int, // Effective points deducted (0 if bust)
    val enteredScore: Int, // Raw score entered (useful for display on bust)
    val remainingBefore: Int,
    val remainingAfter: Int,
    val dartsThrown: Int, // 1..3
    val dartsAtDouble: Int = 0, // 0..3
    val isBust: Boolean = false,
    val isCheckout: Boolean = false,
    val darts: List<Dart>? = null,
    val timestamp: Long = System.currentTimeMillis()
)

data class PlayerBoardState(
    val player: Player,
    val remaining: Int,
    val setsWon: Int = 0,
    val legsWonInSet: Int = 0,
    val totalLegsWon: Int = 0,
    val hasOpened: Boolean = true, // False until Double-In hit when InRule.DOUBLE_IN
    val dartsInCurrentLeg: Int = 0,
    val lastVisitScore: Int? = null,
    val lastVisitWasBust: Boolean = false
)

data class MatchState(
    val matchId: Long = 0,
    val config: GameConfig,
    val players: List<PlayerBoardState>, // Always size 2 (1v1)
    val currentPlayerIndex: Int = 0,
    val currentSetNumber: Int = 1,
    val currentLegNumber: Int = 1,
    val setStarterIndex: Int = 0,
    val legStarterIndex: Int = 0,
    val startingPlayerIndex: Int = 0,
    val visits: List<Visit> = emptyList(),
    val winnerIndex: Int? = null
) {
    val isFinished: Boolean get() = winnerIndex != null
    val canSwitchStarter: Boolean get() = visits.isEmpty() && !isFinished
    val activePlayer: PlayerBoardState get() = players[currentPlayerIndex]
}
