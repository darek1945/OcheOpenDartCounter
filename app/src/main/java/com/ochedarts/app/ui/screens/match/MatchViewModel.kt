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
import com.ochedarts.app.domain.engine.VisitOutcome
import com.ochedarts.app.domain.model.Dart
import com.ochedarts.app.domain.model.MatchState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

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

    private inline fun updateInput(transform: (MatchUiState) -> MatchUiState) {
        _uiState.update { if (it.isSaving) it else transform(it) }
    }

    fun toggleKeypadMode() {
        updateInput {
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
        updateInput {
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
        saveChange({ repository.persistStarterChange(updated) }) {
            savedMatchState(updated, "${updated.activePlayer.player.name} throws first")
        }
    }

    // --- Turn Score Keypad ---

    fun onDigitPressed(digit: Int) {
        updateInput { state ->
            if (state.inputBuffer.length >= 3) return@updateInput state
            val next = if (state.inputBuffer == "0") digit.toString() else state.inputBuffer + digit
            val numeric = next.toIntOrNull() ?: return@updateInput state
            val maxAllowed = if (state.remainingInputMode) {
                state.matchState?.activePlayer?.remaining ?: 501
            } else 180
            if (numeric > maxAllowed) return@updateInput state
            state.copy(inputBuffer = next, bannerMessage = null)
        }
    }

    fun onClearOrBackspace() {
        updateInput { state ->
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
        updateInput { it.copy(inputBuffer = "", remainingInputMode = false, bannerMessage = null) }
    }

    fun toggleRemainingMode() {
        updateInput { it.copy(remainingInputMode = !it.remainingInputMode, bannerMessage = null) }
    }

    fun onQuickScore(score: Int) = submitInput(score)

    fun onSubmitTurnInput() {
        val input = _uiState.value.inputBuffer
        if (input.isEmpty()) {
            handleTurnScoreSubmission(0)
        } else {
            input.toIntOrNull()?.let(::submitInput)
        }
    }

    private fun submitInput(value: Int) {
        val ui = _uiState.value
        val state = ui.matchState ?: return
        val score = if (ui.remainingInputMode) {
            DartEngine.remainingToTurnScore(state.activePlayer.remaining, value)
        } else {
            value
        }
        if (score == null) {
            showError("Cannot reach $value remaining in one visit")
        } else {
            handleTurnScoreSubmission(score)
        }
    }

    private fun handleTurnScoreSubmission(score: Int) {
        if (_uiState.value.isSaving) return
        val state = _uiState.value.matchState ?: return
        when (val eval = DartEngine.evaluateTurnScore(state, score)) {
            is ScoreEvaluation.Invalid -> showError(eval.reason)
            is ScoreEvaluation.Valid -> {
                if (eval.isCheckout) {
                    val minDarts = CheckoutCalculator.minDartsForCheckout(
                        state.activePlayer.remaining,
                        state.config.outRule
                    )
                    updateInput {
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
                    updateInput {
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
        updateInput { it.copy(pendingPrompt = null) }
        commitVisit(
            enteredScore = prompt.checkoutScore,
            dartsThrown = dartsThrown,
            dartsAtDouble = dartsAtDouble,
            darts = null
        )
    }

    fun confirmMissedDoublePrompt(dartsAtDouble: Int) {
        val prompt = _uiState.value.pendingPrompt as? PendingPrompt.MissedDoubleAttempts ?: return
        updateInput { it.copy(pendingPrompt = null) }
        commitVisit(
            enteredScore = prompt.enteredScore,
            dartsThrown = 3,
            dartsAtDouble = dartsAtDouble,
            darts = null
        )
    }

    fun dismissPrompt() {
        updateInput { it.copy(pendingPrompt = null) }
    }

    // --- Per-Dart (S/D/T) Keypad ---

    fun selectMultiplier(multiplier: Int) {
        updateInput { it.copy(selectedMultiplier = multiplier.coerceIn(1, 3)) }
    }

    fun onDartSelected(dart: Dart) {
        val ui = _uiState.value
        if (ui.isSaving) return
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
                    updateInput {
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
        updateInput { state ->
            if (state.pendingDarts.isNotEmpty()) {
                state.copy(pendingDarts = state.pendingDarts.dropLast(1), bannerMessage = null)
            } else state
        }
    }

    fun onSubmitPendingDartsEarly() {
        val ui = _uiState.value
        if (ui.isSaving) return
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

        saveChange({ repository.persistVisit(outcome.newState, outcome.visit) }) {
            val banner = announceVisit(outcome, current.activePlayer.player.name)
            savedMatchState(outcome.newState, banner, outcome.visit.isBust)
        }
    }

    private fun announceVisit(outcome: VisitOutcome, actingPlayerName: String): String? {
        val caller = container.currentCaller()
        return when {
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
    }

    fun undoLastVisit() {
        val ui = _uiState.value
        if (ui.isSaving) return
        if (ui.pendingDarts.isNotEmpty()) {
            onUndoPendingDart()
            return
        }
        val current = ui.matchState ?: return
        if (current.visits.isEmpty()) return

        val restored = DartEngine.undoLastVisit(current)
        saveChange({ repository.persistUndo(restored) }) {
            savedMatchState(restored, "Undid last visit")
        }
    }

    private fun saveChange(write: suspend () -> Unit, onSaved: () -> MatchUiState) {
        viewModelScope.launch {
            _uiState.saveMatchChange(write, onSaved)
        }
    }

    private fun savedMatchState(
        state: MatchState,
        banner: String?,
        isError: Boolean = false
    ) = MatchUiState(
        matchState = state,
        keypadMode = _uiState.value.keypadMode,
        bannerMessage = banner,
        bannerIsError = isError,
        matchCompletedId = state.matchId.takeIf { state.isFinished }
    )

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
