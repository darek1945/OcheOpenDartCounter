package com.ochedarts.app.ui.screens.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PlayArrow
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
import com.ochedarts.app.domain.model.GameFilter
import com.ochedarts.app.domain.model.MatchSummary
import com.ochedarts.app.ui.components.EmptyStateCard
import com.ochedarts.app.ui.components.PlayerAvatar
import com.ochedarts.app.ui.components.formatAverage
import com.ochedarts.app.ui.components.formatDateTime
import com.ochedarts.app.ui.theme.OcheColors
import kotlinx.coroutines.launch

@Composable
fun MatchHistoryScreen(
    repository: OcheRepository,
    onOpenSummary: (Long) -> Unit,
    onResumeMatch: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()
    val matches by repository.observeMatchSummaries().collectAsState(initial = emptyList())
    var filter by remember { mutableStateOf(GameFilter.ALL) }
    var deleteCandidate by remember { mutableStateOf<MatchSummary?>(null) }

    val filtered = remember(matches, filter) {
        matches.filter { m ->
            filter.gameType == null || m.config.gameType == filter.gameType
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OcheColors.Background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Match History",
            style = MaterialTheme.typography.headlineMedium,
            color = OcheColors.TextPrimary
        )

        // Filter Chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameFilter.entries.forEach { option ->
                val selected = filter == option
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) OcheColors.EmeraldDark else OcheColors.Surface)
                        .border(
                            width = 1.dp,
                            color = if (selected) OcheColors.Emerald else OcheColors.Border,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { filter = option }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) OcheColors.Emerald else OcheColors.TextSecondary
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateCard(
                title = "No Matches Recorded Yet",
                subtitle = "Start a 301 or 501 match from the Play tab — every visit and stat is saved automatically."
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.matchId }) { match ->
                    MatchHistoryCard(
                        match = match,
                        onClick = {
                            if (match.isCompleted) onOpenSummary(match.matchId)
                            else onResumeMatch(match.matchId)
                        },
                        onResume = { onResumeMatch(match.matchId) },
                        onDelete = { deleteCandidate = match }
                    )
                }
            }
        }
    }

    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = OcheColors.SurfaceElevated,
            title = { Text("Delete Match?", color = OcheColors.TextPrimary) },
            text = {
                Text(
                    "This removes the match and its stats from player averages and the leaderboard.",
                    color = OcheColors.TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        deleteCandidate = null
                        scope.launch { repository.deleteMatch(target.matchId) }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OcheColors.Crimson)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel", color = OcheColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MatchHistoryCard(
    match: MatchSummary,
    onClick: () -> Unit,
    onResume: () -> Unit,
    onDelete: () -> Unit
) {
    val p1 = match.player1Stats
    val p2 = match.player2Stats
    val p1Won = match.winnerPlayerId == p1.player.id
    val p2Won = match.winnerPlayerId == p2.player.id

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(OcheColors.Surface)
            .border(
                width = 1.dp,
                color = if (!match.isCompleted) OcheColors.Amber.copy(alpha = 0.5f) else OcheColors.Border,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(OcheColors.SurfaceElevated)
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = match.config.rulesBadge(),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = OcheColors.Emerald
                    )
                }
                Text(
                    text = formatDateTime(match.startedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = OcheColors.TextMuted
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!match.isCompleted) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(OcheColors.AmberDark)
                            .clickable(onClick = onResume)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = OcheColors.Amber, modifier = Modifier.size(14.dp))
                            Text("RESUME", fontSize = 10.sp, fontWeight = FontWeight.Black, color = OcheColors.Amber)
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete match",
                        tint = OcheColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Players & Score
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PlayerAvatar(player = p1.player, size = 30.dp)
                Column {
                    Text(
                        text = p1.player.name,
                        fontWeight = if (p1Won) FontWeight.Black else FontWeight.SemiBold,
                        color = if (p1Won) OcheColors.Emerald else OcheColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Avg ${formatAverage(p1.threeDartAverage)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OcheColors.TextSecondary
                    )
                }
            }

            val scoreDisplay = if (match.config.usesSets) {
                "${p1.setsWon} - ${p2.setsWon}"
            } else {
                "${p1.legsWon} - ${p2.legsWon}"
            }
            Text(
                text = scoreDisplay,
                fontSize = 22.sp,
                fontWeight = FontWeight.Black,
                color = OcheColors.TextPrimary,
                modifier = Modifier.padding(horizontal = 10.dp)
            )

            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = p2.player.name,
                        fontWeight = if (p2Won) FontWeight.Black else FontWeight.SemiBold,
                        color = if (p2Won) OcheColors.Emerald else OcheColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Avg ${formatAverage(p2.threeDartAverage)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = OcheColors.TextSecondary
                    )
                }
                Spacer(Modifier.width(8.dp))
                PlayerAvatar(player = p2.player, size = 30.dp)
            }
        }
    }
}
