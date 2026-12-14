package com.ochedarts.app.domain.model

enum class GameType(val startScore: Int, val label: String) {
    X301(301, "301"),
    X501(501, "501")
}

enum class InRule(val label: String) {
    STRAIGHT_IN("Straight In"),
    DOUBLE_IN("Double In")
}

enum class OutRule(val label: String) {
    DOUBLE_OUT("Double Out"),
    STRAIGHT_OUT("Straight Out")
}

enum class MatchFormat(val label: String) {
    FIRST_TO("First to"),
    BEST_OF("Best of")
}

data class GameConfig(
    val gameType: GameType = GameType.X501,
    val inRule: InRule = InRule.STRAIGHT_IN,
    val outRule: OutRule = OutRule.DOUBLE_OUT,
    val format: MatchFormat = MatchFormat.BEST_OF,
    val setsCount: Int = 1,
    val legsCount: Int = 5
) {
    val usesSets: Boolean get() = setsCount > 1

    val setsToWin: Int
        get() = if (!usesSets) 1 else when (format) {
            MatchFormat.FIRST_TO -> setsCount.coerceAtLeast(1)
            MatchFormat.BEST_OF -> (setsCount / 2) + 1
        }

    val legsToWinSet: Int
        get() = when (format) {
            MatchFormat.FIRST_TO -> legsCount.coerceAtLeast(1)
            MatchFormat.BEST_OF -> (legsCount / 2) + 1
        }

    fun shortSummary(): String {
        val prefix = if (format == MatchFormat.FIRST_TO) "First to" else "Best of"
        return if (usesSets) {
            "$prefix $setsCount Sets • $legsCount Legs"
        } else {
            "$prefix $legsCount ${if (legsCount == 1) "Leg" else "Legs"}"
        }
    }

    fun rulesBadge(): String {
        val parts = mutableListOf(gameType.label)
        if (inRule == InRule.DOUBLE_IN) parts.add("DI")
        parts.add(if (outRule == OutRule.DOUBLE_OUT) "DO" else "SO")
        return parts.joinToString(" • ")
    }
}
