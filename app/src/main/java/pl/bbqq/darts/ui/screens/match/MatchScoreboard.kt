package pl.bbqq.darts.ui.screens.match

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
import pl.bbqq.darts.data.repository.KeypadMode
import pl.bbqq.darts.domain.model.MatchState
import pl.bbqq.darts.domain.model.PlayerBoardState
import pl.bbqq.darts.ui.components.PlayerAvatar
import pl.bbqq.darts.ui.components.formatAverage
import pl.bbqq.darts.ui.theme.DartsColors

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
                tint = DartsColors.TextPrimary
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = state.config.rulesBadge(),
                style = MaterialTheme.typography.titleMedium,
                color = DartsColors.TextPrimary,
                maxLines = 1
            )
            Text(
                text = state.config.shortSummary(),
                style = MaterialTheme.typography.labelSmall,
                color = DartsColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (state.canSwitchStarter) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(DartsColors.SurfaceElevated)
                    .border(1.dp, DartsColors.Border, RoundedCornerShape(10.dp))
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
                        tint = DartsColors.Emerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Starter",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = DartsColors.TextPrimary
                    )
                }
            }
        }

        // Keypad mode switch pill
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(DartsColors.SurfaceElevated)
                .border(1.dp, DartsColors.Border, RoundedCornerShape(10.dp))
                .clickable(onClick = onToggleKeypad)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Text(
                text = if (keypadMode == KeypadMode.TURN_SCORE) "S·D·T" else "123",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = DartsColors.Amber
            )
        }

        IconButton(onClick = onToggleCaller, modifier = Modifier.size(36.dp)) {
            Icon(
                imageVector = if (callerEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                contentDescription = "Toggle voice caller",
                tint = if (callerEnabled) DartsColors.Emerald else DartsColors.TextMuted,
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
        targetValue = if (isActive) DartsColors.EmeraldDark else DartsColors.Surface,
        label = "cardBg"
    )
    val borderColor by animateColorAsState(
        targetValue = if (isActive) DartsColors.Emerald else DartsColors.Border,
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
                        .background(DartsColors.Emerald)
                )
                Spacer(Modifier.width(6.dp))
            }
            PlayerAvatar(player = board.player, size = 22.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                text = board.player.name,
                style = MaterialTheme.typography.titleMedium,
                color = if (isActive) DartsColors.TextPrimary else DartsColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isLegStarter) {
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "•",
                    color = DartsColors.Amber,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp
                )
            }
        }

        // Big Remaining Score
        Text(
            text = displayScore.toString(),
            style = MaterialTheme.typography.displayLarge,
            color = if (isActive) Color.White else DartsColors.TextPrimary.copy(alpha = 0.85f),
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
                color = DartsColors.TextSecondary,
                maxLines = 1
            )
            Text(
                text = "Leg ${formatAverage(legAvg)}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isActive) DartsColors.Emerald else DartsColors.TextPrimary,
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
                color = DartsColors.TextMuted,
                maxLines = 1
            )
            val tagText = when {
                !board.hasOpened -> "DBL IN"
                board.lastVisitWasBust -> "BUST"
                board.lastVisitScore != null -> "Last ${board.lastVisitScore}"
                else -> "—"
            }
            val tagColor = when {
                !board.hasOpened -> DartsColors.Amber
                board.lastVisitWasBust -> DartsColors.Crimson
                else -> DartsColors.TextMuted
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
            .background(DartsColors.SurfaceElevated)
            .border(1.dp, DartsColors.Border, RoundedCornerShape(12.dp))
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
                    color = DartsColors.Amber
                )
                Text(
                    text = "${p1.legsWonInSet}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = DartsColors.TextPrimary
                )
            }
            Text(
                text = "SETS  •  LEGS",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = DartsColors.TextMuted
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${p2.legsWonInSet}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = DartsColors.TextPrimary
                )
                Text(
                    text = "${p2.setsWon}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Black,
                    color = DartsColors.Amber
                )
            }
        } else {
            Text(
                text = "${p1.totalLegsWon}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = DartsColors.Emerald,
                modifier = Modifier.width(36.dp),
                textAlign = TextAlign.Center
            )
            Text(
                text = "LEGS  (SET ${state.currentSetNumber} • LEG ${state.currentLegNumber})",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
                color = DartsColors.TextMuted
            )
            Text(
                text = "${p2.totalLegsWon}",
                fontSize = 18.sp,
                fontWeight = FontWeight.Black,
                color = DartsColors.Emerald,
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
                    bannerMessage != null && bannerIsError -> DartsColors.CrimsonDark
                    checkoutRoute != null -> DartsColors.AmberDark
                    else -> DartsColors.Surface
                }
            )
            .border(
                width = 1.dp,
                color = when {
                    bannerMessage != null && bannerIsError -> DartsColors.Crimson.copy(alpha = 0.6f)
                    checkoutRoute != null -> DartsColors.Amber.copy(alpha = 0.5f)
                    else -> DartsColors.Border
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
                    color = DartsColors.Crimson,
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
                        color = DartsColors.Amber,
                        letterSpacing = 1.sp
                    )
                    checkoutRoute.forEach { target ->
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(DartsColors.Amber.copy(alpha = 0.18f))
                                .border(1.dp, DartsColors.Amber.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = target,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                color = DartsColors.Amber
                            )
                        }
                    }
                }
            }
            bannerMessage != null -> {
                Text(
                    text = bannerMessage,
                    color = DartsColors.Emerald,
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
                        color = DartsColors.TextMuted,
                        letterSpacing = 0.8.sp
                    )
                    recentVisits.forEach { score ->
                        Text(
                            text = score,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (score == "BUST") DartsColors.Crimson else DartsColors.TextSecondary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(DartsColors.SurfaceElevated)
                                .padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            else -> {
                Text(
                    text = "Enter visit score or tap a quick button",
                    fontSize = 12.sp,
                    color = DartsColors.TextMuted
                )
            }
        }
    }
}
