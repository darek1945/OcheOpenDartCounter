package com.ochedarts.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ochedarts.app.domain.model.Player
import com.ochedarts.app.ui.theme.OcheColors
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun PlayerAvatar(
    player: Player,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val bg = Color(player.avatarColorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg.copy(alpha = 0.22f))
            .border(1.5.dp, bg, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = player.initials,
            color = bg,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.38f).sp,
            maxLines = 1
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = OcheColors.TextMuted,
        letterSpacing = 1.sp,
        modifier = modifier
    )
}

@Composable
fun AddOrEditPlayerDialog(
    title: String,
    initialName: String = "",
    initialColorHex: Long,
    palette: List<Long>,
    onDismiss: () -> Unit,
    onConfirm: (String, Long) -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var selectedColor by remember { mutableLongStateOf(initialColorHex) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OcheColors.SurfaceElevated,
        title = { Text(title, color = OcheColors.TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 24) name = it },
                    label = { Text("Player Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = OcheColors.Emerald,
                        focusedLabelColor = OcheColors.Emerald,
                        cursorColor = OcheColors.Emerald
                    )
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("Avatar Color")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        palette.forEach { hex ->
                            val color = Color(hex)
                            val isSelected = hex == selectedColor
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .then(
                                        if (isSelected) Modifier.border(2.5.dp, Color.White, CircleShape)
                                        else Modifier
                                    )
                                    .clickable { selectedColor = hex }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.trim().isNotEmpty()) onConfirm(name.trim(), selectedColor) },
                enabled = name.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(containerColor = OcheColors.Emerald)
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = OcheColors.TextSecondary)
            }
        }
    )
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(OcheColors.Surface)
            .border(1.dp, OcheColors.Border, RoundedCornerShape(16.dp))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = OcheColors.TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = OcheColors.TextSecondary
            )
        }
    }
}

fun formatAverage(value: Double): String = String.format(Locale.US, "%.1f", value)

fun formatPercent(value: Double?): String =
    if (value == null) "—" else String.format(Locale.US, "%.1f%%", value)

fun formatDateTime(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.US)
    return sdf.format(Date(timestamp))
}
