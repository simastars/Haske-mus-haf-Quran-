package com.simastar.quran.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.simastar.quran.R
import com.simastar.quran.data.ThemeChoice

/** The approved palette. Material roles cover most of it; the gold accents live here. */
@Immutable
data class HaskeColors(
    val paper: Color,
    val surface: Color,
    val ink: Color,
    val muted: Color,
    val primary: Color,
    val onPrimary: Color,
    val soft: Color,
    val gold: Color,
    val goldSoft: Color,
    val goldText: Color,
    val line: Color,
    val isNight: Boolean,
)

val DayColors = HaskeColors(
    paper = Color(0xFFFBF6EA), surface = Color(0xFFFFFFFF), ink = Color(0xFF1C2621), muted = Color(0xFF5F6E65),
    primary = Color(0xFF0E4D36), onPrimary = Color(0xFFFFFFFF), soft = Color(0xFFE3EFE8), gold = Color(0xFFB8912F),
    goldSoft = Color(0xFFE7D6A6), goldText = Color(0xFF7E5F14), line = Color(0xFFE6E1D3), isNight = false,
)

val NightColors = HaskeColors(
    paper = Color(0xFF101613), surface = Color(0xFF18211C), ink = Color(0xFFE9E6DC), muted = Color(0xFF9AA9A0),
    primary = Color(0xFF8FD1AE), onPrimary = Color(0xFF0D1A14), soft = Color(0xFF1E3A2D), gold = Color(0xFFC9A54C),
    goldSoft = Color(0xFF4A4128), goldText = Color(0xFFD9B860), line = Color(0xFF2A3530), isNight = true,
)

val QuranFont = FontFamily(Font(R.font.amiri_quran, FontWeight.Normal))
val UiFont = FontFamily(Font(R.font.noto_sans, FontWeight.Normal))

val LocalHaskeColors = staticCompositionLocalOf { DayColors }

object Haske {
    val colors: HaskeColors @Composable get() = LocalHaskeColors.current
}

@Composable
fun isNight(choice: ThemeChoice): Boolean = when (choice) {
    ThemeChoice.DAY -> false
    ThemeChoice.NIGHT -> true
    ThemeChoice.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun HaskeTheme(night: Boolean, content: @Composable () -> Unit) {
    val c = if (night) NightColors else DayColors
    val scheme = if (night) {
        darkColorScheme(
            primary = c.primary, onPrimary = c.onPrimary, primaryContainer = c.soft, onPrimaryContainer = c.ink,
            secondary = c.gold, background = c.paper, onBackground = c.ink, surface = c.surface, onSurface = c.ink,
            surfaceVariant = c.soft, onSurfaceVariant = c.muted, outline = c.line, outlineVariant = c.line,
            surfaceContainerLow = c.surface, surfaceContainer = c.surface, surfaceContainerHigh = c.surface,
        )
    } else {
        lightColorScheme(
            primary = c.primary, onPrimary = c.onPrimary, primaryContainer = c.soft, onPrimaryContainer = c.ink,
            secondary = c.gold, background = c.paper, onBackground = c.ink, surface = c.surface, onSurface = c.ink,
            surfaceVariant = c.soft, onSurfaceVariant = c.muted, outline = c.line, outlineVariant = c.line,
            surfaceContainerLow = c.surface, surfaceContainer = c.surface, surfaceContainerHigh = c.surface,
        )
    }
    val base = Typography()
    fun TextStyle.ui() = copy(fontFamily = UiFont)
    val typography = Typography(
        displayLarge = base.displayLarge.ui(), displayMedium = base.displayMedium.ui(), displaySmall = base.displaySmall.ui(),
        headlineLarge = base.headlineLarge.ui(), headlineMedium = base.headlineMedium.ui(), headlineSmall = base.headlineSmall.ui(),
        titleLarge = base.titleLarge.ui().copy(fontWeight = FontWeight.Bold), titleMedium = base.titleMedium.ui().copy(fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.ui(), bodyLarge = base.bodyLarge.ui(), bodyMedium = base.bodyMedium.ui(),
        bodySmall = base.bodySmall.ui(), labelLarge = base.labelLarge.ui(), labelMedium = base.labelMedium.ui(),
        labelSmall = base.labelSmall.ui().copy(fontSize = 11.sp, letterSpacing = 0.8.sp),
    )
    CompositionLocalProvider(LocalHaskeColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = typography, content = content)
    }
}
