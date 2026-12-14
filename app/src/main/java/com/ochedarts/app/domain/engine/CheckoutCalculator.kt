package com.ochedarts.app.domain.engine

import com.ochedarts.app.domain.model.OutRule

/**
 * Standard tournament Double-Out checkout guide (2..170) and Straight-Out helper,
 * plus exact dart-count validation for checkout prompts.
 */
object CheckoutCalculator {

    val IMPOSSIBLE_DOUBLE_OUT_SCORES = setOf(159, 162, 163, 165, 166, 168, 169)

    private val IMPOSSIBLE_TWO_DART_DOUBLE_OUT = setOf(99, 102, 103, 105, 106, 108, 109)

    fun isCheckoutPossible(remaining: Int, outRule: OutRule): Boolean = when (outRule) {
        OutRule.DOUBLE_OUT -> remaining in 2..170 && remaining !in IMPOSSIBLE_DOUBLE_OUT_SCORES
        OutRule.STRAIGHT_OUT -> remaining in 1..180 && remaining !in DartEngine.IMPOSSIBLE_TURN_SCORES
    }

    /**
     * Minimum number of darts mathematically required to finish [remaining].
     * Used by the checkout confirmation sheet to prevent impossible selections (e.g. 1 dart for 141).
     */
    fun minDartsForCheckout(remaining: Int, outRule: OutRule): Int {
        if (!isCheckoutPossible(remaining, outRule)) return 3
        return when (outRule) {
            OutRule.DOUBLE_OUT -> when {
                remaining == 50 || (remaining in 2..40 && remaining % 2 == 0) -> 1
                remaining <= 110 && remaining !in IMPOSSIBLE_TWO_DART_DOUBLE_OUT -> 2
                else -> 3
            }
            OutRule.STRAIGHT_OUT -> when {
                isSingleDartScore(remaining) -> 1
                isTwoDartStraightScore(remaining) -> 2
                else -> 3
            }
        }
    }

    private fun isSingleDartScore(score: Int): Boolean {
        if (score in 1..20 || score == 25 || score == 50) return true
        if (score % 2 == 0 && score / 2 in 1..20) return true
        if (score % 3 == 0 && score / 3 in 1..20) return true
        return false
    }

    private fun isTwoDartStraightScore(score: Int): Boolean {
        if (score > 120) return false
        val singles = (1..20) + listOf(25, 50) + (1..20).map { it * 2 } + (1..20).map { it * 3 }
        val unique = singles.distinct()
        return unique.any { first -> (score - first) in unique }
    }

    /**
     * Returns recommended dart targets (e.g. ["T20", "T20", "D20"]) for [remaining] given [dartsLeft] (1..3).
     */
    fun suggest(remaining: Int, outRule: OutRule, dartsLeft: Int = 3): List<String>? {
        if (dartsLeft !in 1..3) return null
        if (!isCheckoutPossible(remaining, outRule)) return null
        if (minDartsForCheckout(remaining, outRule) > dartsLeft) return null

        return when (outRule) {
            OutRule.DOUBLE_OUT -> suggestDoubleOut(remaining, dartsLeft)
            OutRule.STRAIGHT_OUT -> suggestStraightOut(remaining, dartsLeft)
        }
    }

    private fun suggestDoubleOut(remaining: Int, dartsLeft: Int): List<String>? {
        if (dartsLeft == 1) {
            return when {
                remaining == 50 -> listOf("BULL")
                remaining in 2..40 && remaining % 2 == 0 -> listOf("D${remaining / 2}")
                else -> null
            }
        }
        val route = DOUBLE_OUT_CHART[remaining] ?: return null
        return if (route.size <= dartsLeft) route else null
    }

