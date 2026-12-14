package com.ochedarts.app.ui.screens.match

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ochedarts.app.AppContainer
import com.ochedarts.app.data.repository.CallerMode
import com.ochedarts.app.data.repository.KeypadMode
import com.ochedarts.app.domain.caller.CallerEvent
import com.ochedarts.app.domain.engine.CheckoutCalculator
import com.ochedarts.app.domain.engine.DartEngine
import com.ochedarts.app.domain.engine.ScoreEvaluation
import com.ochedarts.app.domain.model.Dart
import com.ochedarts.app.domain.model.MatchState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed class PendingPrompt {
    data class CheckoutDetails(
        val checkoutScore: Int,
        val minDarts: Int
    ) : PendingPrompt()

    data class MissedDoubleAttempts(
        val enteredScore: Int,
        val remainingBefore: Int,
        val remainingAfter: Int,
        val isBust: Boolean
    ) : PendingPrompt()
}

data class MatchUiState(
    val matchState: MatchState? = null,
    val keypadMode: KeypadMode = KeypadMode.TURN_SCORE,
    val inputBuffer: String = "",
    val remainingInputMode: Boolean = false,
    val pendingDarts: List<Dart> = emptyList(),
    val selectedMultiplier: Int = 1, // 1=Single, 2=Double, 3=Triple
    val pendingPrompt: PendingPrompt? = null,
    val bannerMessage: String? = null,
    val bannerIsError: Boolean = false,
    val matchCompletedId: Long? = null
)

