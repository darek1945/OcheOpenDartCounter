package com.ochedarts.app.ui.screens.match

import android.app.Activity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ochedarts.app.AppContainer
import com.ochedarts.app.data.repository.CallerMode
import com.ochedarts.app.data.repository.KeypadMode
import com.ochedarts.app.domain.engine.CheckoutCalculator
import com.ochedarts.app.domain.engine.StatsCalculator
import com.ochedarts.app.domain.model.Dart
import com.ochedarts.app.domain.model.MatchState
import com.ochedarts.app.domain.model.PlayerBoardState
import com.ochedarts.app.ui.components.PlayerAvatar
import com.ochedarts.app.ui.components.formatAverage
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

    BackHandler {
        val state = ui.matchState
        if (state == null || state.isFinished || state.visits.isEmpty()) {
            onExit()
        } else {
            showExitDialog = true
        }
    }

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

    val livePendingPoints = ui.pendingDarts.sumOf { it.points }
    val activeRemainingLive = (state.activePlayer.remaining - livePendingPoints).coerceAtLeast(0)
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
            onBack = {
                if (state.visits.isEmpty() || state.isFinished) onExit() else showExitDialog = true
            },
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
                val avg = StatsCalculator.calculateLiveAverage(state.visits, idx)
                val first9 = StatsCalculator.calculateFirstNineAverage(state.visits, idx)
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
                    avg = avg,
                    firstNine = first9,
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

