package com.ochedarts.app.ui.screens.leaderboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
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
import com.ochedarts.app.domain.model.LeaderboardSort
import com.ochedarts.app.domain.model.PlayerLifetimeStats
import com.ochedarts.app.ui.components.EmptyStateCard
import com.ochedarts.app.ui.components.PlayerAvatar
import com.ochedarts.app.ui.components.formatAverage
import com.ochedarts.app.ui.components.formatPercent
import com.ochedarts.app.ui.theme.OcheColors

@Composable
fun LeaderboardScreen(
    repository: OcheRepository,
    onOpenPlayerDetail: (Long) -> Unit
) {
    var gameFilter by remember { mutableStateOf(GameFilter.ALL) }
    var sort by remember { mutableStateOf(LeaderboardSort.WINS) }

    val entries by repository.observeLeaderboard(gameFilter, sort).collectAsState(initial = emptyList())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OcheColors.Background)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Leaderboard",
            style = MaterialTheme.typography.headlineMedium,
            color = OcheColors.TextPrimary
        )

        // Game Filter Row
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GameFilter.entries.forEach { option ->
                val selected = gameFilter == option
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) OcheColors.EmeraldDark else OcheColors.Surface)
                        .border(
                            width = 1.dp,
                            color = if (selected) OcheColors.Emerald else OcheColors.Border,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { gameFilter = option }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = option.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) OcheColors.Emerald else OcheColors.TextSecondary
                    )
                }
            }
        }

        // Sort Chips Row
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LeaderboardSort.entries.forEach { option ->
                val selected = sort == option
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(if (selected) OcheColors.AmberDark else OcheColors.SurfaceElevated)
                        .border(
                            width = 1.dp,
                            color = if (selected) OcheColors.Amber else OcheColors.Border,
                            shape = RoundedCornerShape(20.dp)
                        )
                        .clickable { sort = option }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = option.label,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) OcheColors.Amber else OcheColors.TextSecondary
                    )
                }
            }
        }

        if (entries.isEmpty()) {
            EmptyStateCard(
                title = "No Rankings Yet",
                subtitle = "Complete at least one match to unlock the leaderboard."
            )
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 20.dp)
            ) {
                // Top 3 Podium Card when >= 2 players ranked
                if (entries.size >= 2) {
                    item(key = "podium") {
                        PodiumCard(
                            topEntries = entries.take(3),
                            sort = sort,
                            onSelectPlayer = onOpenPlayerDetail
                        )
                    }
                }

                itemsIndexed(entries, key = { _, item -> item.player.id }) { index, stats ->
                    LeaderboardRow(
                        rank = index + 1,
                        stats = stats,
                        sort = sort,
                        onClick = { onOpenPlayerDetail(stats.player.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PodiumCard(
    topEntries: List<PlayerLifetimeStats>,
    sort: LeaderboardSort,
    onSelectPlayer: (Long) -> Unit
) {
    val first = topEntries.getOrNull(0)
    val second = topEntries.getOrNull(1)
    val third = topEntries.getOrNull(2)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(OcheColors.Surface)
            .border(1.dp, OcheColors.Border, RoundedCornerShape(18.dp))
            .padding(vertical = 16.dp, horizontal = 10.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        if (second != null) {
            PodiumSlot(
                rank = 2,
                stats = second,
                sort = sort,
                medalColor = OcheColors.Silver,
                avatarSize = 44.dp,
                onClick = { onSelectPlayer(second.player.id) },
                modifier = Modifier.weight(1f)
            )
        }
        if (first != null) {
            PodiumSlot(
                rank = 1,
                stats = first,
                sort = sort,
                medalColor = OcheColors.Gold,
                avatarSize = 56.dp,
                onClick = { onSelectPlayer(first.player.id) },
                modifier = Modifier.weight(1.1f)
            )
        }
        if (third != null) {
            PodiumSlot(
                rank = 3,
                stats = third,
                sort = sort,
                medalColor = OcheColors.Bronze,
                avatarSize = 44.dp,
                onClick = { onSelectPlayer(third.player.id) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PodiumSlot(
    rank: Int,
    stats: PlayerLifetimeStats,
    sort: LeaderboardSort,
    medalColor: Color,
    avatarSize: androidx.compose.ui.unit.Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (rank == 1) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = null,
                tint = OcheColors.Gold,
                modifier = Modifier.size(22.dp)
            )
        }
        Box(contentAlignment = Alignment.BottomEnd) {
            PlayerAvatar(player = stats.player, size = avatarSize)
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(medalColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$rank",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = Color(0xFF0B0F14)
                )
            }
        }
        Text(
            text = stats.player.name,
            style = MaterialTheme.typography.titleMedium,
            color = OcheColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = primaryMetricLabel(stats, sort),
            fontSize = 14.sp,
            fontWeight = FontWeight.Black,
            color = medalColor
        )
    }
}

@Composable
private fun LeaderboardRow(
    rank: Int,
    stats: PlayerLifetimeStats,
    sort: LeaderboardSort,
    onClick: () -> Unit
) {
    val rankColor = when (rank) {
        1 -> OcheColors.Gold
        2 -> OcheColors.Silver
        3 -> OcheColors.Bronze
        else -> OcheColors.TextMuted
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(OcheColors.Surface)
            .border(1.dp, OcheColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "#$rank",
            fontSize = 16.sp,
            fontWeight = FontWeight.Black,
            color = rankColor,
            modifier = Modifier.width(32.dp)
        )
        PlayerAvatar(player = stats.player, size = 38.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stats.player.name,
                style = MaterialTheme.typography.titleMedium,
                color = OcheColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${stats.matchesWon}W-${stats.matchesLost}L • Avg ${formatAverage(stats.threeDartAverage)} • Out ${stats.highestCheckout}",
                style = MaterialTheme.typography.labelSmall,
                color = OcheColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = primaryMetricLabel(stats, sort),
            fontSize = 17.sp,
            fontWeight = FontWeight.Black,
            color = OcheColors.Emerald
        )
    }
}

private fun primaryMetricLabel(stats: PlayerLifetimeStats, sort: LeaderboardSort): String = when (sort) {
    LeaderboardSort.WINS -> "${stats.matchesWon}W"
    LeaderboardSort.WIN_RATE -> formatPercent(stats.winRate)
    LeaderboardSort.AVERAGE -> formatAverage(stats.threeDartAverage)
    LeaderboardSort.HIGHEST_CHECKOUT -> if (stats.highestCheckout > 0) "${stats.highestCheckout}" else "—"
    LeaderboardSort.TON_EIGHTIES -> "${stats.count180}"
}
