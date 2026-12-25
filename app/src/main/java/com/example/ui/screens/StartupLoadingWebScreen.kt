package com.example.ui.screens

import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.example.data.settings.LoadingMediaAssetResponder
import com.example.data.settings.LoadingStorage
import com.example.ui.components.LoadingProgressMath
import com.example.ui.components.StartupLoadingBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

private const val TAG_LOADING_STAGE = "LoadingStage"

object StartupLoadingGate {
    const val WATCHDOG_TIMEOUT_MS = 25_000L

    fun shouldCompleteSplash(
        isMenuReady: Boolean,
        isLoadingDone: Boolean,
        timedOut: Boolean,
    ): Boolean = timedOut || (isMenuReady && isLoadingDone)
}

data class NormalizedFrameRect(
    val leftFrac: Float,
    val topFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val radiusFrac: Float,
) {
    val isValid: Boolean
        get() = leftFrac.isFinite() &&
            topFrac.isFinite() &&
            widthFrac.isFinite() &&
            heightFrac.isFinite() &&
            radiusFrac.isFinite() &&
            widthFrac > 0.01f &&
            heightFrac > 0.01f
}

class LoadingAndroidJsBridge(
    private val onLoadingDoneCallback: () -> Unit,
    private val onNeedAudioFallbackCallback: (String, Double) -> Unit = { _, _ -> },
    private val onVideoAudioEndedCallback: () -> Unit = {},
    private val isNativeVideoEnabledProvider: () -> Boolean = { false },
    private val onNativeVideoStartCallback: (String) -> Unit = {},
    private val onNativeFrameRectCallback: (NormalizedFrameRect) -> Unit = {},
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun onLoadingDone() {
        mainHandler.post { onLoadingDoneCallback() }
    }

    @JavascriptInterface
    fun onNeedAudioFallback(id: String?, positionSeconds: Double) {
        mainHandler.post { onNeedAudioFallbackCallback(id.orEmpty(), positionSeconds) }
    }

    @JavascriptInterface
    fun onVideoAudioEnded() {
        mainHandler.post { onVideoAudioEndedCallback() }
    }

    @JavascriptInterface
    fun isNativeVideoEnabled(): Boolean =
        runCatching { isNativeVideoEnabledProvider() }.getOrDefault(false)

    @JavascriptInterface
    fun onNativeVideoStart(id: String?) {
        mainHandler.post { onNativeVideoStartCallback(id.orEmpty()) }
    }

    @JavascriptInterface
    fun onNativeFrameRect(
        leftFrac: Double,
        topFrac: Double,
        widthFrac: Double,
        heightFrac: Double,
        radiusFrac: Double,
    ) {
        val rect = NormalizedFrameRect(
            leftFrac = leftFrac.toFloat(),
            topFrac = topFrac.toFloat(),
            widthFrac = widthFrac.toFloat(),
            heightFrac = heightFrac.toFloat(),
            radiusFrac = radiusFrac.toFloat(),
        )
        if (rect.isValid) {
            mainHandler.post { onNativeFrameRectCallback(rect) }
        }
    }
}

private val LoadingSplashBackground = Color(0xFF0D0510)
private val NormalBgCenter = Color(0xFF3A0F33)
private val NormalBgMid = Color(0xFF1A0818)
private val NormalBgEdge = Color(0xFF0B040E)
private val NormalFrameBorder = Color(0xFFFF5CAB)
private val NormalFrameGlow = Color(0xAAFF3CAA)

private val AphroditeTopGold = Color(0x61FFD68C)
private val AphroditeBgCenter = Color(0xFF6A2046)
private val AphroditeBgMid = Color(0xFF3A1030)
private val AphroditeBgEdge = Color(0xFF170614)
private val AphroditeFrameBorder = Color(0xFFF2CF84)
private val AphroditeFrameGlowGold = Color(0x99FFBE6E)
private val AphroditeFrameGlowPink = Color(0x59FF5C96)

private data class PetalSpec(
    val xFrac: Float,
    val phase: Float,
    val speed: Float,
    val scale: Float,
    val drift: Float,
)

