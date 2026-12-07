package com.example.localmusic

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

val BrandViolet = Color(0xFF8B5CF6)
val BrandRose = Color(0xFFF43F5E)
val BrandCyan = Color(0xFF22D3EE)

private val ObsidianDarkScheme = darkColorScheme(
    primary = Color(0xFF9D7BFF),
    onPrimary = Color(0xFF16083B),
    primaryContainer = Color(0xFF2B1E5C),
    onPrimaryContainer = Color(0xFFE7DEFF),
    secondary = Color(0xFFFF5E8A),
    onSecondary = Color(0xFF3E0018),
    secondaryContainer = Color(0xFF4F172C),
    onSecondaryContainer = Color(0xFFFFD9E2),
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF002638),
    tertiaryContainer = Color(0xFF10364A),
    onTertiaryContainer = Color(0xFFC8ECFF),
    background = Color(0xFF090B10),
    onBackground = Color(0xFFF1F3F9),
    surface = Color(0xFF0F121A),
    onSurface = Color(0xFFF1F3F9),
    surfaceVariant = Color(0xFF1A1E2B),
    onSurfaceVariant = Color(0xFF9CA3B8),
    surfaceContainerLowest = Color(0xFF07080D),
    surfaceContainerLow = Color(0xFF121620),
    surfaceContainer = Color(0xFF171B27),
    surfaceContainerHigh = Color(0xFF1F2434),
    surfaceContainerHighest = Color(0xFF282E42),
    outline = Color(0xFF343B52),
    outlineVariant = Color(0xFF222738)
)

private val PearlLightScheme = lightColorScheme(
    primary = Color(0xFF6D28D9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Color(0xFFE11D48),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFE4E6),
    onSecondaryContainer = Color(0xFF4C0519),
    tertiary = Color(0xFF0284C7),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE0F2FE),
    onTertiaryContainer = Color(0xFF0C4A6E),
    background = Color(0xFFF6F7FB),
    onBackground = Color(0xFF11131C),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF11131C),
    surfaceVariant = Color(0xFFECEEF6),
    onSurfaceVariant = Color(0xFF5A6177),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F4FA),
    surfaceContainer = Color(0xFFECEEF6),
    surfaceContainerHigh = Color(0xFFE4E7F2),
    surfaceContainerHighest = Color(0xFFDCE0EE),
    outline = Color(0xFFC8CEE0),
    outlineVariant = Color(0xFFE2E6F2)
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.3).sp
    ),
    titleLarge = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    titleSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontFeatureSettings = "tnum"
    ),
    labelSmall = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.5.sp
    )
)

@Composable
fun AppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colors = if (darkTheme) ObsidianDarkScheme else PearlLightScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !darkTheme
                controller.isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(
        colorScheme = colors,
        typography = AppTypography,
        content = content
    )
}
