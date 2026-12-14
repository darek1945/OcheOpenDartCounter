package com.ochedarts.app.ui.screens.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ochedarts.app.data.repository.OcheRepository
import com.ochedarts.app.domain.model.*
import com.ochedarts.app.ui.components.AddOrEditPlayerDialog
import com.ochedarts.app.ui.components.PlayerAvatar
import com.ochedarts.app.ui.components.SectionLabel
import com.ochedarts.app.ui.theme.OcheColors
import kotlinx.coroutines.launch

@Composable
fun NewMatchScreen(
    repository: OcheRepository,
    onStartMatch: (Long) -> Unit,
    onResumeMatch: (Long) -> Unit,
    onOpenSettings: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val players by repository.observeActivePlayers().collectAsState(initial = emptyList())
    val incompleteMatch by repository.observeLatestIncompleteMatch().collectAsState(initial = null)

    var player1Id by remember { mutableStateOf<Long?>(null) }
    var player2Id by remember { mutableStateOf<Long?>(null) }

    // Auto-select first two players when list loads
    LaunchedEffect(players) {
        if (players.isNotEmpty()) {
            if (player1Id == null || players.none { it.id == player1Id }) {
                player1Id = players.first().id
            }
            if (player2Id == null || player2Id == player1Id || players.none { it.id == player2Id }) {
                player2Id = players.firstOrNull { it.id != player1Id }?.id
            }
        }
    }

    var gameType by remember { mutableStateOf(GameType.X501) }
    var format by remember { mutableStateOf(MatchFormat.BEST_OF) }
    var setsCount by remember { mutableIntStateOf(1) }
    var legsCount by remember { mutableIntStateOf(5) }
    var outRule by remember { mutableStateOf(OutRule.DOUBLE_OUT) }
    var inRule by remember { mutableStateOf(InRule.STRAIGHT_IN) }

    var selectingSlot by remember { mutableStateOf<Int?>(null) } // 1 or 2
    var showAddPlayerDialog by remember { mutableStateOf(false) }
    var addPlayerTargetSlot by remember { mutableStateOf<Int?>(null) }

    val player1 = players.firstOrNull { it.id == player1Id }
    val player2 = players.firstOrNull { it.id == player2Id }
    val config = GameConfig(
        gameType = gameType,
        inRule = inRule,
        outRule = outRule,
        format = format,
        setsCount = setsCount,
        legsCount = legsCount
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OcheColors.Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "OCHE",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp,
                        color = OcheColors.TextPrimary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(OcheColors.EmeraldDark)
                            .border(1.dp, OcheColors.Emerald.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "1v1",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = OcheColors.Emerald
                        )
                    }
                }
                Text(
                    text = "Open Dart Counter",
                    style = MaterialTheme.typography.bodyMedium,
                    color = OcheColors.TextSecondary
                )
            }
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(OcheColors.Surface)
                    .border(1.dp, OcheColors.Border, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    tint = OcheColors.TextSecondary
                )
            }
        }

        // Resume unfinished match banner
        incompleteMatch?.let { match ->
            ResumeMatchBanner(
                match = match,
                onResume = { onResumeMatch(match.matchId) },
                onDiscard = {
                    scope.launch { repository.deleteMatch(match.matchId) }
                }
            )
        }

        // Players 1v1 Card
        SetupCard(title = "Players") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PlayerSlotButton(
                    label = "PLAYER 1",
                    player = player1,
                    modifier = Modifier.weight(1f),
                    onClick = { selectingSlot = 1 }
                )

                IconButton(
                    onClick = {
                        val tmp = player1Id
                        player1Id = player2Id
                        player2Id = tmp
                    },
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(OcheColors.SurfaceElevated)
                        .border(1.dp, OcheColors.Border, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Swap players",
                        tint = OcheColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                PlayerSlotButton(
                    label = "PLAYER 2",
                    player = player2,
                    modifier = Modifier.weight(1f),
                    onClick = { selectingSlot = 2 }
                )
            }
        }

        // Game Mode (501 / 301)
        SetupCard(title = "Game") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                listOf(GameType.X501, GameType.X301).forEach { type ->
                    val selected = gameType == type
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (selected) OcheColors.EmeraldDark else OcheColors.SurfaceElevated)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) OcheColors.Emerald else OcheColors.Border,
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { gameType = type }
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = type.label,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.Black,
                                color = if (selected) OcheColors.Emerald else OcheColors.TextPrimary
                            )
                            Text(
                                text = if (type == GameType.X501) "Classic Pro" else "Fast Game",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) OcheColors.Emerald.copy(alpha = 0.85f) else OcheColors.TextMuted
                            )
                        }
                    }
                }
            }
        }

        // Match Format (First to / Best of + Sets & Legs)
        SetupCard(title = "Match Format") {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // First to / Best of segmented control
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(OcheColors.Background)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MatchFormat.entries.forEach { option ->
                        val selected = format == option
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (selected) OcheColors.SurfaceElevated else Color.Transparent)
                                .border(
                                    width = if (selected) 1.dp else 0.dp,
                                    color = if (selected) OcheColors.Emerald.copy(alpha = 0.6f) else Color.Transparent,
                                    shape = RoundedCornerShape(9.dp)
                                )
                                .clickable {
                                    format = option
                                    if (option == MatchFormat.BEST_OF) {
                                        if (legsCount % 2 == 0) legsCount = (legsCount + 1).coerceAtMost(21)
                                        if (setsCount > 1 && setsCount % 2 == 0) setsCount = (setsCount + 1).coerceAtMost(13)
                                    }
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = option.label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) OcheColors.Emerald else OcheColors.TextSecondary,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Sets & Legs steppers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CountStepper(
                        label = if (setsCount == 1) "Sets (Off)" else "Sets",
                        value = setsCount,
                        onDecrement = {
                            val step = if (format == MatchFormat.BEST_OF && setsCount > 3) 2 else if (format == MatchFormat.BEST_OF && setsCount == 3) 2 else 1
                            setsCount = (setsCount - step).coerceAtLeast(1)
                        },
                        onIncrement = {
                            val step = if (format == MatchFormat.BEST_OF) 2 else 1
                            setsCount = (setsCount + step).coerceAtMost(13)
                        },
                        modifier = Modifier.weight(1f)
                    )
                    CountStepper(
                        label = if (setsCount > 1) "Legs / Set" else "Legs",
                        value = legsCount,
                        onDecrement = {
                            val step = if (format == MatchFormat.BEST_OF) 2 else 1
                            legsCount = (legsCount - step).coerceAtLeast(1)
                        },
                        onIncrement = {
                            val step = if (format == MatchFormat.BEST_OF) 2 else 1
                            legsCount = (legsCount + step).coerceAtMost(21)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live summary pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(OcheColors.Background)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = config.shortSummary(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = OcheColors.TextPrimary
                    )
                    Text(
                        text = if (config.usesSets) {
                            "${config.setsToWin}S / ${config.legsToWinSet}L to win"
                        } else {
                            "First to ${config.legsToWinSet}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = OcheColors.Emerald
                    )
                }
            }
        }

        // In / Out Rules
        SetupCard(title = "Checkout Rules") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleChip(
                        label = "Double Out",
                        selected = outRule == OutRule.DOUBLE_OUT,
                        modifier = Modifier.weight(1f),
                        onClick = { outRule = OutRule.DOUBLE_OUT }
                    )
                    RuleChip(
                        label = "Straight Out",
                        selected = outRule == OutRule.STRAIGHT_OUT,
                        modifier = Modifier.weight(1f),
                        onClick = { outRule = OutRule.STRAIGHT_OUT }
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RuleChip(
                        label = "Straight In",
                        selected = inRule == InRule.STRAIGHT_IN,
                        modifier = Modifier.weight(1f),
                        onClick = { inRule = InRule.STRAIGHT_IN }
                    )
                    RuleChip(
                        label = "Double In",
                        selected = inRule == InRule.DOUBLE_IN,
                        modifier = Modifier.weight(1f),
                        onClick = { inRule = InRule.DOUBLE_IN }
                    )
                }
            }
        }

        // Start Match CTA
        val canStart = player1 != null && player2 != null && player1.id != player2.id
        Button(
            onClick = {
                if (player1 != null && player2 != null) {
                    scope.launch {
                        val matchId = repository.createMatch(
                            config = config,
                            player1 = player1,
                            player2 = player2,
                            startingPlayerIndex = 0
                        )
                        onStartMatch(matchId)
                    }
                }
            },
            enabled = canStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OcheColors.Emerald,
                contentColor = Color(0xFF04210F)
            )
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "START ${gameType.label} MATCH",
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                letterSpacing = 1.sp
            )
        }

        if (!canStart) {
            Text(
                text = "Add at least 2 distinct players to start a 1v1 match.",
                style = MaterialTheme.typography.bodyMedium,
                color = OcheColors.Amber,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }

        Spacer(Modifier.height(8.dp))
    }

    // Player Picker Dialog
    selectingSlot?.let { slot ->
        val otherId = if (slot == 1) player2Id else player1Id
        AlertDialog(
            onDismissRequest = { selectingSlot = null },
            containerColor = OcheColors.SurfaceElevated,
            title = { Text("Select Player $slot", color = OcheColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    players.forEach { p ->
                        val isTaken = p.id == otherId
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isTaken) OcheColors.Background.copy(alpha = 0.5f)
                                    else OcheColors.Surface
                                )
                                .clickable(enabled = !isTaken) {
                                    if (slot == 1) player1Id = p.id else player2Id = p.id
                                    selectingSlot = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            PlayerAvatar(player = p, size = 34.dp)
                            Text(
                                text = p.name,
                                color = if (isTaken) OcheColors.TextMuted else OcheColors.TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            if (isTaken) {
                                Text(
                                    text = "Opponent",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OcheColors.TextMuted
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = {
                            addPlayerTargetSlot = slot
                            selectingSlot = null
                            showAddPlayerDialog = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                        border = androidx.compose.foundation.BorderStroke(1.dp, OcheColors.Emerald)
                    ) {
                        Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = OcheColors.Emerald)
                        Spacer(Modifier.width(8.dp))
                        Text("Create New Player", color = OcheColors.Emerald, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectingSlot = null }) {
                    Text("Close", color = OcheColors.TextSecondary)
                }
            }
        )
    }

    if (showAddPlayerDialog) {
        AddOrEditPlayerDialog(
            title = "New Player",
            initialColorHex = repository.avatarPalette[players.size % repository.avatarPalette.size],
            palette = repository.avatarPalette,
            onDismiss = { showAddPlayerDialog = false },
            onConfirm = { name, color ->
                showAddPlayerDialog = false
                scope.launch {
                    val newId = repository.addPlayer(name, color)
                    when (addPlayerTargetSlot) {
                        1 -> player1Id = newId
                        2 -> player2Id = newId
                    }
                }
            }
        )
    }
}

@Composable
private fun ResumeMatchBanner(
    match: MatchSummary,
    onResume: () -> Unit,
    onDiscard: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(OcheColors.AmberDark)
            .border(1.dp, OcheColors.Amber.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
            .clickable(onClick = onResume)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.PlayCircle,
            contentDescription = null,
            tint = OcheColors.Amber,
            modifier = Modifier.size(30.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Match in Progress",
                style = MaterialTheme.typography.labelSmall,
                color = OcheColors.Amber,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${match.player1Stats.player.name} vs ${match.player2Stats.player.name}",
                style = MaterialTheme.typography.titleMedium,
                color = OcheColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${match.config.gameType.label} • ${match.player1Stats.legsWon} - ${match.player2Stats.legsWon} Legs",
                style = MaterialTheme.typography.bodyMedium,
                color = OcheColors.TextSecondary
            )
        }
        IconButton(onClick = onDiscard) {
            Icon(Icons.Rounded.Close, contentDescription = "Discard", tint = OcheColors.TextSecondary)
        }
    }
}

@Composable
private fun SetupCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(OcheColors.Surface)
            .border(1.dp, OcheColors.Border, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SectionLabel(title)
        content()
    }
}

