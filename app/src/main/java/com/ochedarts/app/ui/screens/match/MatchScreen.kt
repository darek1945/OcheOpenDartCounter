package com.ochedarts.app.ui.screens.match

import android.app.Activity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ochedarts.app.AppContainer
import com.ochedarts.app.data.repository.CallerMode
import com.ochedarts.app.data.repository.KeypadMode
import com.ochedarts.app.domain.engine.CheckoutCalculator
import com.ochedarts.app.domain.engine.DartEngine
import com.ochedarts.app.domain.engine.StatsCalculator
import com.ochedarts.app.ui.theme.OcheColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatchScreen(
    matchId: Long,
    container: AppContainer,
    onMatchFinished: (Long) -> Unit,
    onExit: () -> Unit
) {
    val vm: MatchViewModel = viewModel(factory = MatchViewModel.factory(matchId, container))
    val ui by vm.uiState.collectAsState()
    val settings by vm.settings.collectAsState()

    val view = LocalView.current
    val context = LocalContext.current
    var showExitDialog by remember { mutableStateOf(false) }

    // Keep screen awake during live match if enabled
    DisposableEffect(settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    // Navigate to post-match summary when match ends
    LaunchedEffect(ui.matchCompletedId) {
        val finishedId = ui.matchCompletedId
        if (finishedId != null) {
            vm.clearCompletedFlag()
            onMatchFinished(finishedId)
        }
    }

    fun haptic() {
        if (settings.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun requestExit() {
        if (ui.isSaving) return
        val state = ui.matchState
        if (state == null || state.isFinished || state.visits.isEmpty()) {
            onExit()
        } else {
            showExitDialog = true
        }
    }

    BackHandler(onBack = ::requestExit)

    val state = ui.matchState
    if (state == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(OcheColors.Background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = OcheColors.Emerald)
        }
        return
    }

    val activeRemainingLive = DartEngine.previewRemaining(state, ui.pendingDarts)
    val dartsLeftInVisit = (3 - ui.pendingDarts.size).coerceIn(1, 3)
    val checkoutRoute = CheckoutCalculator.suggest(
        remaining = activeRemainingLive,
        outRule = state.config.outRule,
        dartsLeft = if (ui.keypadMode == KeypadMode.PER_DART) dartsLeftInVisit else 3
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OcheColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // 1. Top Bar
        MatchTopBar(
            state = state,
            keypadMode = ui.keypadMode,
            callerEnabled = settings.callerMode != CallerMode.OFF,
            onBack = ::requestExit,
            onSwitchStarter = {
                haptic()
                vm.switchStarter()
            },
            onToggleKeypad = {
                haptic()
                vm.toggleKeypadMode()
            },
            onToggleCaller = {
                haptic()
                vm.toggleCallerMute()
            }
        )

        // 2. 1v1 Player Score Cards
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.players.forEachIndexed { idx, board ->
                val isActive = idx == state.currentPlayerIndex && !state.isFinished
                val matchAvg = StatsCalculator.calculateLiveAverage(state.visits, idx)
                val legAvg = StatsCalculator.calculateCurrentLegAverage(
                    visits = state.visits,
                    playerIndex = idx,
                    setNumber = state.currentSetNumber,
                    legNumber = state.currentLegNumber
                )
                val displayScore = if (isActive && ui.keypadMode == KeypadMode.PER_DART && ui.pendingDarts.isNotEmpty()) {
                    activeRemainingLive
                } else {
                    board.remaining
                }
                PlayerScoreCard(
                    board = board,
                    displayScore = displayScore,
                    isActive = isActive,
                    isLegStarter = idx == state.legStarterIndex,
                    matchAvg = matchAvg,
                    legAvg = legAvg,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 3. Sets & Legs Score Ribbon
        SetsLegsRibbon(state = state)

        // 4. Fixed-height Context / Checkout Strip
        ContextStrip(
            checkoutRoute = checkoutRoute,
            bannerMessage = ui.bannerMessage,
            bannerIsError = ui.bannerIsError,
            recentVisits = state.visits
                .filter {
                    it.playerIndex == state.currentPlayerIndex &&
                        it.setNumber == state.currentSetNumber &&
                        it.legNumber == state.currentLegNumber
                }
                .takeLast(5)
                .map { if (it.isBust) "BUST" else it.score.toString() }
        )

        // 5. Keypad Area (fills remaining height cleanly)
        Box(modifier = Modifier.weight(1f)) {
            when (ui.keypadMode) {
                KeypadMode.TURN_SCORE -> TurnScoreKeypad(
                    inputBuffer = ui.inputBuffer,
                    remainingMode = ui.remainingInputMode,
                    activeRemaining = state.activePlayer.remaining,
                    canUndo = state.visits.isNotEmpty(),
                    onDigit = { haptic(); vm.onDigitPressed(it) },
                    onQuickScore = { haptic(); vm.onQuickScore(it) },
                    onClear = { haptic(); vm.onClearOrBackspace() },
                    onClearLong = { haptic(); vm.onClearAll() },
                    onUndo = { haptic(); vm.undoLastVisit() },
                    onToggleRemaining = { haptic(); vm.toggleRemainingMode() },
                    onSubmit = { haptic(); vm.onSubmitTurnInput() }
                )
                KeypadMode.PER_DART -> PerDartKeypad(
                    pendingDarts = ui.pendingDarts,
                    selectedMultiplier = ui.selectedMultiplier,
                    canUndo = ui.pendingDarts.isNotEmpty() || state.visits.isNotEmpty(),
                    onSelectMultiplier = { haptic(); vm.selectMultiplier(it) },
                    onDartTapped = { haptic(); vm.onDartSelected(it) },
                    onUndo = { haptic(); vm.undoLastVisit() },
                    onSubmitEarly = { haptic(); vm.onSubmitPendingDartsEarly() }
                )
            }
        }
    }

    // Checkout / Double Attempts Bottom Sheets
    when (val prompt = ui.pendingPrompt) {
        is PendingPrompt.CheckoutDetails -> {
            CheckoutDetailsSheet(
                checkoutScore = prompt.checkoutScore,
                minDarts = prompt.minDarts,
                isDoubleOut = state.config.outRule == com.ochedarts.app.domain.model.OutRule.DOUBLE_OUT,
                onConfirm = { dartsUsed, dartsAtDouble ->
                    haptic()
                    vm.confirmCheckoutPrompt(dartsUsed, dartsAtDouble)
                },
                onDismiss = { vm.dismissPrompt() }
            )
        }
        is PendingPrompt.MissedDoubleAttempts -> {
            MissedDoubleSheet(
                remainingBefore = prompt.remainingBefore,
                remainingAfter = prompt.remainingAfter,
                isBust = prompt.isBust,
                onSelect = { count ->
                    haptic()
                    vm.confirmMissedDoublePrompt(count)
                },
                onDismiss = { vm.dismissPrompt() }
            )
        }
        null -> Unit
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            containerColor = OcheColors.SurfaceElevated,
            title = { Text("Pause Match?", color = OcheColors.TextPrimary) },
            text = {
                Text(
                    "Your progress is saved automatically. You can resume this match anytime from Home or Match History.",
                    color = OcheColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    enabled = !ui.isSaving,
                    onClick = {
                        showExitDialog = false
                        onExit()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OcheColors.Emerald)
                ) {
                    Text("Save & Exit", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Keep Playing", color = OcheColors.TextSecondary)
                }
            }
        )
    }
}
