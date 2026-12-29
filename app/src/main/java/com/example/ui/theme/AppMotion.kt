package com.example.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.ui.unit.IntOffset

object AppMotion {
    const val STANDARD_DURATION_MS = 280
    const val FAST_EXIT_DURATION_MS = 210
    const val PRESS_DURATION_MS = 110
    const val CROSSFADE_DURATION_MS = 260
    val StandardEasing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

    fun isReduceMotionEnabled(context: Context): Boolean {
        return try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f,
            ) <= 0f
        } catch (_: Throwable) {
            false
        }
    }

    fun durationMs(context: Context, baseMs: Int = STANDARD_DURATION_MS): Int {
        return if (isReduceMotionEnabled(context)) 0 else baseMs
    }

    fun <T> tweenSpec(context: Context, baseMs: Int = STANDARD_DURATION_MS): TweenSpec<T> {
        return tween(
            durationMillis = durationMs(context, baseMs),
            easing = StandardEasing,
        )
    }

    fun fadeInSpec(context: Context): TweenSpec<Float> = tweenSpec(context, STANDARD_DURATION_MS)

    fun fadeOutSpec(context: Context): TweenSpec<Float> = tweenSpec(context, FAST_EXIT_DURATION_MS)

    fun menuEnterTransition(context: Context): EnterTransition {
        val ms = durationMs(context, STANDARD_DURATION_MS)
        if (ms == 0) return EnterTransition.None
        val fadeMs = durationMs(context, 240)
        val floatSpec: TweenSpec<Float> = tween(durationMillis = fadeMs, easing = StandardEasing)
        val scaleSpec: TweenSpec<Float> = tween(durationMillis = ms, easing = StandardEasing)
        val offsetSpec: TweenSpec<IntOffset> = tween(durationMillis = ms, easing = StandardEasing)
        return fadeIn(animationSpec = floatSpec) +
            scaleIn(initialScale = 0.982f, animationSpec = scaleSpec) +
            slideInHorizontally(animationSpec = offsetSpec) { fullWidth -> (fullWidth * 0.045f).toInt() }
    }

    fun menuExitTransition(context: Context): ExitTransition {
        val ms = durationMs(context, STANDARD_DURATION_MS)
        if (ms == 0) return ExitTransition.None
        val fadeMs = durationMs(context, FAST_EXIT_DURATION_MS)
        val floatSpec: TweenSpec<Float> = tween(durationMillis = fadeMs, easing = StandardEasing)
        val scaleSpec: TweenSpec<Float> = tween(durationMillis = ms, easing = StandardEasing)
        val offsetSpec: TweenSpec<IntOffset> = tween(durationMillis = ms, easing = StandardEasing)
        return fadeOut(animationSpec = floatSpec) +
            scaleOut(targetScale = 0.992f, animationSpec = scaleSpec) +
            slideOutHorizontally(animationSpec = offsetSpec) { fullWidth -> -(fullWidth * 0.03f).toInt() }
    }

    fun menuPopEnterTransition(context: Context): EnterTransition {
        val ms = durationMs(context, STANDARD_DURATION_MS)
        if (ms == 0) return EnterTransition.None
        val fadeMs = durationMs(context, 240)
        val floatSpec: TweenSpec<Float> = tween(durationMillis = fadeMs, easing = StandardEasing)
        val scaleSpec: TweenSpec<Float> = tween(durationMillis = ms, easing = StandardEasing)
        val offsetSpec: TweenSpec<IntOffset> = tween(durationMillis = ms, easing = StandardEasing)
        return fadeIn(animationSpec = floatSpec) +
            scaleIn(initialScale = 0.988f, animationSpec = scaleSpec) +
            slideInHorizontally(animationSpec = offsetSpec) { fullWidth -> -(fullWidth * 0.045f).toInt() }
    }

    fun menuPopExitTransition(context: Context): ExitTransition {
        val ms = durationMs(context, STANDARD_DURATION_MS)
        if (ms == 0) return ExitTransition.None
        val fadeMs = durationMs(context, FAST_EXIT_DURATION_MS)
        val floatSpec: TweenSpec<Float> = tween(durationMillis = fadeMs, easing = StandardEasing)
        val scaleSpec: TweenSpec<Float> = tween(durationMillis = ms, easing = StandardEasing)
        val offsetSpec: TweenSpec<IntOffset> = tween(durationMillis = ms, easing = StandardEasing)
        return fadeOut(animationSpec = floatSpec) +
            scaleOut(targetScale = 0.985f, animationSpec = scaleSpec) +
            slideOutHorizontally(animationSpec = offsetSpec) { fullWidth -> (fullWidth * 0.04f).toInt() }
    }

    fun cardRevealEnter(context: Context): EnterTransition {
        val ms = durationMs(context, STANDARD_DURATION_MS)
        if (ms == 0) return EnterTransition.None
        val floatSpec: TweenSpec<Float> = tween(durationMillis = ms, easing = StandardEasing)
        val scaleSpec: TweenSpec<Float> = tween(durationMillis = ms, easing = StandardEasing)
        return fadeIn(animationSpec = floatSpec) + scaleIn(initialScale = 0.968f, animationSpec = scaleSpec)
    }

    fun cardRevealExit(context: Context): ExitTransition {
        val ms = durationMs(context, FAST_EXIT_DURATION_MS)
        if (ms == 0) return ExitTransition.None
        val floatSpec: TweenSpec<Float> = tween(durationMillis = ms, easing = StandardEasing)
        val scaleSpec: TweenSpec<Float> = tween(durationMillis = ms, easing = StandardEasing)
        return fadeOut(animationSpec = floatSpec) + scaleOut(targetScale = 0.978f, animationSpec = scaleSpec)
    }
}

