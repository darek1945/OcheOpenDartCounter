package com.ochedarts.app.domain.caller

/**
 * Semantic events emitted during a match so any voice caller implementation
 * (Android TTS, pre-recorded MP3/WAV voice pack, or silent NoOp) can plug in
 * without touching game logic.
 */
sealed class CallerEvent {
    data class GameOn(val player1Name: String, val player2Name: String) : CallerEvent()
    data class ScoreEntered(val score: Int, val remainingAfter: Int) : CallerEvent()
    data object Bust : CallerEvent()
    data class CheckoutRequired(val playerName: String, val remaining: Int) : CallerEvent()
    data class LegWon(val playerName: String, val checkoutScore: Int) : CallerEvent()
    data class SetWon(val playerName: String, val checkoutScore: Int) : CallerEvent()
    data class MatchWon(val playerName: String, val checkoutScore: Int) : CallerEvent()
}

interface ScoreCaller {
    val id: String
    val displayName: String
    fun announce(event: CallerEvent)
    fun release() {}
}

/**
 * Default silent caller (used when Voice Caller is turned off in Settings).
 */
class NoOpScoreCaller : ScoreCaller {
    override val id: String = "silent"
    override val displayName: String = "Off (Silent)"
    override fun announce(event: CallerEvent) = Unit
}
