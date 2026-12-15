package pl.bbqq.darts.ui.screens.match

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pl.bbqq.darts.domain.model.Dart
import pl.bbqq.darts.ui.theme.DartsColors

@Composable
internal fun PerDartKeypad(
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
                    .background(DartsColors.SurfaceElevated)
                    .border(1.dp, DartsColors.Border, RoundedCornerShape(10.dp))
                    .clickable(enabled = canUndo, onClick = onUndo),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo",
                    tint = if (canUndo) DartsColors.TextPrimary else DartsColors.TextMuted,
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
                        .background(if (dart != null) DartsColors.EmeraldDark else DartsColors.Surface)
                        .border(
                            width = 1.dp,
                            color = if (dart != null) DartsColors.Emerald else DartsColors.Border,
                            shape = RoundedCornerShape(10.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = dart?.label() ?: "Dart ${i + 1}",
                        fontSize = if (dart != null) 14.sp else 11.sp,
                        fontWeight = if (dart != null) FontWeight.Bold else FontWeight.Medium,
                        color = if (dart != null) DartsColors.Emerald else DartsColors.TextMuted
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
                    2 -> DartsColors.Emerald
                    3 -> DartsColors.Amber
                    else -> DartsColors.TextPrimary
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) accent.copy(alpha = 0.2f) else DartsColors.SurfaceElevated)
                        .border(
                            width = if (selected) 1.5.dp else 1.dp,
                            color = if (selected) accent else DartsColors.Border,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onSelectMultiplier(mul) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (selected) accent else DartsColors.TextSecondary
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
                            .background(DartsColors.SurfaceElevated)
                            .border(1.dp, DartsColors.Border, RoundedCornerShape(11.dp))
                            .clickable { onDartTapped(Dart(seg, selectedMultiplier)) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$prefix$seg",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (selectedMultiplier) {
                                2 -> DartsColors.Emerald
                                3 -> DartsColors.Amber
                                else -> DartsColors.TextPrimary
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
                    .background(DartsColors.EmeraldSubtle)
                    .border(1.dp, DartsColors.Emerald.copy(alpha = 0.4f), RoundedCornerShape(11.dp))
                    .clickable { onDartTapped(Dart.OUTER_BULL) },
                contentAlignment = Alignment.Center
            ) {
                Text("25", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = DartsColors.Emerald)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(DartsColors.CrimsonDark)
                    .border(1.dp, DartsColors.Crimson.copy(alpha = 0.6f), RoundedCornerShape(11.dp))
                    .clickable { onDartTapped(Dart.BULLSEYE) },
                contentAlignment = Alignment.Center
            ) {
                Text("BULL", fontWeight = FontWeight.Black, fontSize = 14.sp, color = DartsColors.Crimson)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(DartsColors.Surface)
                    .border(1.dp, DartsColors.Border, RoundedCornerShape(11.dp))
                    .clickable { onDartTapped(Dart.MISS) },
                contentAlignment = Alignment.Center
            ) {
                Text("MISS", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = DartsColors.TextSecondary)
            }
            Box(
                modifier = Modifier
                    .weight(1.2f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(DartsColors.Emerald)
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