@Composable
private fun MatchTopBar(
    state: MatchState,
    keypadMode: KeypadMode,
    callerEnabled: Boolean,
    onBack: () -> Unit,
    onSwitchStarter: () -> Unit,
    onToggleKeypad: () -> Unit,
    onToggleCaller: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(46.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back",
                tint = OcheColors.TextPrimary
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.config.rulesBadge(),
                style = MaterialTheme.typography.titleMedium,
                color = OcheColors.TextPrimary,
                maxLines = 1
            )
            Text(
                text = state.config.shortSummary(),
                style = MaterialTheme.typography.labelSmall,
                color = OcheColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (state.canSwitchStarter) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(OcheColors.SurfaceElevated)
                    .border(1.dp, OcheColors.Border, RoundedCornerShape(10.dp))
                    .clickable(onClick = onSwitchStarter)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Switch starter",
                        tint = OcheColors.Emerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Starter",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = OcheColors.TextPrimary
                    )
                }
            }
        }

        // Keypad mode switch pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(OcheColors.SurfaceElevated)
                .border(1.dp, OcheColors.Border, RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleKeypad)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (keypadMode == KeypadMode.TURN_SCORE) "S·D·T" else "123",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = OcheColors.Amber
            )
        }

        IconButton(onClick = onToggleCaller, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = if (callerEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = "Toggle voice caller",
                tint = if (callerEnabled) OcheColors.Emerald else OcheColors.TextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun PlayerScoreCard(
    board: PlayerBoardState,
    displayScore: Int,
    isActive: Boolean,
    isLegStarter: Boolean,
    avg: Double,
    firstNine: Double,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (isActive) OcheColors.EmeraldDark else OcheColors.Surface,
        label = "cardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) OcheColors.Emerald else OcheColors.Border,
        label = "cardBorder"
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(if (isActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Name + Active Indicator
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (isActive) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(OcheColors.Emerald)
                )
                Spacer(Modifier.width(6.dp))
            }
            PlayerAvatar(player = board.player, size = 22.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = board.player.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (isActive) OcheColors.TextPrimary else OcheColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isLegStarter) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "•",
                    color = OcheColors.Amber,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                )
            }
        }

        // Big Remaining Score
        Text(
            text = displayScore.toString(),
            style = MaterialTheme.typography.displayLarge,
            color = if (isActive) Color.White else OcheColors.TextPrimary.copy(alpha = 0.85f),
            maxLines = 1
        )

        // Double-In indicator or Last Visit
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Avg ${formatAverage(avg)} / ${formatAverage(firstNine)}",
                fontSize = 11.sp,
                color = OcheColors.TextSecondary,
                maxLines = 1
            )
            val tagText = when {
                !board.hasOpened -> "DBL IN"
                board.lastVisitWasBust -> "BUST"
                board.lastVisitScore != null -> "Last ${board.lastVisitScore}"
                else -> "${board.dartsInCurrentLeg}d"
            }
            val tagColor = when {
                !board.hasOpened -> OcheColors.Amber
                board.lastVisitWasBust -> OcheColors.Crimson
                else -> OcheColors.TextMuted
            }
            Text(
                text = tagText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = tagColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SetsLegsRibbon(state: MatchState) {
    val p1 = state.players[0]
    val p2 = state.players[1]
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(OcheColors.SurfaceElevated)
            .border(1.dp, OcheColors.Border, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        if (state.config.usesSets) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${p1.setsWon}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = OcheColors.Amber
                )
                Text(
                    text = "${p1.legsWonInSet}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = OcheColors.TextPrimary
                )
            }
            Text(
                text = "SETS  •  LEGS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = OcheColors.TextMuted
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${p2.legsWonInSet}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = OcheColors.TextPrimary
                )
                Text(
                    text = "${p2.setsWon}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = OcheColors.Amber
                )
            }
        } else {
            Text(
                text = "${p1.totalLegsWon}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = OcheColors.Emerald,
                modifier = Modifier.width(36.dp),
                textAlign = TextAlign.Center
            )
            Text(
                text = "LEGS  (SET ${state.currentSetNumber} • LEG ${state.currentLegNumber})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = OcheColors.TextMuted
            )
            Text(
                text = "${p2.totalLegsWon}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = OcheColors.Emerald,
                modifier = Modifier.width(36.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun ContextStrip(
    checkoutRoute: List<String>?,
    bannerMessage: String?,
    bannerIsError: Boolean,
    recentVisits: List<String>
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    bannerMessage != null && bannerIsError -> OcheColors.CrimsonDark
                    checkoutRoute != null -> OcheColors.AmberDark
                    else -> OcheColors.Surface
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    bannerMessage != null && bannerIsError -> OcheColors.Crimson.copy(alpha = 0.6f)
                    checkoutRoute != null -> OcheColors.Amber.copy(alpha = 0.5f)
                    else -> OcheColors.Border
                },
                shape = RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            bannerMessage != null && bannerIsError -> {
                Text(
                    text = bannerMessage,
                    color = OcheColors.Crimson,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            checkoutRoute != null -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "OUT",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = OcheColors.Amber,
                        letterSpacing = 1.sp
                    )
                    checkoutRoute.forEach { target ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(OcheColors.Amber.copy(alpha = 0.18f))
                                .border(1.dp, OcheColors.Amber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = target,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = OcheColors.Amber
                            )
                        }
                    }
                }
            }
            bannerMessage != null -> {
                Text(
                    text = bannerMessage,
                    color = OcheColors.Emerald,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            recentVisits.isNotEmpty() -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "RECENT",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = OcheColors.TextMuted,
                        letterSpacing = 0.8.sp
                    )
                    recentVisits.forEach { score ->
                        Text(
                            text = score,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (score == "BUST") OcheColors.Crimson else OcheColors.TextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(OcheColors.SurfaceElevated)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            else -> {
                Text(
                    text = "Enter visit score or tap a quick button",
                    fontSize = 12.sp,
                    color = OcheColors.TextMuted
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TurnScoreKeypad(
    inputBuffer: String,
    remainingMode: Boolean,
    activeRemaining: Int,
    canUndo: Boolean,
    onDigit: (Int) -> Unit,
    onQuickScore: (Int) -> Unit,
    onClear: () -> Unit,
    onClearLong: () -> Unit,
    onUndo: () -> Unit,
    onToggleRemaining: () -> Unit,
    onSubmit: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Input Action Bar: Undo | Typed Value | REMAINING toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            // Undo button
            Box(
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(OcheColors.SurfaceElevated)
                    .border(1.dp, OcheColors.Border, RoundedCornerShape(12.dp))
                    .clickable(enabled = canUndo, onClick = onUndo),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Undo,
                        contentDescription = "Undo",
                        tint = if (canUndo) OcheColors.TextPrimary else OcheColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "UNDO",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (canUndo) OcheColors.TextPrimary else OcheColors.TextMuted
                    )
                }
            }

            // Input Display Box
            val parsedVal = inputBuffer.toIntOrNull()
            val remPreview = if (remainingMode && parsedVal != null && parsedVal <= activeRemaining) {
                "(-${activeRemaining - parsedVal})"
            } else null

            Box(
                modifier = Modifier
                    .weight(1.6f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(OcheColors.Surface)
                    .border(
                        width = 1.5.dp,
                        color = if (remainingMode) OcheColors.Amber else if (inputBuffer.isNotEmpty()) OcheColors.Emerald else OcheColors.Border,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (inputBuffer.isEmpty()) {
                    Text(
                        text = if (remainingMode) "Enter left..." else "0",
                        fontSize = if (remainingMode) 13.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = OcheColors.TextMuted
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = inputBuffer,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Black,
                            color = if (remainingMode) OcheColors.Amber else OcheColors.TextPrimary
                        )
                        if (remPreview != null) {
                            Text(
                                text = remPreview,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = OcheColors.TextSecondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                    }
                }
            }

            // Remaining Mode toggle ("REMAINING" / like POZOSTAŁO)
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (remainingMode) OcheColors.AmberDark else OcheColors.SurfaceElevated)
                    .border(
                        width = if (remainingMode) 1.5.dp else 1.dp,
                        color = if (remainingMode) OcheColors.Amber else OcheColors.Border,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = onToggleRemaining),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "REMAINING",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (remainingMode) OcheColors.Amber else OcheColors.TextSecondary,
                    letterSpacing = 0.5.sp
                )
            }
        }

        // Row 1: 26 | 1 | 2 | 3 | 60
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            QuickKeyButton(26, Modifier.weight(1f)) { onQuickScore(26) }
            DigitKeyButton(1, Modifier.weight(1f)) { onDigit(1) }
            DigitKeyButton(2, Modifier.weight(1f)) { onDigit(2) }
            DigitKeyButton(3, Modifier.weight(1f)) { onDigit(3) }
            QuickKeyButton(60, Modifier.weight(1f)) { onQuickScore(60) }
        }

        // Row 2: 41 | 4 | 5 | 6 | 85
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            QuickKeyButton(41, Modifier.weight(1f)) { onQuickScore(41) }
            DigitKeyButton(4, Modifier.weight(1f)) { onDigit(4) }
            DigitKeyButton(5, Modifier.weight(1f)) { onDigit(5) }
            DigitKeyButton(6, Modifier.weight(1f)) { onDigit(6) }
            QuickKeyButton(85, Modifier.weight(1f)) { onQuickScore(85) }
        }

        // Row 3: 45 | 7 | 8 | 9 | 100
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            QuickKeyButton(45, Modifier.weight(1f)) { onQuickScore(45) }
            DigitKeyButton(7, Modifier.weight(1f)) { onDigit(7) }
            DigitKeyButton(8, Modifier.weight(1f)) { onDigit(8) }
            DigitKeyButton(9, Modifier.weight(1f)) { onDigit(9) }
            QuickKeyButton(100, Modifier.weight(1f)) { onQuickScore(100) }
        }

        // Row 4: CLR | 0 | NO SCORE / SUBMIT
        Row(modifier = Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            Box(
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(OcheColors.CrimsonDark)
                    .border(1.dp, OcheColors.Crimson.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                    .combinedClickable(
                        onClick = onClear,
                        onLongClick = onClearLong
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Backspace,
                        contentDescription = "Clear",
                        tint = OcheColors.Crimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "CLR",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = OcheColors.TextPrimary
                    )
                }
            }

            DigitKeyButton(0, Modifier.weight(1.4f)) { onDigit(0) }

            val hasInput = inputBuffer.isNotEmpty()
            Box(
                modifier = Modifier
                    .weight(2.2f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (hasInput) OcheColors.Emerald else OcheColors.SurfaceElevated)
                    .border(
                        width = 1.dp,
                        color = if (hasInput) OcheColors.Emerald else OcheColors.Border,
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable(onClick = onSubmit),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (hasInput) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = Color(0xFF04210F),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = if (hasInput) "ENTER" else "NO SCORE",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Black,
                        color = if (hasInput) Color(0xFF04210F) else OcheColors.TextSecondary,
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun DigitKeyButton(digit: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(OcheColors.SurfaceElevated)
            .border(1.dp, OcheColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit.toString(),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = OcheColors.TextPrimary
        )
    }
}

@Composable
private fun QuickKeyButton(score: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(OcheColors.EmeraldSubtle)
            .border(1.dp, OcheColors.Emerald.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = score.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = OcheColors.Emerald
        )
    }
}

@Composable
private fun PerDartKeypad(
    pendingDarts: List<Dart>,
    selectedMultiplier: Int,
    canUndo: Boolean,
    onSelectMultiplier: (Int) -> Unit,
    onDartTapped: (Dart) -> Unit,
    onUndo: () -> Unit,
    onSubmitEarly: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // 3-dart tray + Undo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(56.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(OcheColors.SurfaceElevated)
                    .border(1.dp, OcheColors.Border, RoundedCornerShape(10.dp))
                    .clickable(enabled = canUndo, onClick = onUndo),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) OcheColors.TextPrimary else OcheColors.TextMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            for (i in 0 until 3) {
                val dart = pendingDarts.getOrNull(i)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (dart != null) OcheColors.EmeraldDark else OcheColors.Surface)
                        .border(
                            width = 1.dp,
                            color = if (dart != null) OcheColors.Emerald else OcheColors.Border,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dart?.label() ?: "Dart ${i + 1}",
                        fontSize = if (dart != null) 14.sp else 11.sp,
                        fontWeight = if (dart != null) FontWeight.Bold else FontWeight.Medium,
                        color = if (dart != null) OcheColors.Emerald else OcheColors.TextMuted
                    )
                }
            }
        }

        // Multiplier Bar: Single | Double | Triple
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(1 to "SINGLE", 2 to "DOUBLE", 3 to "TRIPLE").forEach { (mul, label) ->
                val selected = selectedMultiplier == mul
                val accent = when (mul) {
                    2 -> OcheColors.Emerald
                    3 -> OcheColors.Amber
                    else -> OcheColors.TextPrimary
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent.copy(alpha = 0.2f) else OcheColors.SurfaceElevated)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else OcheColors.Border,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectMultiplier(mul) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) accent else OcheColors.TextSecondary
                    )
                }
            }
        }

        // 1..20 Grid (4 rows x 5 cols)
        val prefix = when (selectedMultiplier) {
            2 -> "D"
            3 -> "T"
            else -> ""
        }
        val rows = listOf(
            listOf(1, 2, 3, 4, 5),
            listOf(6, 7, 8, 9, 10),
            listOf(11, 12, 13, 14, 15),
            listOf(16, 17, 18, 19, 20)
        )
        rows.forEach { row ->
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                row.forEach { seg ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(11.dp))
                            .background(OcheColors.SurfaceElevated)
                            .border(1.dp, OcheColors.Border, RoundedCornerShape(11.dp))
                            .clickable { onDartTapped(Dart(seg, selectedMultiplier)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$prefix$seg",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (selectedMultiplier) {
                                2 -> OcheColors.Emerald
                                3 -> OcheColors.Amber
                                else -> OcheColors.TextPrimary
                            }
                        )
                    }
                }
            }
        }

        // Bottom Row: 25 | BULL | MISS | DONE
        Row(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(OcheColors.EmeraldSubtle)
                    .border(1.dp, OcheColors.Emerald.copy(alpha = 0.4f), RoundedCornerShape(11.dp))
                    .clickable { onDartTapped(Dart.OUTER_BULL) },
                contentAlignment = Alignment.Center
            ) {
                Text("25", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = OcheColors.Emerald)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(OcheColors.CrimsonDark)
                    .border(1.dp, OcheColors.Crimson.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                    .clickable { onDartTapped(Dart.BULLSEYE) },
                contentAlignment = Alignment.Center
            ) {
                Text("BULL", fontWeight = FontWeight.Black, fontSize = 14.sp, color = OcheColors.Crimson)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(OcheColors.Surface)
                    .border(1.dp, OcheColors.Border, RoundedCornerShape(11.dp))
                    .clickable { onDartTapped(Dart.MISS) },
                contentAlignment = Alignment.Center
            ) {
                Text("MISS", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = OcheColors.TextSecondary)
            }
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(OcheColors.Emerald)
                    .clickable(onClick = onSubmitEarly),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (pendingDarts.isEmpty()) "0 OUT" else "SUBMIT",
                    fontWeight = FontWeight.Black,
                    fontSize = 13.sp,
                    color = Color(0xFF04210F)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CheckoutDetailsSheet(
    checkoutScore: Int,
    minDarts: Int,
    isDoubleOut: Boolean,
    onConfirm: (dartsUsed: Int, dartsAtDouble: Int) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedDarts by remember(checkoutScore) { mutableIntStateOf(minDarts.coerceIn(1, 3)) }
    var selectedDoubles by remember(checkoutScore) { mutableIntStateOf(if (isDoubleOut) 1 else 0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = OcheColors.SurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "CHECKOUT $checkoutScore!",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = OcheColors.Emerald
                )
                Text(
                    text = "Confirm finishing darts for accurate averages & checkout %",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OcheColors.TextSecondary
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Darts used in finishing visit",
                    style = MaterialTheme.typography.labelLarge,
                    color = OcheColors.TextPrimary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(1, 2, 3).forEach { count ->
                        val enabled = count >= minDarts
                        val selected = selectedDarts == count
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        !enabled -> OcheColors.Background.copy(alpha = 0.4f)
                                        selected -> OcheColors.EmeraldDark
                                        else -> OcheColors.Surface
                                    }
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) OcheColors.Emerald else OcheColors.Border,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(enabled = enabled) {
                                    selectedDarts = count
                                    if (selectedDoubles > count) selectedDoubles = count
                                }
                                .padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$count ${if (count == 1) "Dart" else "Darts"}",
                                fontWeight = FontWeight.Bold,
                                color = when {
                                    !enabled -> OcheColors.TextMuted.copy(alpha = 0.4f)
                                    selected -> OcheColors.Emerald
                                    else -> OcheColors.TextPrimary
                                }
                            )
                        }
                    }
                }
            }

            if (isDoubleOut) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Darts thrown at a double",
                        style = MaterialTheme.typography.labelLarge,
                        color = OcheColors.TextPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(1, 2, 3).forEach { count ->
                            val enabled = count <= selectedDarts
                            val selected = selectedDoubles == count
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            !enabled -> OcheColors.Background.copy(alpha = 0.4f)
                                            selected -> OcheColors.AmberDark
                                            else -> OcheColors.Surface
                                        }
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) OcheColors.Amber else OcheColors.Border,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable(enabled = enabled) { selectedDoubles = count }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$count",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = when {
                                        !enabled -> OcheColors.TextMuted.copy(alpha = 0.4f)
                                        selected -> OcheColors.Amber
                                        else -> OcheColors.TextPrimary
                                    }
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onConfirm(selectedDarts, if (isDoubleOut) selectedDoubles else 0) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = OcheColors.Emerald,
                    contentColor = Color(0xFF04210F)
                )
            ) {
                Text("CONFIRM CHECKOUT", fontWeight = FontWeight.Black, fontSize = 15.sp)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MissedDoubleSheet(
    remainingBefore: Int,
    remainingAfter: Int,
    isBust: Boolean,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = OcheColors.SurfaceElevated
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Darts at Double?",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Bold,
                    color = OcheColors.TextPrimary
                )
                Text(
                    text = if (isBust) {
                        "Bust from $remainingBefore — tap how many darts were aimed at a double"
                    } else {
                        "$remainingBefore → $remainingAfter — tap how many darts were aimed at a double"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OcheColors.TextSecondary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(0, 1, 2, 3).forEach { count ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (count == 0) OcheColors.Surface else OcheColors.AmberDark)
                            .border(
                                width = 1.dp,
                                color = if (count == 0) OcheColors.Border else OcheColors.Amber.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { onSelect(count) }
                            .padding(vertical = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$count",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = if (count == 0) OcheColors.TextPrimary else OcheColors.Amber
                        )
                    }
                }
            }
        }
    }
}
