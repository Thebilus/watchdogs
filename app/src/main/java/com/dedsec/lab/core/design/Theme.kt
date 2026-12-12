package com.dedsec.lab.core.design

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.dedsec.lab.R

val VoidBlack = Color(0xFF0A0A0A)
val GlacierWhite = Color(0xFFFFFFFF)
val DedSecYellow = Color(0xFFFDF001)
val MatrixGreen = Color(0xFF00FF41)
val DedSecRed = Color(0xFFFF003C)
val Surface = Color(0xFF121212)
val SurfaceGlass = Color(0xCC1A1A1A)
val Hairline = Color(0xFF1F1F1F)
val Muted = Color(0xFF8A8A8A)
val Dim = Color(0xFF5A5A5A)
val Cyan = Color(0xFF52E5FF)

val InterFamily = FontFamily(
    Font(R.font.inter, weight = FontWeight.Normal),
    Font(R.font.inter, weight = FontWeight.Bold)
)

val MonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, weight = FontWeight.Normal),
    Font(R.font.jetbrains_mono_bold, weight = FontWeight.Bold)
)

val DedSecTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 42.sp,
        lineHeight = 44.sp,
        letterSpacing = 0.1.em
    ),
    displayMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = 0.08.em
    ),
    headlineLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = 0.1.em
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 19.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.08.em
    ),
    titleLarge = TextStyle(
        fontFamily = InterFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 16.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.08.em
    ),
    titleMedium = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.04.em
    ),
    bodyLarge = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 18.sp
    ),
    bodySmall = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.02.em
    ),
    labelLarge = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        letterSpacing = 0.12.em
    ),
    labelMedium = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 10.sp,
        letterSpacing = 0.16.em
    ),
    labelSmall = TextStyle(
        fontFamily = MonoFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 8.sp,
        letterSpacing = 0.2.em
    )
)

private val Scheme = darkColorScheme(
    primary = DedSecYellow,
    onPrimary = VoidBlack,
    primaryContainer = DedSecYellow.copy(alpha = 0.12f),
    onPrimaryContainer = DedSecYellow,
    secondary = MatrixGreen,
    onSecondary = VoidBlack,
    tertiary = Cyan,
    background = VoidBlack,
    onBackground = GlacierWhite,
    surface = Surface,
    onSurface = GlacierWhite,
    surfaceVariant = Color(0xFF191919),
    onSurfaceVariant = Muted,
    error = DedSecRed,
    onError = VoidBlack,
    outline = Hairline
)

@Composable
fun DedSecTheme(content: @Composable () -> Unit) {
    @Suppress("UNUSED_EXPRESSION")
    isSystemInDarkTheme()
    MaterialTheme(
        colorScheme = Scheme,
        typography = DedSecTypography,
        content = content
    )
}
