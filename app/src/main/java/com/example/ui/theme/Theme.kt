package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.example.data.settings.AppThemeMode

private val AiSayaShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun AiSayaTheme(
    themeMode: AppThemeMode = AppThemeMode.NORMAL,
    content: @Composable () -> Unit,
) {
    val palette = remember(themeMode) { themeMode.colorPalette() }
    val colorScheme = remember(palette) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.textPrimary,
            primaryContainer = palette.bannerBg,
            onPrimaryContainer = palette.accentText,
            secondary = palette.accentText,
            onSecondary = palette.dominantBg,
            secondaryContainer = palette.secondaryGlassStrong,
            onSecondaryContainer = palette.textPrimary,
            tertiary = palette.accentBright,
            onTertiary = palette.textPrimary,
            background = palette.dominantBg,
            onBackground = palette.textPrimary,
            surface = palette.secondaryGlassStrong,
            onSurface = palette.textPrimary,
            surfaceVariant = palette.chipBg,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            outlineVariant = palette.glassBorder,
            error = StatusError,
            onError = palette.dominantBg,
        )
    }

    CompositionLocalProvider(LocalAppPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AiSayaTypography,
            shapes = AiSayaShapes,
            content = content,
        )
    }
}
