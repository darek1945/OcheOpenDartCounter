package pl.bbqq.darts.ui.screens.players

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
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
import pl.bbqq.darts.data.repository.DartsRepository
import pl.bbqq.darts.domain.model.GameFilter
import pl.bbqq.darts.domain.model.Player
import pl.bbqq.darts.domain.model.PlayerLifetimeStats
import pl.bbqq.darts.ui.components.*
import pl.bbqq.darts.ui.theme.DartsColors
import kotlinx.coroutines.launch

@Composable
fun PlayersScreen(
    repository: DartsRepository,
    onOpenPlayerDetail: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    val statsList by repository.observeAllPlayerLifetimeStats(GameFilter.ALL).collectAsState(initial = emptyList())

    var showAddDialog by remember { mutableStateOf(false) }
    var editingPlayer by remember { mutableStateOf<Player?>(null) }
    var deletingPlayer by remember { mutableStateOf<Player?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DartsColors.Background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Players",
                        style = MaterialTheme.typography.headlineMedium,
                        color = DartsColors.TextPrimary
                    )
                    Text(
                        text = "Tap any player for full career stats",
                        style = MaterialTheme.typography.bodyMedium,
                        color = DartsColors.TextSecondary
                    )
                }
                FilledTonalButton(
                    onClick = { showAddDialog = true },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = DartsColors.EmeraldDark,
                        contentColor = DartsColors.Emerald
                    )
                ) {
                    Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add", fontWeight = FontWeight.Bold)
                }
            }

            if (statsList.isEmpty()) {
                EmptyStateCard(
                    title = "No Players Yet",
                    subtitle = "Add your dart crew to track career averages, checkouts, and head-to-head records."
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 20.dp)
                ) {
                    items(statsList, key = { it.player.id }) { stats ->
                        PlayerListCard(
                            stats = stats,
                            onClick = { onOpenPlayerDetail(stats.player.id) },
                            onEdit = { editingPlayer = stats.player },
                            onDelete = { deletingPlayer = stats.player }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddOrEditPlayerDialog(
            title = "Add Player",
            initialColorHex = repository.avatarPalette[statsList.size % repository.avatarPalette.size],
            palette = repository.avatarPalette,
            onDismiss = { showAddDialog = false },
            onConfirm = { name, color ->
                showAddDialog = false
                scope.launch { repository.addPlayer(name, color) }
            }
        )
    }

    editingPlayer?.let { player ->
        AddOrEditPlayerDialog(
            title = "Edit Player",
            initialName = player.name,
            initialColorHex = player.avatarColorHex,
            palette = repository.avatarPalette,
            onDismiss = { editingPlayer = null },
            onConfirm = { name, color ->
                editingPlayer = null
                scope.launch { repository.updatePlayer(player.copy(name = name, avatarColorHex = color)) }
            }
        )
    }

    deletingPlayer?.let { player ->
        AlertDialog(
            onDismissRequest = { deletingPlayer = null },
            containerColor = DartsColors.SurfaceElevated,
            title = { Text("Remove ${player.name}?", color = DartsColors.TextPrimary) },
            text = {
                Text(
                    "If this player has recorded matches, they will be archived so your match history remains intact.",
                    color = DartsColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deletingPlayer = null
                        scope.launch { repository.removePlayer(player.id) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DartsColors.Crimson)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingPlayer = null }) {
                    Text("Cancel", color = DartsColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun PlayerListCard(
    stats: PlayerLifetimeStats,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(DartsColors.Surface)
            .border(1.dp, DartsColors.Border, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PlayerAvatar(player = stats.player, size = 44.dp)

        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = stats.player.name,
                style = MaterialTheme.typography.titleMedium,
                color = DartsColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${stats.matchesWon}W - ${stats.matchesLost}L  •  Avg ${formatAverage(stats.threeDartAverage)}  •  180s: ${stats.count180}",
                style = MaterialTheme.typography.bodyMedium,
                color = DartsColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = DartsColors.TextSecondary, modifier = Modifier.size(18.dp))
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove", tint = DartsColors.TextMuted, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
fun PlayerDetailScreen(
    playerId: Long,
    repository: DartsRepository,
    onOpenMatchSummary: (Long) -> Unit,
    onBack: () -> Unit
) {
    var filter by remember { mutableStateOf(GameFilter.ALL) }
    val stats by repository.observePlayerLifetimeStats(playerId, filter).collectAsState(initial = null)
    val allMatches by repository.observeMatchSummaries().collectAsState(initial = emptyList())

    val recentMatches = remember(allMatches, playerId, filter) {
        allMatches.filter { m ->
            m.isCompleted &&
                (m.player1Stats.player.id == playerId || m.player2Stats.player.id == playerId) &&
                (filter.gameType == null || m.config.gameType == filter.gameType)
        }.take(10)
    }

    val s = stats
    if (s == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(DartsColors.Background),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = DartsColors.Emerald)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DartsColors.Background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DartsColors.TextPrimary)
            }
            PlayerAvatar(player = s.player, size = 34.dp)
            Column {
                Text(
                    text = s.player.name,
                    style = MaterialTheme.typography.titleLarge,
                    color = DartsColors.TextPrimary
                )
                Text(
                    text = "${s.matchesPlayed} Matches • ${s.matchesWon} Wins",
                    style = MaterialTheme.typography.labelSmall,
                    color = DartsColors.TextSecondary
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Game Filter Chips
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GameFilter.entries.forEach { option ->
                    val selected = filter == option
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) DartsColors.EmeraldDark else DartsColors.Surface)
                            .border(
                                width = 1.dp,
                                color = if (selected) DartsColors.Emerald else DartsColors.Border,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { filter = option }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) DartsColors.Emerald else DartsColors.TextSecondary
                        )
                    }
                }
            }

            // Key Stat Grid (2 columns)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("3-Dart Avg", formatAverage(s.threeDartAverage), DartsColors.Emerald, Modifier.weight(1f))
                MetricTile("Win Rate", formatPercent(if (s.matchesPlayed > 0) s.winRate else null), DartsColors.Amber, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("First 9 Avg", formatAverage(s.firstNineAverage), DartsColors.TextPrimary, Modifier.weight(1f))
                MetricTile("Checkout %", formatPercent(s.checkoutPercentage), DartsColors.TextPrimary, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Highest Out", if (s.highestCheckout > 0) "${s.highestCheckout}" else "—", DartsColors.Amber, Modifier.weight(1f))
                MetricTile("Best Leg", s.bestLegDarts?.let { "$it darts" } ?: "—", DartsColors.Emerald, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MetricTile("Highest Visit", "${s.highestVisit}", DartsColors.TextPrimary, Modifier.weight(1f))
                MetricTile("Total Darts", "${s.totalDarts}", DartsColors.TextSecondary, Modifier.weight(1f))
            }

            // Ton-plus Breakdown
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(DartsColors.Surface)
                    .border(1.dp, DartsColors.Border, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                TonBadge("100+", s.count100Plus, DartsColors.TextPrimary)
                TonBadge("140+", s.count140Plus, DartsColors.Emerald)
                TonBadge("180", s.count180, DartsColors.Gold)
                TonBadge("Legs Won", s.legsWon, DartsColors.TextSecondary)
            }

            SectionLabel("Recent Matches")
            if (recentMatches.isEmpty()) {
                EmptyStateCard(
                    title = "No Completed Matches",
                    subtitle = "Finish a match to see history here."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    recentMatches.forEach { m ->
                        val won = m.winnerPlayerId == playerId
                        val opponent = if (m.player1Stats.player.id == playerId) m.player2Stats.player else m.player1Stats.player
                        val myStats = if (m.player1Stats.player.id == playerId) m.player1Stats else m.player2Stats
                        val oppStats = if (m.player1Stats.player.id == playerId) m.player2Stats else m.player1Stats

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(DartsColors.Surface)
                                .border(1.dp, DartsColors.Border, RoundedCornerShape(14.dp))
                                .clickable { onOpenMatchSummary(m.matchId) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (won) DartsColors.EmeraldDark else DartsColors.CrimsonDark)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = if (won) "W" else "L",
                                        fontWeight = FontWeight.Black,
                                        color = if (won) DartsColors.Emerald else DartsColors.Crimson,
                                        fontSize = 12.sp
                                    )
                                }
                                Column {
                                    Text(
                                        text = "vs ${opponent.name}",
                                        fontWeight = FontWeight.SemiBold,
                                        color = DartsColors.TextPrimary
                                    )
                                    Text(
                                        text = "${m.config.gameType.label} • Avg ${formatAverage(myStats.threeDartAverage)} • ${formatDateTime(m.startedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DartsColors.TextSecondary
                                    )
                                }
                            }
                            Text(
                                text = "${myStats.legsWon} - ${oppStats.legsWon}",
                                fontWeight = FontWeight.Black,
                                fontSize = 16.sp,
                                color = DartsColors.TextPrimary
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(DartsColors.Surface)
            .border(1.dp, DartsColors.Border, RoundedCornerShape(16.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = DartsColors.TextMuted)
        Text(text = value, fontSize = 24.sp, fontWeight = FontWeight.Black, color = valueColor)
    }
}

@Composable
private fun TonBadge(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = "$count", fontSize = 22.sp, fontWeight = FontWeight.Black, color = color)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = DartsColors.TextMuted)
    }
}
