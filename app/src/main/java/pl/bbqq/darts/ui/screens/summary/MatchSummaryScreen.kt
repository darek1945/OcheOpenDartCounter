package pl.bbqq.darts.ui.screens.summary

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.bbqq.darts.data.repository.DartsRepository
import pl.bbqq.darts.domain.model.MatchSummary
import pl.bbqq.darts.ui.components.PlayerAvatar
import pl.bbqq.darts.ui.components.formatAverage
import pl.bbqq.darts.ui.components.formatDateTime
import pl.bbqq.darts.ui.components.formatPercent
import pl.bbqq.darts.ui.theme.DartsColors
import kotlinx.coroutines.launch

@Composable
fun MatchSummaryScreen(
    matchId: Long,
    repository: DartsRepository,
    onRematch: (Long) -> Unit,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var summary by remember { mutableStateOf<MatchSummary?>(null) }

    LaunchedEffect(matchId) {
        summary = repository.getMatchSummary(matchId)
    }

    val match = summary
    if (match == null) {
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

    val p1 = match.player1Stats
    val p2 = match.player2Stats
    val winnerName = when (match.winnerPlayerId) {
        p1.player.id -> p1.player.name
        p2.player.id -> p2.player.name
        else -> null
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = DartsColors.TextPrimary)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Match Statistics",
                    style = MaterialTheme.typography.titleLarge,
                    color = DartsColors.TextPrimary
                )
                Text(
                    text = "${match.config.rulesBadge()} • ${match.config.shortSummary()} • ${formatDateTime(match.startedAt)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = DartsColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
            // Winner Hero Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(DartsColors.Surface)
                    .border(1.5.dp, DartsColors.Emerald.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (winnerName != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(DartsColors.AmberDark)
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = DartsColors.Gold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "$winnerName WINS",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = DartsColors.Gold,
                            letterSpacing = 1.sp
                        )
                    }
                } else {
                    Text(
                        text = "IN PROGRESS",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = DartsColors.Amber
                    )
                }

                // Scoreboard Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlayerAvatar(player = p1.player, size = 44.dp)
                        Text(
                            text = p1.player.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = DartsColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    ) {
                        val scoreText = if (match.config.usesSets) {
                            "${p1.setsWon}  –  ${p2.setsWon}"
                        } else {
                            "${p1.legsWon}  –  ${p2.legsWon}"
                        }
                        Text(
                            text = scoreText,
                            fontSize = 34.sp,
                            fontWeight = FontWeight.Black,
                            color = DartsColors.TextPrimary
                        )
                        Text(
                            text = if (match.config.usesSets) {
                                "SETS (${p1.legsWon}–${p2.legsWon} Legs)"
                            } else "LEGS",
                            style = MaterialTheme.typography.labelSmall,
                            color = DartsColors.TextMuted
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PlayerAvatar(player = p2.player, size = 44.dp)
                        Text(
                            text = p2.player.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = DartsColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Head-to-Head Comparison Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(DartsColors.Surface)
                    .border(1.dp, DartsColors.Border, RoundedCornerShape(18.dp))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                StatComparisonRow(
                    label = "3-Dart Average",
                    leftText = formatAverage(p1.threeDartAverage),
                    rightText = formatAverage(p2.threeDartAverage),
                    leftVal = p1.threeDartAverage,
                    rightVal = p2.threeDartAverage
                )
                StatComparisonRow(
                    label = "First 9 Average",
                    leftText = formatAverage(p1.firstNineAverage),
                    rightText = formatAverage(p2.firstNineAverage),
                    leftVal = p1.firstNineAverage,
                    rightVal = p2.firstNineAverage
                )
                StatComparisonRow(
                    label = "Checkout %",
                    leftText = if (p1.dartsAtDouble > 0) "${formatPercent(p1.checkoutPercentage)} (${p1.checkoutsHit}/${p1.dartsAtDouble})" else "—",
                    rightText = if (p2.dartsAtDouble > 0) "${formatPercent(p2.checkoutPercentage)} (${p2.checkoutsHit}/${p2.dartsAtDouble})" else "—",
                    leftVal = p1.checkoutPercentage ?: 0.0,
                    rightVal = p2.checkoutPercentage ?: 0.0
                )
                StatComparisonRow(
                    label = "Highest Checkout",
                    leftText = if (p1.highestCheckout > 0) "${p1.highestCheckout}" else "—",
                    rightText = if (p2.highestCheckout > 0) "${p2.highestCheckout}" else "—",
                    leftVal = p1.highestCheckout.toDouble(),
                    rightVal = p2.highestCheckout.toDouble()
                )
                StatComparisonRow(
                    label = "Best Leg (Darts)",
                    leftText = p1.bestLegDarts?.toString() ?: "—",
                    rightText = p2.bestLegDarts?.toString() ?: "—",
                    leftVal = p1.bestLegDarts?.let { -it.toDouble() } ?: Double.NEGATIVE_INFINITY,
                    rightVal = p2.bestLegDarts?.let { -it.toDouble() } ?: Double.NEGATIVE_INFINITY,
                    showBar = false
                )
                StatComparisonRow(
                    label = "Highest Visit",
                    leftText = "${p1.highestVisit}",
                    rightText = "${p2.highestVisit}",
                    leftVal = p1.highestVisit.toDouble(),
                    rightVal = p2.highestVisit.toDouble()
                )

                HorizontalDivider(color = DartsColors.Border)

                StatComparisonRow("180s", "${p1.count180}", "${p2.count180}", p1.count180.toDouble(), p2.count180.toDouble(), showBar = false)
                StatComparisonRow("140+", "${p1.count140Plus}", "${p2.count140Plus}", p1.count140Plus.toDouble(), p2.count140Plus.toDouble(), showBar = false)
                StatComparisonRow("100+", "${p1.count100Plus}", "${p2.count100Plus}", p1.count100Plus.toDouble(), p2.count100Plus.toDouble(), showBar = false)
                StatComparisonRow("80+", "${p1.count80Plus}", "${p2.count80Plus}", p1.count80Plus.toDouble(), p2.count80Plus.toDouble(), showBar = false)
                StatComparisonRow("60+", "${p1.count60Plus}", "${p2.count60Plus}", p1.count60Plus.toDouble(), p2.count60Plus.toDouble(), showBar = false)

                HorizontalDivider(color = DartsColors.Border)

                StatComparisonRow("Total Darts", "${p1.totalDarts}", "${p2.totalDarts}", 0.0, 0.0, showBar = false, highlightLeader = false)
                StatComparisonRow("Busts", "${p1.bustCount}", "${p2.bustCount}", 0.0, 0.0, showBar = false, highlightLeader = false)
            }

            Spacer(Modifier.height(4.dp))
        }

        // Bottom Action Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, DartsColors.Border)
            ) {
                Text("Done", color = DartsColors.TextPrimary, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = {
                    scope.launch {
                        val newMatchId = repository.createMatch(
                            config = match.config,
                            player1 = p1.player,
                            player2 = p2.player,
                            startingPlayerIndex = 0
                        )
                        onRematch(newMatchId)
                    }
                },
                modifier = Modifier
                    .weight(1.3f)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DartsColors.Emerald,
                    contentColor = Color(0xFF04210F)
                )
            ) {
                Icon(Icons.Rounded.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("REMATCH", fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun StatComparisonRow(
    label: String,
    leftText: String,
    rightText: String,
    leftVal: Double,
    rightVal: Double,
    showBar: Boolean = true,
    highlightLeader: Boolean = true
) {
    val leftLeads = highlightLeader && leftVal > rightVal
    val rightLeads = highlightLeader && rightVal > leftVal

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = leftText,
                fontWeight = if (leftLeads) FontWeight.Black else FontWeight.SemiBold,
                color = if (leftLeads) DartsColors.Emerald else DartsColors.TextPrimary,
                fontSize = 14.sp,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = DartsColors.TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1.1f)
            )
            Text(
                text = rightText,
                fontWeight = if (rightLeads) FontWeight.Black else FontWeight.SemiBold,
                color = if (rightLeads) DartsColors.Emerald else DartsColors.TextPrimary,
                fontSize = 14.sp,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f)
            )
        }

        if (showBar) {
            val total = (leftVal.coerceAtLeast(0.0) + rightVal.coerceAtLeast(0.0)).coerceAtLeast(0.001)
            val leftFraction = (leftVal.coerceAtLeast(0.0) / total).toFloat().coerceIn(0f, 1f)
            val rightFraction = (rightVal.coerceAtLeast(0.0) / total).toFloat().coerceIn(0f, 1f)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(DartsColors.Background),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterEnd) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(leftFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (leftLeads) DartsColors.Emerald else DartsColors.TextMuted.copy(alpha = 0.5f))
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.CenterStart) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(rightFraction)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (rightLeads) DartsColors.Emerald else DartsColors.TextMuted.copy(alpha = 0.5f))
                    )
                }
            }
        }
    }
}