private data class SparkleSpec(
    val xFrac: Float,
    val yFrac: Float,
    val phase: Float,
    val speed: Float,
)

@Composable
fun StartupLoadingWebScreen(
    isMenuReady: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val latestOnFinished by rememberUpdatedState(onFinished)

    val activeId = remember { LoadingStorage.getLoadingId(appContext) }
    var isLoadingDone by remember { mutableStateOf(false) }
    var timedOut by remember { mutableStateOf(false) }
    var hasCompleted by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(StartupLoadingGate.WATCHDOG_TIMEOUT_MS)
        if (!hasCompleted) {
            timedOut = true
        }
    }

    LaunchedEffect(isMenuReady, isLoadingDone, timedOut) {
        if (!hasCompleted && StartupLoadingGate.shouldCompleteSplash(
                isMenuReady = isMenuReady,
                isLoadingDone = isLoadingDone,
                timedOut = timedOut,
            )
        ) {
            hasCompleted = true
            latestOnFinished()
        }
    }

    NativeLoadingStageScreen(
        loadingId = activeId,
        isPreview = false,
        onLoadingDone = { isLoadingDone = true },
        screenTag = "startup_loading_webview_screen",
        stageTag = "startup_loading_webview",
        modifier = modifier.fillMaxSize(),
    )
}

