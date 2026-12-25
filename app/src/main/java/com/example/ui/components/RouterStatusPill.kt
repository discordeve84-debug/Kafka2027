package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.RouterStatus

const val ROUTER_STATUS_PILL_SHARED_KEY = "router_status_pill"

private val PillBg = Color(0xFF210B1C)
private val PillPinkAccent = Color(0xFFFF5CAB)
private val PillActiveGreen = Color(0xFF4ADE9A)
private val PillStartingAmber = Color(0xFFFFB74D)
private val PillDisconnectedGray = Color(0xFF8C7784)
private val PillTextDefault = Color(0xFFE5C8D7)
private val PillTextActive = Color(0xFFFFF1F7)

@Composable
fun SharedRouterStatusPill(
    status: RouterStatus,
    showFullStatusText: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    val targetDotColor = when (status) {
        is RouterStatus.Connected -> PillActiveGreen
        is RouterStatus.Starting -> PillStartingAmber
        RouterStatus.Checking -> PillPinkAccent
        is RouterStatus.Disconnected -> PillDisconnectedGray
    }
    val dotColor by animateColorAsState(
        targetValue = targetDotColor,
        animationSpec = tween(durationMillis = 300),
        label = "router_pill_dot_color",
    )

    val targetBorderColor = when {
        showFullStatusText && status is RouterStatus.Connected -> PillActiveGreen.copy(alpha = 0.65f)
        showFullStatusText && status is RouterStatus.Starting -> PillStartingAmber.copy(alpha = 0.60f)
        else -> PillPinkAccent.copy(alpha = 0.45f)
    }
    val borderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 300),
        label = "router_pill_border_color",
    )

    val isPulsing = status is RouterStatus.Checking ||
        status is RouterStatus.Starting ||
        status is RouterStatus.Connected
    val pulseTransition = rememberInfiniteTransition(label = "router_pill_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "router_pill_pulse_alpha",
    )

    val labelText = if (showFullStatusText) {
        when (status) {
            is RouterStatus.Connected -> stringResource(R.string.startup_router_connected)
            RouterStatus.Checking,
            RouterStatus.Starting,
            -> stringResource(R.string.startup_router_loading)
            is RouterStatus.Disconnected -> stringResource(R.string.startup_router_disconnected)
        }
    } else {
        "9Router"
    }

    Surface(
        shape = CircleShape,
        color = PillBg,
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(
                horizontal = if (showFullStatusText) 16.dp else 12.dp,
                vertical = if (showFullStatusText) 8.dp else 6.dp,
            ),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(if (showFullStatusText) 12.dp else 10.dp),
            ) {
                if (isPulsing) {
                    Box(
                        modifier = Modifier
                            .size(if (showFullStatusText) 12.dp else 10.dp)
                            .graphicsLayer { alpha = pulseAlpha * 0.40f }
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(if (showFullStatusText) 8.dp else 7.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                )
            }
            Spacer(modifier = Modifier.width(if (showFullStatusText) 8.dp else 6.dp))
            AnimatedContent(
                targetState = labelText,
                transitionSpec = {
                    fadeIn(tween(250, easing = FastOutSlowInEasing)) togetherWith
                        fadeOut(tween(250, easing = FastOutSlowInEasing))
                },
                label = "router_pill_label_anim",
            ) { text ->
                Text(
                    text = text,
                    fontSize = if (showFullStatusText) 13.sp else 12.sp,
                    fontWeight = if (showFullStatusText) FontWeight.SemiBold else FontWeight.Medium,
                    color = if (showFullStatusText && status is RouterStatus.Connected) {
                        PillTextActive
                    } else {
                        PillTextDefault
                    },
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
