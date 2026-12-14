package com.ochedarts.app.ui.screens.match

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ochedarts.app.domain.model.Dart
import com.ochedarts.app.ui.theme.OcheColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CheckoutDetailsSheet(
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
internal fun MissedDoubleSheet(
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
