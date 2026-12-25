package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.local.TokenStatsCalculator
import com.example.ui.theme.MagentaText
import com.example.ui.theme.MagentaTextMuted
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusWarning
import kotlin.math.roundToInt

object TokenBarMath {
    const val TOTAL_WIDTH = 1200f
    const val FILL_START_X = 251f
    const val FILL_END_X = 1069f
    const val FILL_SPAN_X = FILL_END_X - FILL_START_X // 818f

    fun computeRemainingRatio(usedTokens: Long, dailyLimit: Long): Float {
        if (dailyLimit <= 0L) return 0f
        val remaining = (dailyLimit - usedTokens.coerceAtLeast(0L)).coerceAtLeast(0L)
        return (remaining.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
    }

    fun computeUsedPercent(usedTokens: Long, dailyLimit: Long): Int {
        if (dailyLimit <= 0L) return 100
        val pct = ((usedTokens.coerceAtLeast(0L).toDouble() / dailyLimit.toDouble()) * 100.0).roundToInt()
        return pct.coerceAtLeast(0)
    }

    fun computeVisibleRightRatio(remainingRatio: Float): Float {
        val clamped = remainingRatio.coerceIn(0f, 1f)
        return (FILL_START_X + FILL_SPAN_X * clamped) / TOTAL_WIDTH
    }
}

@Composable
fun TokenLimitBar(
    usedTokens: Long,
    dailyLimit: Long,
    modifier: Modifier = Modifier,
    showSummaryText: Boolean = true,
    showWarningBanner: Boolean = true,
) {
    val remainingRatio = TokenBarMath.computeRemainingRatio(usedTokens, dailyLimit)
    val usedPercent = TokenBarMath.computeUsedPercent(usedTokens, dailyLimit)
    val animatedRemaining by animateFloatAsState(
        targetValue = remainingRatio,
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "token_limit_remaining_ratio",
    )

    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f)
                .testTag("settings_token_limit_bar"),
        ) {
            if (animatedRemaining <= 0.001f) {
                Image(
                    painter = painterResource(id = R.drawable.bar_kosong),
                    contentDescription = "Bar sisa token harian kosong",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.bar_layer_latar),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
                Image(
                    painter = painterResource(id = R.drawable.bar_layer_isi),
                    contentDescription = "Sisa token harian",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val rightRatio = TokenBarMath.computeVisibleRightRatio(animatedRemaining)
                            val clipRight = (size.width * rightRatio).coerceIn(0f, size.width)
                            clipRect(
                                left = 0f,
                                top = 0f,
                                right = clipRight,
                                bottom = size.height,
                            ) {
                                this@drawWithContent.drawContent()
                            }
                        },
                )
                Image(
                    painter = painterResource(id = R.drawable.bar_layer_bingkai),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        if (showSummaryText) {
            Spacer(modifier = Modifier.height(6.dp))

            val formattedUsed = TokenStatsCalculator.formatIndonesianNumber(usedTokens.coerceAtLeast(0L))
            val formattedLimit = TokenStatsCalculator.formatIndonesianNumber(dailyLimit.coerceAtLeast(1L))
            Text(
                text = "Terpakai $formattedUsed dari $formattedLimit token ($usedPercent%)",
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = if (usedPercent >= 100) StatusError else MagentaTextMuted,
                modifier = Modifier.testTag("settings_token_usage_summary"),
            )
        }

        if (showWarningBanner) {
            AnimatedVisibility(visible = usedPercent >= 80) {
                val isExhausted = usedPercent >= 100 || remainingRatio <= 0f
                val alertColor = if (isExhausted) StatusError else StatusWarning
                val alertText = if (isExhausted) {
                    "Limit harian habis ($usedPercent%). Reset otomatis pukul 00.00."
                } else {
                    "Peringatan: pemakaian token harian sudah mencapai $usedPercent%."
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = alertColor.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, alertColor.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("settings_token_limit_warning"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = alertColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = alertText,
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                            color = MagentaText,
                        )
                    }
                }
            }
        }
    }
}
