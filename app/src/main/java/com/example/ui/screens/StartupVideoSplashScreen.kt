package com.example.ui.screens

import android.net.Uri
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.R
import com.example.ui.RouterStatus
import com.example.ui.components.DmSansFontFamily
import com.example.ui.components.LoadingProgressMath
import com.example.ui.components.StartupLoadingBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.max

private const val TAG_STARTUP_VIDEO = "StartupVideo"
private const val MAX_LOADING_WATCHDOG_MS = 12_000L

private val LoadingBgCenter = Color(0xFF4A1440)
private val LoadingBgMid = Color(0xFF1B0916)
private val LoadingBgEdge = Color(0xFF12060F)

private val LoadingPillBorder = Color(0xFF2F8F6A)
private val LoadingPillFill = Color(0x2E143C2D) // rgba(20, 60, 45, 0.18)
private val LoadingPillText = Color(0xFFE8FFF4)
private val LoadingPillDot = Color(0xFF3DDC97)

private val LoadingVideoBorder = Color(0xFFFF5CAB)
private val LoadingVideoGlow = Color(0x66FF2F95)
private val LoadingPlayOverlayBg = Color(0xA612060F)
private val LoadingPlayOverlayGlow = Color(0xAAFF2F95)
private val LoadingPlayIconTint = Color(0xFFFFD0E6)
private val LoadingDisconnectedBorder = Color(0xFF6E2352)
private val LoadingDisconnectedFill = Color(0x2E3C1429)
private val LoadingDisconnectedDot = Color(0xFFFF6B9E)

