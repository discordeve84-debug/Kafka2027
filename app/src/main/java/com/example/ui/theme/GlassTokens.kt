package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared glassmorphism tokens and helper composables.
 * Uses RenderEffect blur on Android 12+ (API 31+) for backdrop layers
 * and cleanly falls back to a higher-opacity translucent fill on older APIs.
 */
object GlassTokens {
    val CardShape = RoundedCornerShape(18.dp)
    val SheetShape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    val DialogShape = RoundedCornerShape(22.dp)
    val PillShape = RoundedCornerShape(50)

    val supportsNativeBlur: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun surfaceBrush(palette: ThemeColorPalette, strong: Boolean = false): Brush {
        val base = if (strong) palette.secondaryGlassStrong else palette.secondaryGlass
        val topAlpha = if (supportsNativeBlur) base.alpha else (base.alpha + 0.16f).coerceAtMost(0.88f)
        val bottomAlpha = if (supportsNativeBlur) (base.alpha - 0.10f).coerceAtLeast(0.45f) else (base.alpha + 0.08f).coerceAtMost(0.84f)
        return Brush.verticalGradient(
            colors = listOf(
                base.copy(alpha = topAlpha),
                base.copy(alpha = bottomAlpha),
            ),
        )
    }

    fun borderBrush(palette: ThemeColorPalette, emphasized: Boolean = false): Brush {
        val topColor = if (emphasized) palette.accentBright.copy(alpha = 0.72f) else palette.glassBorder
        val bottomColor = palette.border.copy(alpha = if (emphasized) 0.75f else 0.45f)
        return Brush.verticalGradient(colors = listOf(topColor, bottomColor))
    }

    @Composable
    fun textFieldColors(palette: ThemeColorPalette = LocalAppPalette.current): TextFieldColors {
        val container = if (supportsNativeBlur) palette.inputBg else palette.inputBg.copy(alpha = 0.86f)
        return OutlinedTextFieldDefaults.colors(
            focusedContainerColor = container,
            unfocusedContainerColor = container,
            disabledContainerColor = container.copy(alpha = 0.55f),
            focusedBorderColor = palette.accentBright,
            unfocusedBorderColor = palette.glassBorder,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary,
            focusedLabelColor = palette.accentText,
            unfocusedLabelColor = palette.textMuted,
            cursorColor = palette.accentBright,
            focusedPlaceholderColor = palette.textMuted,
            unfocusedPlaceholderColor = palette.textMuted,
        )
    }
}

fun Modifier.glassSurface(
    palette: ThemeColorPalette,
    shape: Shape = GlassTokens.CardShape,
    strong: Boolean = false,
    emphasized: Boolean = false,
    elevation: Dp = 6.dp,
): Modifier = this
    .shadow(elevation = elevation, shape = shape, clip = false, ambientColor = Color(0x66000000), spotColor = Color(0x66000000))
    .clip(shape)
    .background(GlassTokens.surfaceBrush(palette, strong = strong), shape = shape)
    .border(width = 1.dp, brush = GlassTokens.borderBrush(palette, emphasized = emphasized), shape = shape)

/**
 * Optional blur modifier for background imagery underneath glass menus on API 31+.
 */
fun Modifier.glassBackdropBlur(radius: Dp = 18.dp): Modifier =
    if (GlassTokens.supportsNativeBlur) this.blur(radius) else this

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = GlassTokens.CardShape,
    strong: Boolean = false,
    emphasized: Boolean = false,
    elevation: Dp = 6.dp,
    content: @Composable BoxScope.() -> Unit,
) {
    val palette = LocalAppPalette.current
    Box(
        modifier = modifier.glassSurface(
            palette = palette,
            shape = shape,
            strong = strong,
            emphasized = emphasized,
            elevation = elevation,
        ),
        content = content,
    )
}

@Composable
fun GlassSheetSurface(
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    shape: Shape = GlassTokens.CardShape,
    strong: Boolean = false,
    emphasized: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = LocalAppPalette.current
    val fillColor = if (strong) {
        palette.secondaryGlassStrong
    } else if (GlassTokens.supportsNativeBlur) {
        palette.secondaryGlass
    } else {
        palette.secondaryGlass.copy(alpha = (palette.secondaryGlass.alpha + 0.14f).coerceAtMost(0.88f))
    }
    val borderColor = if (emphasized) palette.accentBright.copy(alpha = 0.7f) else palette.glassBorder
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = fillColor,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 4.dp,
            modifier = modifier,
            content = content,
        )
    } else {
        Surface(
            shape = shape,
            color = fillColor,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 4.dp,
            modifier = modifier,
            content = content,
        )
    }
}