    private fun suggestStraightOut(remaining: Int, dartsLeft: Int): List<String>? {
        // Simple greedy target selection for Straight Out
        val candidates = buildList {
            for (s in 20 downTo 1) add("T$s" to s * 3)
            add("BULL" to 50)
            for (s in 20 downTo 1) add("D$s" to s * 2)
            add("25" to 25)
            for (s in 20 downTo 1) add("$s" to s)
        }
        // Check 1-dart
        candidates.firstOrNull { it.second == remaining }?.let { return listOf(it.first) }
        if (dartsLeft < 2) return null
        // Check 2-dart
        for (a in candidates) {
            val rem = remaining - a.second
            if (rem <= 0) continue
            val b = candidates.firstOrNull { it.second == rem }
            if (b != null) return listOf(a.first, b.first)
        }
        if (dartsLeft < 3) return null
        // Check 3-dart
        for (a in candidates) {
            val rem1 = remaining - a.second
            if (rem1 <= 0) continue
            for (b in candidates) {
                val rem2 = rem1 - b.second
                if (rem2 <= 0) continue
                val c = candidates.firstOrNull { it.second == rem2 }
                if (c != null) return listOf(a.first, b.first, c.first)
            }
        }
        return null
    }

    // Standard Tournament / Pro Double-Out Checkout Chart (2..170)
    private val DOUBLE_OUT_CHART: Map<Int, List<String>> = mapOf(
        170 to listOf("T20", "T20", "BULL"),
        167 to listOf("T20", "T19", "BULL"),
        164 to listOf("T20", "T18", "BULL"),
        161 to listOf("T20", "T17", "BULL"),
        160 to listOf("T20", "T20", "D20"),
        158 to listOf("T20", "T20", "D19"),
        157 to listOf("T20", "T19", "D20"),
        156 to listOf("T20", "T20", "D18"),
        155 to listOf("T20", "T19", "D19"),
        154 to listOf("T20", "T18", "D20"),
        153 to listOf("T20", "T19", "D18"),
        152 to listOf("T20", "T20", "D16"),
        151 to listOf("T20", "T17", "D20"),
        150 to listOf("T20", "T18", "D18"),
        149 to listOf("T20", "T19", "D16"),
        148 to listOf("T20", "T16", "D20"),
        147 to listOf("T20", "T17", "D18"),
        146 to listOf("T20", "T18", "D16"),
        145 to listOf("T20", "T15", "D20"),
        144 to listOf("T20", "T20", "D12"),
        143 to listOf("T20", "T17", "D16"),
        142 to listOf("T20", "T14", "D20"),
        141 to listOf("T20", "T19", "D12"),
        140 to listOf("T20", "T16", "D16"),
        139 to listOf("T19", "T14", "D20"),
        138 to listOf("T20", "T18", "D12"),
        137 to listOf("T19", "T16", "D16"),
        136 to listOf("T20", "T20", "D8"),
        135 to listOf("BULL", "T15", "D20"),
        134 to listOf("T20", "T14", "D16"),
        133 to listOf("T20", "T19", "D8"),
        132 to listOf("BULL", "BULL", "D16"),
        131 to listOf("T20", "T13", "D16"),
        130 to listOf("T20", "20", "BULL"),
        129 to listOf("T19", "T16", "D12"),
        128 to listOf("T18", "T14", "D16"),
        127 to listOf("T20", "T17", "D8"),
        126 to listOf("T19", "19", "BULL"),
        125 to listOf("25", "T20", "D20"),
        124 to listOf("T20", "T16", "D8"),
        123 to listOf("T19", "T16", "D9"),
        122 to listOf("T18", "T18", "D7"),
        121 to listOf("T20", "T11", "D14"),
        120 to listOf("T20", "20", "D20"),
        119 to listOf("T19", "T12", "D13"),
        118 to listOf("T20", "18", "D20"),
        117 to listOf("T20", "17", "D20"),
        116 to listOf("T20", "16", "D20"),
        115 to listOf("T20", "15", "D20"),
        114 to listOf("T20", "14", "D20"),
        113 to listOf("T20", "13", "D20"),
        112 to listOf("T20", "12", "D20"),
        111 to listOf("T20", "19", "D16"),
        110 to listOf("T20", "BULL"),
        109 to listOf("T20", "9", "D20"),
        108 to listOf("T20", "16", "D16"),
        107 to listOf("T19", "BULL"),
        106 to listOf("T20", "14", "D16"),
        105 to listOf("T20", "13", "D16"),
        104 to listOf("T18", "BULL"),
        103 to listOf("T19", "10", "D18"),
        102 to listOf("T20", "10", "D16"),
        101 to listOf("T17", "BULL"),
        100 to listOf("T20", "D20"),
        99 to listOf("T19", "10", "D16"),
        98 to listOf("T20", "D19"),
        97 to listOf("T19", "D20"),
        96 to listOf("T20", "D18"),
        95 to listOf("T19", "D19"),
        94 to listOf("T18", "D20"),
        93 to listOf("T19", "D18"),
        92 to listOf("T20", "D16"),
        91 to listOf("T17", "D20"),
        90 to listOf("T18", "D18"),
        89 to listOf("T19", "D16"),
        88 to listOf("T16", "D20"),
        87 to listOf("T17", "D18"),
        86 to listOf("T18", "D16"),
        85 to listOf("T15", "D20"),
        84 to listOf("T20", "D12"),
        83 to listOf("T17", "D16"),
        82 to listOf("BULL", "D16"),
        81 to listOf("T19", "D12"),
        80 to listOf("T20", "D10"),
        79 to listOf("T19", "D11"),
        78 to listOf("T18", "D12"),
        77 to listOf("T19", "D10"),
        76 to listOf("T20", "D8"),
        75 to listOf("T17", "D12"),
        74 to listOf("T14", "D16"),
        73 to listOf("T19", "D8"),
        72 to listOf("T16", "D12"),
        71 to listOf("T13", "D16"),
        70 to listOf("T18", "D8"),
        69 to listOf("T19", "D6"),
        68 to listOf("T20", "D4"),
        67 to listOf("T17", "D8"),
        66 to listOf("T10", "D18"),
        65 to listOf("25", "D20"),
        64 to listOf("T16", "D8"),
        63 to listOf("T13", "D12"),
        62 to listOf("T10", "D16"),
        61 to listOf("25", "D18"),
        60 to listOf("20", "D20"),
        59 to listOf("19", "D20"),
        58 to listOf("18", "D20"),
        57 to listOf("17", "D20"),
        56 to listOf("16", "D20"),
        55 to listOf("15", "D20"),
        54 to listOf("14", "D20"),
        53 to listOf("13", "D20"),
        52 to listOf("20", "D16"),
        51 to listOf("19", "D16"),
        50 to listOf("BULL"),
        49 to listOf("17", "D16"),
        48 to listOf("16", "D16"),
        47 to listOf("15", "D16"),
        46 to listOf("14", "D16"),
        45 to listOf("13", "D16"),
        44 to listOf("12", "D16"),
        43 to listOf("11", "D16"),
        42 to listOf("10", "D16"),
        41 to listOf("9", "D16"),
        40 to listOf("D20"),
        39 to listOf("7", "D16"),
        38 to listOf("D19"),
        37 to listOf("5", "D16"),
        36 to listOf("D18"),
        35 to listOf("3", "D16"),
        34 to listOf("D17"),
        33 to listOf("1", "D16"),
        32 to listOf("D16"),
        31 to listOf("15", "D8"),
        30 to listOf("D15"),
        29 to listOf("13", "D8"),
        28 to listOf("D14"),
        27 to listOf("11", "D8"),
        26 to listOf("D13"),
        25 to listOf("9", "D8"),
        24 to listOf("D12"),
        23 to listOf("7", "D8"),
        22 to listOf("D11"),
        21 to listOf("5", "D8"),
        20 to listOf("D10"),
        19 to listOf("3", "D8"),
        18 to listOf("D9"),
        17 to listOf("1", "D8"),
        16 to listOf("D8"),
        15 to listOf("7", "D4"),
        14 to listOf("D7"),
        13 to listOf("5", "D4"),
        12 to listOf("D6"),
        11 to listOf("3", "D4"),
        10 to listOf("D5"),
        9 to listOf("1", "D4"),
        8 to listOf("D4"),
        7 to listOf("3", "D2"),
        6 to listOf("D3"),
        5 to listOf("1", "D2"),
        4 to listOf("D2"),
        3 to listOf("1", "D1"),
        2 to listOf("D1")
    )
}
