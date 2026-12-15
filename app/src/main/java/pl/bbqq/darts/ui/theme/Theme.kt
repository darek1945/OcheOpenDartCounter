package pl.bbqq.darts.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object DartsColors {
    val Background = Color(0xFF0B0F14)
    val Surface = Color(0xFF131922)
    val SurfaceElevated = Color(0xFF1B2330)
    val SurfacePressed = Color(0xFF243042)
    val Border = Color(0xFF253040)

    val Emerald = Color(0xFF22C55E)
    val EmeraldDark = Color(0xFF10281B)
    val EmeraldBorder = Color(0xFF22C55E)
    val EmeraldSubtle = Color(0xFF142E20)

    val Amber = Color(0xFFF59E0B)
    val AmberDark = Color(0xFF2B210E)

    val Crimson = Color(0xFFEF4444)
    val CrimsonDark = Color(0xFF2D1518)

    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val Gold = Color(0xFFFBBF24)
    val Silver = Color(0xFFCBD5E1)
    val Bronze = Color(0xFFD97706)
}

private val DartsDarkColorScheme = darkColorScheme(
    primary = DartsColors.Emerald,
    onPrimary = Color(0xFF04210F),
    primaryContainer = DartsColors.EmeraldDark,
    onPrimaryContainer = DartsColors.Emerald,
    secondary = DartsColors.Amber,
    onSecondary = Color(0xFF231600),
    secondaryContainer = DartsColors.AmberDark,
    onSecondaryContainer = DartsColors.Amber,
    error = DartsColors.Crimson,
    onError = Color.White,
    errorContainer = DartsColors.CrimsonDark,
    onErrorContainer = DartsColors.Crimson,
    background = DartsColors.Background,
    onBackground = DartsColors.TextPrimary,
    surface = DartsColors.Surface,
    onSurface = DartsColors.TextPrimary,
    surfaceVariant = DartsColors.SurfaceElevated,
    onSurfaceVariant = DartsColors.TextSecondary,
    outline = DartsColors.Border
)

val DartsTypography = Typography(
    displayLarge = TextStyle(
        fontWeight = FontWeight.Black,
        fontSize = 54.sp,
        lineHeight = 58.sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyLarge = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 18.sp
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp
    )
)

@Composable
fun DartsTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DartsDarkColorScheme,
        typography = DartsTypography,
        content = content
    )
}