@OptIn(UnstableApi::class)
@Composable
fun StartupVideoSplashScreen(
    routerStatus: RouterStatus,
    onCheckStatus: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
    onFirstFrameRendered: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnFinished by rememberUpdatedState(onFinished)
    val latestOnFirstFrameRendered by rememberUpdatedState(onFirstFrameRendered)

    val progressState = remember { mutableFloatStateOf(0f) }
    var isFirstFrameRendered by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(true) }
    var isPausedByUser by remember { mutableStateOf(false) }
    var isBarFull by remember { mutableStateOf(false) }
    var hasCompleted by remember { mutableStateOf(false) }
    var useFallbackTimer by remember { mutableStateOf(false) }
    var dotCount by remember { mutableIntStateOf(3) }

    // Create a single ExoPlayer instance with full audio enabled and no repeat/clipping.
    val exoPlayer = remember(context) {
        Log.d(TAG_STARTUP_VIDEO, "Creating single ExoPlayer instance")
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context).build().apply {
            setAudioAttributes(audioAttributes, true)
            val uri = Uri.parse("android.resource://${context.packageName}/${R.raw.video_loading}")
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_OFF
            setPlaybackSpeed(1f)
            volume = 1f
            playWhenReady = true
            prepare()
        }
    }

    // Create a single PlayerView (TextureView via XML attribute) to prevent SurfaceView flicker.
    val playerView = remember(context, exoPlayer) {
        Log.d(TAG_STARTUP_VIDEO, "Creating single TextureView PlayerView instance")
        (LayoutInflater.from(context).inflate(R.layout.view_startup_player, null, false) as PlayerView).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            useController = false
            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
            setKeepContentOnPlayerReset(true)
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            keepScreenOn = true
            player = exoPlayer
        }
    }

    // 1. Animated dots on "9Router loading" (. -> .. -> ... every 0.4s)
    LaunchedEffect(Unit) {
        var step = 0
        while (isActive) {
            delay(400L)
            step = (step + 1) % 3
            dotCount = step + 1
        }
    }

    // 2. Listen to Media3 first-frame rendering, STATE_ENDED completion, and lifecycle
    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onRenderedFirstFrame() {
                if (!isFirstFrameRendered) {
                    Log.d(TAG_STARTUP_VIDEO, "onRenderedFirstFrame pos=${exoPlayer.currentPosition}ms")
                    isFirstFrameRendered = true
                    latestOnFirstFrameRendered()
                }
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !hasCompleted) {
                    val finalPosMs = exoPlayer.currentPosition
                    val totalDurationMs = exoPlayer.duration
                    Log.d(
                        TAG_STARTUP_VIDEO,
                        "STATE_ENDED pos=${finalPosMs}ms duration=${totalDurationMs}ms volume=${exoPlayer.volume}",
                    )
                    progressState.floatValue = 1f
                    isBarFull = true
                    hasCompleted = true
                    // Hold the last rendered frame cleanly instead of going black or looping
                    exoPlayer.playWhenReady = false
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG_STARTUP_VIDEO, "Playback error: ${error.message}", error)
                useFallbackTimer = true
            }
        }
        exoPlayer.addListener(listener)

        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> {
                    exoPlayer.playWhenReady = false
                }
                Lifecycle.Event.ON_RESUME -> {
                    if (!isPausedByUser && !hasCompleted && !useFallbackTimer) {
                        exoPlayer.volume = 1f
                        exoPlayer.playWhenReady = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            Log.d(TAG_STARTUP_VIDEO, "Releasing single ExoPlayer & PlayerView")
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            playerView.player = null
            exoPlayer.release()
        }
    }

    // 3. Synchronize loading bar with exact video position / duration until STATE_ENDED
    LaunchedEffect(exoPlayer, useFallbackTimer, hasCompleted) {
        if (useFallbackTimer || hasCompleted) return@LaunchedEffect
        while (isActive && !hasCompleted && !useFallbackTimer) {
            withFrameNanos {
                val posMs = exoPlayer.currentPosition.coerceAtLeast(0L)
                val durMs = exoPlayer.duration
                progressState.floatValue = LoadingProgressMath.computeProgressFromVideoPosition(
                    positionMs = posMs,
                    durationMs = durMs,
                    isCompleted = false,
                )
            }
        }
    }

    // 4. Safety watchdog (max 12s while unpaused) so broken device/emulator codecs never lock the app
    LaunchedEffect(isPausedByUser, useFallbackTimer, hasCompleted) {
        if (!isPausedByUser && !useFallbackTimer && !hasCompleted) {
            delay(MAX_LOADING_WATCHDOG_MS)
            if (!hasCompleted && !useFallbackTimer) {
                Log.w(
                    TAG_STARTUP_VIDEO,
                    "12s watchdog fired at pos=${exoPlayer.currentPosition}ms duration=${exoPlayer.duration}ms",
                )
                latestOnFirstFrameRendered()
                useFallbackTimer = true
            }
        }
    }

    LaunchedEffect(useFallbackTimer) {
        if (useFallbackTimer && !hasCompleted) {
            val steps = 30
            val start = progressState.floatValue.coerceIn(0f, 0.95f)
            for (i in 1..steps) {
                if (hasCompleted) break
                val fraction = i.toFloat() / steps.toFloat()
                progressState.floatValue = start + (1f - start) * fraction
                delay(30L)
            }
            progressState.floatValue = 1f
            isBarFull = true
            hasCompleted = true
        }
    }

    // 5. Transition to Home only AFTER STATE_ENDED (or error/12s fallback) fills the bar to 100%
    LaunchedEffect(hasCompleted) {
        if (hasCompleted) {
            progressState.floatValue = 1f
            isBarFull = true
            delay(180L)
            if (hasCompleted) {
                latestOnFinished()
            }
        }
    }

    val videoCd = stringResource(R.string.startup_video_cd)
    val routerStatusLabel = when (routerStatus) {
        RouterStatus.Checking, RouterStatus.Starting -> "Memeriksa koneksi 9Router"
        is RouterStatus.Connected -> "9Router terhubung"
        is RouterStatus.Disconnected -> "9Router terputus"
    }

    val togglePlayPause = {
        if (!useFallbackTimer && !hasCompleted) {
            exoPlayer.volume = 1f
            if (exoPlayer.isPlaying) {
                exoPlayer.playWhenReady = false
                isPausedByUser = true
            } else {
                exoPlayer.playWhenReady = true
                isPausedByUser = false
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(LoadingBgEdge)
            .drawBehind {
                val radius = max(size.width * 0.72f, size.height * 0.52f)
                drawRect(
                    brush = Brush.radialGradient(
                        0.0f to LoadingBgCenter,
                        0.45f to LoadingBgMid,
                        0.80f to LoadingBgEdge,
                        center = Offset(size.width * 0.5f, size.height * 0.55f),
                        radius = radius,
                    ),
                )
            }
            // Safeguard for browser autoplay policies: ensure volume=1f on first screen tap without consuming gesture
            .pointerInput(exoPlayer) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    exoPlayer.volume = 1f
                }
            }
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("startup_video_splash_screen"),
    ) {
        val viewportHeight = maxHeight
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = viewportHeight)
                .verticalScroll(rememberScrollState()),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(22.dp, Alignment.CenterVertically),
                modifier = Modifier
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .padding(18.dp),
            ) {
                // 1. Pil status 9Router (rekomposisi terisolasi pada pill saja)
                StartupRouterStatusPill(
                    routerStatus = routerStatus,
                    routerStatusLabel = routerStatusLabel,
                    dotCount = dotCount,
                    isBarFull = isBarFull,
                    onCheckStatus = onCheckStatus,
                )

                // 2. Kotak video 16:9 dengan TextureView PlayerView + poster frame 0
                val videoShape = RoundedCornerShape(22.dp)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .drawBehind {
                            val cornerPx = 22.dp.toPx()
                            drawRoundRect(
                                color = LoadingVideoGlow.copy(alpha = 0.14f),
                                topLeft = Offset(-6.dp.toPx(), -6.dp.toPx()),
                                size = size.copy(
                                    width = size.width + 12.dp.toPx(),
                                    height = size.height + 12.dp.toPx(),
                                ),
                                cornerRadius = CornerRadius(cornerPx + 6.dp.toPx()),
                                style = Stroke(width = 8.dp.toPx()),
                            )
                            drawRoundRect(
                                color = LoadingVideoGlow.copy(alpha = 0.28f),
                                topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                                size = size.copy(
                                    width = size.width + 4.dp.toPx(),
                                    height = size.height + 4.dp.toPx(),
                                ),
                                cornerRadius = CornerRadius(cornerPx + 2.dp.toPx()),
                                style = Stroke(width = 4.dp.toPx()),
                            )
                        }
                        .clip(videoShape)
                        .background(LoadingBgEdge)
                        .clickable(
                            enabled = !useFallbackTimer && !hasCompleted,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(color = LoadingVideoBorder),
                            onClick = togglePlayPause,
                        )
                        .semantics { contentDescription = videoCd }
                        .testTag("startup_intro_video"),
                ) {
                    AndroidView(
                        factory = { playerView },
                        update = {},
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Poster tetap di atas PlayerView sampai frame pertama dirender, lalu hilang instan tanpa animasi
                    if (!isFirstFrameRendered) {
                        Image(
                            painter = painterResource(id = R.drawable.loading_poster),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("startup_video_poster"),
                        )
                    }

                    // Border 3dp tajam di atas video
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(3.dp, LoadingVideoBorder, videoShape),
                    )

                    // Play overlay hanya saat dijeda manual oleh pengguna
                    androidx.compose.animation.AnimatedVisibility(
                        visible = isPausedByUser && !isPlaying && !hasCompleted && !useFallbackTimer,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(150)),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(64.dp)
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(LoadingPlayOverlayGlow, Color.Transparent),
                                            center = center,
                                            radius = size.minDimension * 0.72f,
                                        ),
                                        radius = size.minDimension * 0.72f,
                                    )
                                }
                                .clip(CircleShape)
                                .background(LoadingPlayOverlayBg, CircleShape)
                                .border(2.dp, LoadingVideoBorder, CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClick = togglePlayPause,
                                )
                                .testTag("startup_video_play_overlay"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Putar video",
                                tint = LoadingPlayIconTint,
                                modifier = Modifier.size(32.dp),
                            )
                        }
                    }
                }

                // 3. Bar loading membaca progressState di fase draw (tanpa rekomposisi layar)
                StartupLoadingBar(
                    progressProvider = { progressState.floatValue },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun StartupRouterStatusPill(
    routerStatus: RouterStatus,
    routerStatusLabel: String,
    dotCount: Int,
    isBarFull: Boolean,
    onCheckStatus: () -> Unit,
) {
    val pillText = when (routerStatus) {
        is RouterStatus.Connected -> stringResource(R.string.startup_router_connected)
        RouterStatus.Checking, is RouterStatus.Starting -> "9Router loading" + ".".repeat(dotCount)
        is RouterStatus.Disconnected -> stringResource(R.string.startup_router_disconnected)
    }
    val isDisconnected = routerStatus is RouterStatus.Disconnected
    val activePillDot = if (isDisconnected) LoadingDisconnectedDot else LoadingPillDot
    val activePillBorder = if (isDisconnected) LoadingDisconnectedBorder else LoadingPillBorder
    val activePillFill = if (isDisconnected) LoadingDisconnectedFill else LoadingPillFill

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .graphicsLayer { alpha = if (isBarFull) 0f else 1f }
            .defaultMinSize(minHeight = 48.dp)
            .clip(CircleShape)
            .background(activePillFill, CircleShape)
            .border(2.dp, activePillBorder, CircleShape)
            .clickable(
                enabled = !isBarFull,
                role = Role.Button,
                onClick = onCheckStatus,
            )
            .padding(horizontal = 22.dp, vertical = 9.dp)
            .semantics {
                contentDescription = "$pillText ($routerStatusLabel)"
            }
            .testTag("startup_router_status_pill"),
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            0.0f to activePillDot,
                            0.55f to activePillDot.copy(alpha = 0.7f),
                            1.0f to Color.Transparent,
                            center = center,
                            radius = size.minDimension * 0.5f + 8.dp.toPx(),
                        ),
                        radius = size.minDimension * 0.5f + 8.dp.toPx(),
                    )
                }
                .background(activePillDot, CircleShape),
        )
        Text(
            text = pillText,
            style = TextStyle(
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 17.sp,
                color = LoadingPillText,
            ),
        )
    }
}
