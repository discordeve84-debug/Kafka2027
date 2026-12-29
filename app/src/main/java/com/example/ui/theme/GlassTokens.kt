package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Shared transparent glassmorphism tokens and helper composables.
 * Uses subtle tinted translucency + specular white hairline rims so all 52 theme
 * wallpapers remain crisp and visible underneath while maintaining >= 4.5:1 text contrast.
 */
object GlassTokens {
    val CardShape = RoundedCornerShape(20.dp)
    val SheetShape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)
    val DialogShape = RoundedCornerShape(24.dp)
    val PillShape = RoundedCornerShape(50)

    val supportsNativeBlur: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    fun surfaceBrush(palette: ThemeColorPalette, strong: Boolean = false): Brush {
        val base = if (strong) palette.secondaryGlassStrong else palette.secondaryGlass
        val topAlpha = if (strong) {
            if (supportsNativeBlur) 0.54f else 0.70f
        } else {
            if (supportsNativeBlur) 0.30f else 0.44f
        }
        val bottomAlpha = if (strong) {
            if (supportsNativeBlur) 0.38f else 0.56f
        } else {
            if (supportsNativeBlur) 0.16f else 0.30f
        }
        return Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = if (strong) 0.14f else 0.16f),
                base.copy(alpha = topAlpha),
                base.copy(alpha = bottomAlpha),
            ),
        )
    }

    fun sheenBrush(strong: Boolean = false): Brush = Brush.verticalGradient(
        colors = listOf(
            Color.White.copy(alpha = if (strong) 0.14f else 0.12f),
            Color.Transparent,
        ),
    )

    fun borderBrush(palette: ThemeColorPalette, emphasized: Boolean = false): Brush {
        val topColor = if (emphasized) {
            palette.accentBright.copy(alpha = 0.82f)
        } else {
            Color.White.copy(alpha = 0.34f)
        }
        val midColor = if (emphasized) {
            palette.accent.copy(alpha = 0.35f)
        } else {
            Color.White.copy(alpha = 0.12f)
        }
        val bottomColor = if (emphasized) {
            palette.accentBright.copy(alpha = 0.42f)
        } else {
            Color.White.copy(alpha = 0.20f)
        }
        return Brush.verticalGradient(colors = listOf(topColor, midColor, bottomColor))
    }

    @Composable
    fun textFieldColors(palette: ThemeColorPalette = LocalAppPalette.current): TextFieldColors {
        val container = if (supportsNativeBlur) {
            palette.inputBg.copy(alpha = 0.38f)
        } else {
            palette.inputBg.copy(alpha = 0.56f)
        }
        return OutlinedTextFieldDefaults.colors(
            focusedContainerColor = container.copy(alpha = (container.alpha + 0.08f).coerceAtMost(0.72f)),
            unfocusedContainerColor = container,
            disabledContainerColor = container.copy(alpha = 0.30f),
            focusedBorderColor = palette.accentBright.copy(alpha = 0.90f),
            unfocusedBorderColor = Color.White.copy(alpha = 0.26f),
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
    elevation: Dp = 8.dp,
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        clip = false,
        ambientColor = Color(0x40000000),
        spotColor = Color(0x4D000000),
    )
    .clip(shape)
    .background(GlassTokens.surfaceBrush(palette, strong = strong), shape = shape)
    .border(width = 1.dp, brush = GlassTokens.borderBrush(palette, emphasized = emphasized), shape = shape)

/**
 * Compositor-only staggered entrance animation (alpha + translationY + subtle scale).
 * Automatically skips animation when system reduced motion is enabled.
 */
fun Modifier.glassEntrance(
    index: Int = 0,
    delayStepMs: Long = 24L,
): Modifier = composed {
    val context = LocalContext.current
    val reduceMotion = remember(context) { AppMotion.isReduceMotionEnabled(context) }
    var visible by remember { mutableStateOf(reduceMotion) }

    LaunchedEffect(reduceMotion, index) {
        if (!reduceMotion && !visible) {
            val cappedDelay = index.coerceIn(0, 5) * delayStepMs.coerceIn(0L, 45L)
            if (cappedDelay > 0L) delay(cappedDelay)
            visible = true
        }
    }

    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = AppMotion.tweenSpec(context, baseMs = 240),
        label = "glass_entrance_$index",
    )

    this.graphicsLayer {
        alpha = 0.25f + (0.75f * progress)
        translationY = (1f - progress) * 14.dp.toPx()
        val s = 0.96f + (0.04f * progress)
        scaleX = s
        scaleY = s
    }
}

/**
 * Smooth press micro-scale feedback for interactive glass controls.
 */
fun Modifier.glassPressScale(
    interactionSource: InteractionSource,
    pressedScale: Float = 0.972f,
): Modifier = composed {
    val context = LocalContext.current
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = AppMotion.tweenSpec(context, baseMs = AppMotion.PRESS_DURATION_MS),
        label = "glass_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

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
    elevation: Dp = 8.dp,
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
        palette.secondaryGlassStrong.copy(alpha = if (GlassTokens.supportsNativeBlur) 0.56f else 0.72f)
    } else if (GlassTokens.supportsNativeBlur) {
        palette.secondaryGlass.copy(alpha = 0.30f)
    } else {
        palette.secondaryGlass.copy(alpha = 0.44f)
    }
    val borderColor = if (emphasized) palette.accentBright.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.28f)
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = fillColor,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 6.dp,
            modifier = modifier,
            content = content,
        )
    } else {
        Surface(
            shape = shape,
            color = fillColor,
            contentColor = palette.textPrimary,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 6.dp,
            modifier = modifier,
            content = content,
        )
    }
}