@Composable
fun LoadingPreviewWebOverlay(
    loadingId: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val normalizedId = LoadingStorage.normalizeIdOrNull(loadingId) ?: LoadingStorage.DEFAULT_ID
    val loadingName = LoadingStorage.defaultNameForId(normalizedId)
    val latestOnClose by rememberUpdatedState(onClose)

    BackHandler(onBack = latestOnClose)

    var stopTrigger by remember(normalizedId) { mutableStateOf(0) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF12060F))
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("loading_preview_overlay"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF12060F))
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Pratinjau: $loadingName",
                color = Color(0xFFFF8CC6),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            OutlinedButton(
                onClick = {
                    stopTrigger++
                    latestOnClose()
                },
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, Color(0xFFFF8CC6)),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color(0xB3280E24),
                    contentColor = Color(0xFFFFCFE6),
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .testTag("loading_preview_close_button"),
            ) {
                Text(
                    text = "Tutup",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
        HorizontalDivider(color = Color(0xFF5A2D52), thickness = 1.dp)
        NativeLoadingStageScreen(
            loadingId = normalizedId,
            isPreview = true,
            onLoadingDone = {},
            stopSignal = stopTrigger,
            screenTag = "loading_preview_stage",
            stageTag = "loading_preview_webview",
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun NativeLoadingStageScreen(
    loadingId: String,
    isPreview: Boolean,
    onLoadingDone: () -> Unit,
    screenTag: String,
    stageTag: String,
    modifier: Modifier = Modifier,
    stopSignal: Int = 0,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestOnLoadingDone by rememberUpdatedState(onLoadingDone)

    val isAphrodite = loadingId == LoadingStorage.ID_APHRODITE
    val progressState = remember(loadingId) { mutableFloatStateOf(0f) }
    var hasCompleted by remember(loadingId) { mutableStateOf(false) }
    var useFallbackTimer by remember(loadingId) { mutableStateOf(false) }
    var animTimeSec by remember(loadingId) { mutableFloatStateOf(0f) }

    val petals = remember {
        List(16) { idx ->
            PetalSpec(
                xFrac = ((idx * 61 + 17) % 94) / 100f + 0.03f,
                phase = ((idx * 37) % 100) / 100f,
                speed = 0.075f + (idx % 5) * 0.015f,
                scale = 0.65f + (idx % 4) * 0.2f,
                drift = 18f + (idx % 3) * 8f,
            )
        }
    }
    val sparkles = remember {
        List(14) { idx ->
            SparkleSpec(
                xFrac = ((idx * 73 + 11) % 94) / 100f + 0.03f,
                yFrac = ((idx * 43 + 9) % 90) / 100f + 0.04f,
                phase = ((idx * 29) % 100) / 100f,
                speed = 0.35f + (idx % 4) * 0.1f,
            )
        }
    }

    val exoPlayer = remember(appContext, loadingId) {
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        val rawResId = LoadingMediaAssetResponder.rawResForId(loadingId)
        val uri = Uri.parse("android.resource://${appContext.packageName}/$rawResId")
        ExoPlayer.Builder(appContext).build().apply {
            setAudioAttributes(audioAttributes, true)
            setMediaItem(MediaItem.fromUri(uri))
            repeatMode = Player.REPEAT_MODE_OFF
            setPlaybackSpeed(1f)
            volume = 1f
            playWhenReady = true
            prepare()
        }
    }

    val playerView = remember(context, exoPlayer) {
        (LayoutInflater.from(context).inflate(R.layout.view_startup_player, null, false) as PlayerView).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            useController = false
            setShutterBackgroundColor(AndroidColor.TRANSPARENT)
            setKeepContentOnPlayerReset(true)
            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
            keepScreenOn = true
            isClickable = false
            isFocusable = false
            player = exoPlayer
        }
    }

    LaunchedEffect(stopSignal) {
        if (stopSignal > 0) {
            exoPlayer.playWhenReady = false
        }
    }

    DisposableEffect(exoPlayer, lifecycleOwner) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED && !hasCompleted) {
                    progressState.floatValue = 1f
                    hasCompleted = true
                    exoPlayer.playWhenReady = false
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                Log.e(TAG_LOADING_STAGE, "ExoPlayer error for loadingId=$loadingId: ${error.message}", error)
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
                    if (!hasCompleted && !useFallbackTimer) {
                        exoPlayer.volume = 1f
                        exoPlayer.playWhenReady = true
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)

        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            exoPlayer.removeListener(listener)
            playerView.player = null
            exoPlayer.release()
        }
    }

    // Drive background animations (Aphrodite petals/sparkles) + sync progress bar with ExoPlayer
    LaunchedEffect(exoPlayer, loadingId, isAphrodite) {
        val startNanos = withFrameNanos { it }
        while (isActive) {
            withFrameNanos { frameNanos ->
                if (isAphrodite) {
                    animTimeSec = ((frameNanos - startNanos) / 1_000_000_000f)
                }
                if (!hasCompleted && !useFallbackTimer) {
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
    }

    // Fallback progress timer only if ExoPlayer fails with a codec error
    LaunchedEffect(useFallbackTimer, hasCompleted) {
        if (useFallbackTimer && !hasCompleted) {
            val steps = 100
            for (i in 1..steps) {
                if (hasCompleted) break
                progressState.floatValue = (i / steps.toFloat()).coerceIn(0f, 1f)
                delay(100L)
            }
            progressState.floatValue = 1f
            hasCompleted = true
        }
    }

    // Notify startup completion after holding the finished frame briefly
    LaunchedEffect(hasCompleted, isPreview) {
        if (hasCompleted && !isPreview) {
            progressState.floatValue = 1f
            delay(700L)
            if (hasCompleted) {
                latestOnLoadingDone()
            }
        }
    }

    val replayVideo: () -> Unit = {
        if (isPreview && hasCompleted) {
            hasCompleted = false
            useFallbackTimer = false
            progressState.floatValue = 0f
            exoPlayer.seekTo(0L)
            exoPlayer.volume = 1f
            exoPlayer.playWhenReady = true
        }
    }

    val frameBorderColor = if (isAphrodite) AphroditeFrameBorder else NormalFrameBorder
    val frameShape = RoundedCornerShape(22.dp)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(LoadingSplashBackground)
            .drawBehind {
                if (isAphrodite) {
                    drawAphroditeBackdrop(size)
                } else {
                    drawNormalBackdrop(size)
                }
            }
            .pointerInput(exoPlayer, isPreview, hasCompleted) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    exoPlayer.volume = 1f
                }
            }
            .then(
                if (isPreview && hasCompleted) {
                    Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = replayVideo,
                    )
                } else {
                    Modifier
                },
            )
            .testTag(screenTag),
    ) {
        if (isAphrodite) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawAphroditePillarsAndEffects(
                    timeSec = animTimeSec,
                    petals = petals,
                    sparkles = sparkles,
                )
            }
        }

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
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 16.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .drawBehind {
                            val cornerPx = 22.dp.toPx()
                            val outerColor = if (isAphrodite) AphroditeFrameGlowPink else NormalFrameGlow
                            val innerColor = if (isAphrodite) AphroditeFrameGlowGold else NormalFrameGlow
                            drawRoundRect(
                                color = outerColor.copy(alpha = 0.20f),
                                topLeft = Offset(-7.dp.toPx(), -7.dp.toPx()),
                                size = Size(size.width + 14.dp.toPx(), size.height + 14.dp.toPx()),
                                cornerRadius = CornerRadius(cornerPx + 7.dp.toPx()),
                                style = Stroke(width = 10.dp.toPx()),
                            )
                            drawRoundRect(
                                color = innerColor.copy(alpha = 0.34f),
                                topLeft = Offset(-2.dp.toPx(), -2.dp.toPx()),
                                size = Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
                                cornerRadius = CornerRadius(cornerPx + 2.dp.toPx()),
                                style = Stroke(width = 4.dp.toPx()),
                            )
                        }
                        .clip(frameShape)
                        .background(Color(0xFF12060F))
                        .semantics {
                            contentDescription = if (isAphrodite) {
                                "Video loading Aphrodite"
                            } else {
                                "Video loading Normal"
                            }
                        }
                        .testTag(stageTag),
                ) {
                    AndroidView(
                        factory = {
                            playerView.apply {
                                (parent as? ViewGroup)?.removeView(this)
                            }
                        },
                        update = {},
                        modifier = Modifier.fillMaxSize(),
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .border(3.dp, frameBorderColor, frameShape),
                    )

                    if (isPreview && hasCompleted) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(Color(0xAA12060F), CircleShape)
                                .border(2.dp, frameBorderColor, CircleShape)
                                .clickable(
                                    role = Role.Button,
                                    onClick = replayVideo,
                                )
                                .testTag("loading_preview_replay_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Replay,
                                contentDescription = "Putar ulang pratinjau",
                                tint = frameBorderColor,
                                modifier = Modifier.size(28.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(34.dp))

                StartupLoadingBar(
                    progressProvider = { progressState.floatValue },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

private fun DrawScope.drawNormalBackdrop(size: Size) {
    val radius = max(size.width * 0.72f, size.height * 0.55f)
    drawRect(
        brush = Brush.radialGradient(
            0.0f to NormalBgCenter,
            0.45f to NormalBgMid,
            1.0f to NormalBgEdge,
            center = Offset(size.width * 0.5f, size.height * 0.62f),
            radius = radius,
        ),
    )
}

private fun DrawScope.drawAphroditeBackdrop(size: Size) {
    val baseRadius = max(size.width * 0.75f, size.height * 0.58f)
    drawRect(
        brush = Brush.radialGradient(
            0.0f to AphroditeBgCenter,
            0.42f to AphroditeBgMid,
            1.0f to AphroditeBgEdge,
            center = Offset(size.width * 0.5f, size.height * 0.62f),
            radius = baseRadius,
        ),
    )
    drawRect(
        brush = Brush.radialGradient(
            0.0f to AphroditeTopGold,
            0.70f to Color.Transparent,
            center = Offset(size.width * 0.5f, size.height * 0.06f),
            radius = max(size.width * 0.65f, size.height * 0.36f),
        ),
    )
}

private fun DrawScope.drawAphroditePillarsAndEffects(
    timeSec: Float,
    petals: List<PetalSpec>,
    sparkles: List<SparkleSpec>,
) {
    val pillarW = size.width * 0.14f
    val stripeStep = 9.dp.toPx().coerceAtLeast(6f)
    val stripeWidth = 3.dp.toPx().coerceAtLeast(2f)

    // Left fluted column
    drawRect(
        brush = Brush.horizontalGradient(
            0.0f to Color(0x28FFE1BE),
            0.55f to Color(0x0AFFD6AA),
            1.0f to Color.Transparent,
            startX = 0f,
            endX = pillarW,
        ),
        topLeft = Offset.Zero,
        size = Size(pillarW, size.height),
    )
    // Right fluted column
    drawRect(
        brush = Brush.horizontalGradient(
            0.0f to Color.Transparent,
            0.45f to Color(0x0AFFD6AA),
            1.0f to Color(0x28FFE1BE),
            startX = size.width - pillarW,
            endX = size.width,
        ),
        topLeft = Offset(size.width - pillarW, 0f),
        size = Size(pillarW, size.height),
    )

    var x = 0f
    while (x < pillarW * 0.72f) {
        val alpha = (1f - (x / (pillarW * 0.72f))).coerceIn(0f, 1f) * 0.14f
        drawRect(
            color = Color(0xFFFFECD6).copy(alpha = alpha),
            topLeft = Offset(x, 0f),
            size = Size(stripeWidth, size.height),
        )
        drawRect(
            color = Color(0xFFFFECD6).copy(alpha = alpha),
            topLeft = Offset(size.width - x - stripeWidth, 0f),
            size = Size(stripeWidth, size.height),
        )
        x += stripeStep
    }

    // Gold column caps at top
    val capH = 8.dp.toPx()
    drawRect(
        color = Color(0x40FFE2AA),
        topLeft = Offset.Zero,
        size = Size(pillarW * 0.85f, capH),
    )
    drawRect(
        color = Color(0x40FFE2AA),
        topLeft = Offset(size.width - pillarW * 0.85f, 0f),
        size = Size(pillarW * 0.85f, capH),
    )

    // Twinkling gold sparkles
    for (sp in sparkles) {
        val cycle = ((timeSec * sp.speed + sp.phase) * 2f * PI).toFloat()
        val twinkle = ((sin(cycle) + 1f) * 0.5f)
        val r = (1.5.dp.toPx() * (0.45f + 0.75f * twinkle))
        val cx = sp.xFrac * size.width
        val cy = sp.yFrac * size.height
        drawCircle(
            color = Color(0xFFFFD68C).copy(alpha = 0.25f * twinkle),
            radius = r * 3.2f,
            center = Offset(cx, cy),
        )
        drawCircle(
            color = Color(0xFFFFE6A8).copy(alpha = 0.9f * twinkle),
            radius = r,
            center = Offset(cx, cy),
        )
    }

    // Falling petals
    val petalW = 10.dp.toPx()
    val petalH = 13.dp.toPx()
    val petalPath = Path().apply {
        moveTo(0f, -petalH * 0.5f)
        cubicTo(petalW * 0.65f, -petalH * 0.35f, petalW * 0.65f, petalH * 0.35f, 0f, petalH * 0.5f)
        cubicTo(-petalW * 0.65f, petalH * 0.35f, -petalW * 0.65f, -petalH * 0.35f, 0f, -petalH * 0.5f)
        close()
    }
    for (p in petals) {
        val progress = (timeSec * p.speed + p.phase) % 1f
        val py = -petalH + progress * (size.height + petalH * 2f)
        val sway = sin(progress * 2f * PI.toFloat()) * p.drift.dp.toPx()
        val px = (p.xFrac * size.width + sway).coerceIn(0f, size.width)
        val rot = progress * 360f
        val alpha = 0.72f * (cos((progress - 0.5f) * PI.toFloat()).coerceIn(0.25f, 1f))
        withTransform({
            translate(left = px, top = py)
            rotate(degrees = rot, pivot = Offset.Zero)
            scale(scaleX = p.scale, scaleY = p.scale, pivot = Offset.Zero)
        }) {
            drawPath(
                path = petalPath,
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFC2D8).copy(alpha = alpha),
                        Color(0xFFFF5C97).copy(alpha = alpha),
                    ),
                ),
            )
        }
    }
}
