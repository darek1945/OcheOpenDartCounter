package com.ochedarts.app.ui.screens.match

import com.ochedarts.app.data.repository.KeypadMode
import com.ochedarts.app.domain.model.Dart
import com.ochedarts.app.domain.model.MatchState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow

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
    val isSaving: Boolean = false,
    val matchCompletedId: Long? = null
)

// Publish the result (including navigation) only after the Room transaction commits.
internal suspend fun MutableStateFlow<MatchUiState>.saveMatchChange(
    write: suspend () -> Unit,
    onSaved: () -> MatchUiState
) {
    val current = value
    if (current.isSaving || !compareAndSet(current, current.copy(isSaving = true))) return
    try {
        write()
    } catch (cancelled: CancellationException) {
        value = current
        throw cancelled
    } catch (error: Exception) {
        value = current.copy(bannerMessage = "Could not save match. Try again.", bannerIsError = true)
        return
    }
    value = onSaved()
}
