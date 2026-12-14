package com.ochedarts.app.domain.model

/**
 * Represents a single thrown dart.
 * segment: 0 (Miss), 1..20, or 25 (Outer Bull = 25x1, Bullseye = 25x2).
 * multiplier: 0 (Miss), 1 (Single), 2 (Double), 3 (Triple).
 */
data class Dart(
    val segment: Int,
    val multiplier: Int
) {
    val points: Int get() = segment * multiplier

    val isDouble: Boolean get() = multiplier == 2 && (segment in 1..20 || segment == 25)

    val isMiss: Boolean get() = segment == 0 || multiplier == 0

    fun label(): String = when {
        isMiss -> "MISS"
        segment == 25 && multiplier == 2 -> "BULL"
        segment == 25 && multiplier == 1 -> "25"
        multiplier == 3 -> "T$segment"
        multiplier == 2 -> "D$segment"
        else -> "$segment"
    }

    fun serialize(): String = "${segment}x${multiplier}"

    companion object {
        val MISS = Dart(0, 0)
        val OUTER_BULL = Dart(25, 1)
        val BULLSEYE = Dart(25, 2)

        fun parse(raw: String): Dart? {
            val parts = raw.trim().split("x")
            if (parts.size != 2) return null
            val seg = parts[0].toIntOrNull() ?: return null
            val mul = parts[1].toIntOrNull() ?: return null
            return Dart(seg, mul)
        }

        fun serializeList(darts: List<Dart>?): String? =
            darts?.takeIf { it.isNotEmpty() }?.joinToString(",") { it.serialize() }

        fun parseList(raw: String?): List<Dart>? {
            if (raw.isNullOrBlank()) return null
            return raw.split(",").mapNotNull { parse(it) }.takeIf { it.isNotEmpty() }
        }
    }
}
