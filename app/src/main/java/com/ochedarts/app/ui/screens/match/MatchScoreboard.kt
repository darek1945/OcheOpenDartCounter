package com.ochedarts.app.ui.screens.match

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ochedarts.app.data.repository.KeypadMode
import com.ochedarts.app.domain.model.MatchState
import com.ochedarts.app.domain.model.PlayerBoardState
import com.ochedarts.app.ui.components.PlayerAvatar
import com.ochedarts.app.ui.components.formatAverage
import com.ochedarts.app.ui.theme.OcheColors

@Composable
internal fun MatchTopBar(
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
internal fun PlayerScoreCard(
    board: PlayerBoardState,
    displayScore: Int,
    isActive: Boolean,
    isLegStarter: Boolean,
    matchAvg: Double,
    legAvg: Double,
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
            .padding(horizontal = 12.dp, vertical = 9.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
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

        // Match 3-dart Avg & Current Leg 3-dart Avg
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Match ${formatAverage(matchAvg)}",
                fontSize = 11.sp,
                color = OcheColors.TextSecondary,
                maxLines = 1
            )
            Text(
                text = "Leg ${formatAverage(legAvg)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) OcheColors.Emerald else OcheColors.TextPrimary,
                maxLines = 1
            )
        }

        // Darts in current leg + Last Visit / Status
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${board.dartsInCurrentLeg} darts",
                fontSize = 10.sp,
                color = OcheColors.TextMuted,
                maxLines = 1
            )
            val tagText = when {
                !board.hasOpened -> "DBL IN"
                board.lastVisitWasBust -> "BUST"
                board.lastVisitScore != null -> "Last ${board.lastVisitScore}"
                else -> "—"
            }
            val tagColor = when {
                !board.hasOpened -> OcheColors.Amber
                board.lastVisitWasBust -> OcheColors.Crimson
                else -> OcheColors.TextMuted
            }
            Text(
                text = tagText,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = tagColor,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun SetsLegsRibbon(state: MatchState) {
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
internal fun ContextStrip(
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