@Composable
private fun PlayerSlotButton(
    label: String,
    player: Player?,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(OcheColors.SurfaceElevated)
            .border(1.dp, OcheColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OcheColors.TextMuted
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (player != null) {
                PlayerAvatar(player = player, size = 30.dp)
                Text(
                    text = player.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = OcheColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            } else {
                Text(
                    text = "Select...",
                    style = MaterialTheme.typography.titleMedium,
                    color = OcheColors.TextMuted
                )
            }
        }
    }
}

@Composable
private fun CountStepper(
    label: String,
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(OcheColors.SurfaceElevated)
            .border(1.dp, OcheColors.Border, RoundedCornerShape(14.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OcheColors.TextSecondary
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onDecrement,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(OcheColors.Background)
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease", tint = OcheColors.TextPrimary)
            }
            Text(
                text = value.toString(),
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = OcheColors.TextPrimary
            )
            IconButton(
                onClick = onIncrement,
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(OcheColors.Background)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase", tint = OcheColors.Emerald)
            }
        }
    }
}

@Composable
private fun RuleChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) OcheColors.EmeraldDark else OcheColors.SurfaceElevated)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) OcheColors.Emerald else OcheColors.Border,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) OcheColors.Emerald else OcheColors.TextSecondary
        )
    }
}
