package pl.bbqq.darts.ui.screens.match

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.bbqq.darts.ui.theme.DartsColors

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TurnScoreKeypad(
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
                    .background(DartsColors.SurfaceElevated)
                    .border(1.dp, DartsColors.Border, RoundedCornerShape(12.dp))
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
                        tint = if (canUndo) DartsColors.TextPrimary else DartsColors.TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "UNDO",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (canUndo) DartsColors.TextPrimary else DartsColors.TextMuted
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
                    .background(DartsColors.Surface)
                    .border(
                        width = 1.5.dp,
                        color = if (remainingMode) DartsColors.Amber else if (inputBuffer.isNotEmpty()) DartsColors.Emerald else DartsColors.Border,
                        shape = RoundedCornerShape(12.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (inputBuffer.isEmpty()) {
                    Text(
                        text = if (remainingMode) "Enter left..." else "0",
                        fontSize = if (remainingMode) 13.sp else 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = DartsColors.TextMuted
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
                            color = if (remainingMode) DartsColors.Amber else DartsColors.TextPrimary
                        )
                        if (remPreview != null) {
                            Text(
                                text = remPreview,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = DartsColors.TextSecondary,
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
                    .background(if (remainingMode) DartsColors.AmberDark else DartsColors.SurfaceElevated)
                    .border(
                        width = if (remainingMode) 1.5.dp else 1.dp,
                        color = if (remainingMode) DartsColors.Amber else DartsColors.Border,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable(onClick = onToggleRemaining),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "REMAINING",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (remainingMode) DartsColors.Amber else DartsColors.TextSecondary,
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
                    .background(DartsColors.CrimsonDark)
                    .border(1.dp, DartsColors.Crimson.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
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
                        tint = DartsColors.Crimson,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "CLR",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = DartsColors.TextPrimary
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
                    .background(if (hasInput) DartsColors.Emerald else DartsColors.SurfaceElevated)
                    .border(
                        width = 1.dp,
                        color = if (hasInput) DartsColors.Emerald else DartsColors.Border,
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
                        color = if (hasInput) Color(0xFF04210F) else DartsColors.TextSecondary,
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
            .background(DartsColors.SurfaceElevated)
            .border(1.dp, DartsColors.Border, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = digit.toString(),
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = DartsColors.TextPrimary
        )
    }
}

@Composable
private fun QuickKeyButton(score: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(14.dp))
            .background(DartsColors.EmeraldSubtle)
            .border(1.dp, DartsColors.Emerald.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = score.toString(),
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            color = DartsColors.Emerald
        )
    }
}