class MatchViewModel(
    private val matchId: Long,
    private val container: AppContainer
) : ViewModel() {

    private val repository = container.repository
    private val settingsRepo = container.settingsRepository

    private val _uiState = MutableStateFlow(
        MatchUiState(keypadMode = settingsRepo.settings.value.defaultKeypadMode)
    )
    val uiState: StateFlow<MatchUiState> = _uiState.asStateFlow()

    val settings = settingsRepo.settings

    init {
        viewModelScope.launch {
            val loaded = repository.loadMatchState(matchId)
            _uiState.update { it.copy(matchState = loaded) }
            if (loaded != null && loaded.visits.isEmpty()) {
                container.currentCaller().announce(
                    CallerEvent.GameOn(
                        loaded.players[0].player.name,
                        loaded.players[1].player.name
                    )
                )
            }
        }
    }

    fun toggleKeypadMode() {
        _uiState.update {
            val next = if (it.keypadMode == KeypadMode.TURN_SCORE) KeypadMode.PER_DART else KeypadMode.TURN_SCORE
            it.copy(
                keypadMode = next,
                inputBuffer = "",
                remainingInputMode = false,
                pendingDarts = emptyList(),
                selectedMultiplier = 1,
                bannerMessage = null
            )
        }
    }

    fun toggleCallerMute() {
        val current = settingsRepo.settings.value.callerMode
        val next = if (current == CallerMode.OFF) CallerMode.VOICE_PACK_GEORGE else CallerMode.OFF
        settingsRepo.setCallerMode(next)
        _uiState.update {
            it.copy(
                bannerMessage = if (next == CallerMode.OFF) "Caller muted" else "Tournament caller on",
                bannerIsError = false
            )
        }
    }

    fun switchStarter() {
        val current = _uiState.value.matchState ?: return
        if (!current.canSwitchStarter) return
        val updated = DartEngine.switchStarter(current)
        _uiState.update { it.copy(matchState = updated, bannerMessage = "${updated.activePlayer.player.name} throws first", bannerIsError = false) }
        viewModelScope.launch {
            repository.persistStarterChange(updated)
        }
    }

    // --- Turn Score Keypad ---

    fun onDigitPressed(digit: Int) {
        _uiState.update { state ->
            if (state.inputBuffer.length >= 3) return@update state
            val next = if (state.inputBuffer == "0") digit.toString() else state.inputBuffer + digit
            val numeric = next.toIntOrNull() ?: return@update state
            val maxAllowed = if (state.remainingInputMode) {
                state.matchState?.activePlayer?.remaining ?: 501
            } else 180
            if (numeric > maxAllowed) return@update state
            state.copy(inputBuffer = next, bannerMessage = null)
        }
    }

    fun onClearOrBackspace() {
        _uiState.update { state ->
            if (state.inputBuffer.isNotEmpty()) {
                state.copy(inputBuffer = state.inputBuffer.dropLast(1), bannerMessage = null)
            } else if (state.remainingInputMode) {
                state.copy(remainingInputMode = false, bannerMessage = null)
            } else {
                state
            }
        }
    }

    fun onClearAll() {
        _uiState.update { it.copy(inputBuffer = "", remainingInputMode = false, bannerMessage = null) }
    }

    fun toggleRemainingMode() {
        _uiState.update { it.copy(remainingInputMode = !it.remainingInputMode, bannerMessage = null) }
    }

    fun onQuickScore(score: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        if (ui.remainingInputMode) {
            val turnScore = DartEngine.remainingToTurnScore(state.activePlayer.remaining, score)
            if (turnScore == null) {
                showError("Invalid remaining score ($score)")
            } else {
                handleTurnScoreSubmission(turnScore)
            }
        } else {
            handleTurnScoreSubmission(score)
        }
    }

    fun onSubmitTurnInput() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        if (ui.inputBuffer.isEmpty()) {
            // "No Score" -> 0
            handleTurnScoreSubmission(0)
            return
        }
        val value = ui.inputBuffer.toIntOrNull() ?: return
        val score = if (ui.remainingInputMode) {
            DartEngine.remainingToTurnScore(state.activePlayer.remaining, value)
                ?: run {
                    showError("Cannot reach $value remaining in 1 visit")
                    return
                }
        } else value

        handleTurnScoreSubmission(score)
    }

    private fun handleTurnScoreSubmission(score: Int) {
        val state = _uiState.value.matchState ?: return
        when (val eval = DartEngine.evaluateTurnScore(state, score)) {
            is ScoreEvaluation.Invalid -> showError(eval.reason)
            is ScoreEvaluation.Valid -> {
                if (eval.isCheckout) {
                    val minDarts = CheckoutCalculator.minDartsForCheckout(
                        state.activePlayer.remaining,
                        state.config.outRule
                    )
                    _uiState.update {
                        it.copy(
                            inputBuffer = "",
                            remainingInputMode = false,
                            pendingPrompt = PendingPrompt.CheckoutDetails(
                                checkoutScore = eval.score,
                                minDarts = minDarts
                            )
                        )
                    }
                } else if (
                    settingsRepo.settings.value.askDartsAtDoubleOnMiss &&
                    DartEngine.couldHaveAttemptedDouble(
                        remainingBefore = state.activePlayer.remaining,
                        remainingAfter = eval.remainingAfter,
                        outRule = state.config.outRule
                    )
                ) {
                    _uiState.update {
                        it.copy(
                            inputBuffer = "",
                            remainingInputMode = false,
                            pendingPrompt = PendingPrompt.MissedDoubleAttempts(
                                enteredScore = score,
                                remainingBefore = state.activePlayer.remaining,
                                remainingAfter = eval.remainingAfter,
                                isBust = eval.isBust
                            )
                        )
                    }
                } else {
                    commitVisit(enteredScore = score, dartsThrown = 3, dartsAtDouble = 0, darts = null)
                }
            }
        }
    }

    fun confirmCheckoutPrompt(dartsThrown: Int, dartsAtDouble: Int) {
        val prompt = _uiState.value.pendingPrompt as? PendingPrompt.CheckoutDetails ?: return
        _uiState.update { it.copy(pendingPrompt = null) }
        commitVisit(
            enteredScore = prompt.checkoutScore,
            dartsThrown = dartsThrown,
            dartsAtDouble = dartsAtDouble,
            darts = null
        )
    }

    fun confirmMissedDoublePrompt(dartsAtDouble: Int) {
        val prompt = _uiState.value.pendingPrompt as? PendingPrompt.MissedDoubleAttempts ?: return
        _uiState.update { it.copy(pendingPrompt = null) }
        commitVisit(
            enteredScore = prompt.enteredScore,
            dartsThrown = 3,
            dartsAtDouble = dartsAtDouble,
            darts = null
        )
    }

    fun dismissPrompt() {
        _uiState.update { it.copy(pendingPrompt = null) }
    }

    // --- Per-Dart (S/D/T) Keypad ---

    fun selectMultiplier(multiplier: Int) {
        _uiState.update { it.copy(selectedMultiplier = multiplier.coerceIn(1, 3)) }
    }

    fun onDartSelected(dart: Dart) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        if (ui.pendingDarts.size >= 3 || state.isFinished) return

        val nextDarts = ui.pendingDarts + dart
        val (eval, dartsAtDouble) = DartEngine.evaluateDarts(state, nextDarts)

        when (eval) {
            is ScoreEvaluation.Invalid -> showError(eval.reason)
            is ScoreEvaluation.Valid -> {
                if (eval.isCheckout || eval.isBust || nextDarts.size == 3) {
                    val enteredTotal = nextDarts.sumOf { it.points }
                    commitVisit(
                        enteredScore = enteredTotal,
                        dartsThrown = nextDarts.size,
                        dartsAtDouble = dartsAtDouble,
                        darts = nextDarts
                    )
                } else {
                    _uiState.update {
                        it.copy(
                            pendingDarts = nextDarts,
                            selectedMultiplier = 1,
                            bannerMessage = null
                        )
                    }
                }
            }
        }
    }

    fun onUndoPendingDart() {
        _uiState.update { state ->
            if (state.pendingDarts.isNotEmpty()) {
                state.copy(pendingDarts = state.pendingDarts.dropLast(1), bannerMessage = null)
            } else state
        }
    }

    fun onSubmitPendingDartsEarly() {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val darts = ui.pendingDarts.ifEmpty { listOf(Dart.MISS, Dart.MISS, Dart.MISS) }
        val (eval, dartsAtDouble) = DartEngine.evaluateDarts(state, darts)
        if (eval is ScoreEvaluation.Valid) {
            commitVisit(
                enteredScore = darts.sumOf { it.points },
                dartsThrown = if (eval.isCheckout) darts.size else 3,
                dartsAtDouble = dartsAtDouble,
                darts = darts
            )
        }
    }

    // --- Commit & Undo ---

    private fun commitVisit(
        enteredScore: Int,
        dartsThrown: Int,
        dartsAtDouble: Int,
        darts: List<Dart>?
    ) {
        val current = _uiState.value.matchState ?: return
        val outcome = DartEngine.submitVisit(
            state = current,
            enteredScore = enteredScore,
            dartsThrown = dartsThrown,
            dartsAtDouble = dartsAtDouble,
            darts = darts
        ) ?: run {
            showError("Invalid score")
            return
        }

        val actingPlayerName = current.activePlayer.player.name
        val caller = container.currentCaller()
        val banner: String? = when {
            outcome.matchWon -> {
                caller.announce(CallerEvent.MatchWon(actingPlayerName, outcome.visit.score))
                "Match won by $actingPlayerName!"
            }
            outcome.setWon -> {
                caller.announce(CallerEvent.SetWon(actingPlayerName, outcome.visit.score))
                "Set won by $actingPlayerName! (${outcome.visit.score} out)"
            }
            outcome.legWon -> {
                caller.announce(CallerEvent.LegWon(actingPlayerName, outcome.visit.score))
                "Leg won by $actingPlayerName! (${outcome.visit.score} out)"
            }
            outcome.visit.isBust -> {
                caller.announce(CallerEvent.Bust)
                "BUST! Score restored to ${outcome.visit.remainingAfter}"
            }
            outcome.visit.score == 180 -> {
                caller.announce(CallerEvent.ScoreEntered(180, outcome.visit.remainingAfter))
                "ONE HUNDRED AND EIGHTY!"
            }
            else -> {
                caller.announce(CallerEvent.ScoreEntered(outcome.visit.score, outcome.visit.remainingAfter))
                null
            }
        }

        _uiState.update {
            it.copy(
                matchState = outcome.newState,
                inputBuffer = "",
                remainingInputMode = false,
                pendingDarts = emptyList(),
                selectedMultiplier = 1,
                pendingPrompt = null,
                bannerMessage = banner,
                bannerIsError = outcome.visit.isBust,
                matchCompletedId = if (outcome.matchWon) outcome.newState.matchId else null
            )
        }

        viewModelScope.launch {
            repository.persistVisit(outcome.newState, outcome.visit)
        }
    }

    fun undoLastVisit() {
        val ui = _uiState.value
        if (ui.pendingDarts.isNotEmpty()) {
            onUndoPendingDart()
            return
        }
        val current = ui.matchState ?: return
        if (current.visits.isEmpty()) return

        val restored = DartEngine.undoLastVisit(current)
        _uiState.update {
            it.copy(
                matchState = restored,
                inputBuffer = "",
                remainingInputMode = false,
                pendingDarts = emptyList(),
                pendingPrompt = null,
                bannerMessage = "Undid last visit",
                bannerIsError = false,
                matchCompletedId = null
            )
        }
        viewModelScope.launch {
            repository.persistUndo(restored)
        }
    }

    fun clearCompletedFlag() {
        _uiState.update { it.copy(matchCompletedId = null) }
    }

    private fun showError(msg: String) {
        _uiState.update { it.copy(bannerMessage = msg, bannerIsError = true) }
    }

    companion object {
        fun factory(matchId: Long, container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MatchViewModel(matchId, container) as T
                }
            }
    }
}
