package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.home.ZodiacSign
import com.example.data.local.ModelQuotaStatus
import com.example.data.local.TokenBarQuotaMath
import com.example.data.local.TokenStatsCalculator
import com.example.ui.components.CrimsonTextFontFamily
import com.example.ui.components.DmSansFontFamily
import com.example.ui.theme.AppMotion
import com.example.ui.theme.glassEntrance
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal object SettingsPalette {
    val BgDark = Color(0xFF12060F)
    val CardBg = Color(0x4D1F0E1C) // transparent glass ~30%
    val CardBorder = Color(0x45FFFFFF) // luminous hairline rim
    val InputBg = Color(0x59160914) // transparent input ~35%
    val InputFocusBorder = Color(0xFFFF5CAB)
    val PillBg = Color(0x52140812) // transparent pill ~32%
    val PillBorder = Color(0x66FF7AC0)
    val PrimaryPink = Color(0xFFFF4FA8)
    val PrimaryPinkDeep = Color(0xFFC2185B)
    val PrimaryBorder = Color(0xFFFF88CA)
    val SwitchActiveTrack = Color(0xFFB8127A)
    val SwitchInactiveTrack = Color(0x661B0B19)
    val TitlePink = Color(0xFFFF9BD0)
    val IconPink = Color(0xFFFF79BE)
    val BadgeBg = Color(0x735B1A45)
    val BadgeText = Color(0xFFFFE0EE)
    val TextPrimary = Color(0xFFFBEAF3)
    val TextLabel = Color(0xFFEEDBE6)
    val TextSub = Color(0xFFD6B9C9)
    val TextSubtitle = Color(0xFFD2B5C6)
    val TextMuted = Color(0xFFC7A8BA)
    val TextAxis = Color(0xFFB898AC)
    val LocationActive = Color(0xFF4EE6A8)

    // Kartu limit token roleplay (#crp)
    val RoleplayCardBg = Color(0x540E1826)
    val RoleplayCardBorder = Color(0x665FB4FF)
    val RoleplayIconBlue = Color(0xFF6BC0FF)
    val RoleplayBadgeBg = Color(0x6E16406E)
    val RoleplayBadgeText = Color(0xFFDDF0FF)
    val RoleplayInputBg = Color(0x5C090F18)
    val RoleplayInputFocusBorder = Color(0xFF6BC0FF)
    val RoleplaySubBlue = Color(0xFFBDD4E8)

    // Kartu horoskop: ungu (#chor)
    val HoroscopeCardBg = Color(0x541A0F28)
    val HoroscopeCardBorder = Color(0x66C9A2FF)
    val HoroscopeIconPurple = Color(0xFFD1B0FF)
    val HoroscopeTagText = Color(0xFFD7C5F0)
    val HoroscopeTileBg = Color(0x4D0E0818)
    val HoroscopeGlyphPurple = Color(0xFFE1CEFA)
    val HoroscopeLabelPurple = Color(0xFFC8B5E2)
    val HoroscopeSelectedBorder = Color(0xFFD4B5FF)
    val HoroscopeSelectedTop = Color(0xB87A3FC4)
    val HoroscopeSelectedBottom = Color(0xB84A1F86)
    val HoroscopeSelectedGlow = Color(0x669B5CFF)
    val HoroscopeInfoText = Color(0xFFCBB8E6)
}

object SettingsTokenBarMath {
    const val VIEWBOX_WIDTH = 1200f
    const val FILL_START_X = 250f
    const val FILL_SPAN_X = 820f
    const val EMPTY_THRESHOLD = 0.004f
    const val MAX_LIMIT_DIGITS = 12

    fun computeRemainingTokens(usedTokens: Long, dailyLimit: Long): Long {
        if (dailyLimit <= 0L) return 0L
        return (dailyLimit - usedTokens.coerceAtLeast(0L)).coerceAtLeast(0L)
    }

    fun computeRemainingRatio(usedTokens: Long, dailyLimit: Long): Float {
        if (dailyLimit <= 0L) return 0f
        val remaining = computeRemainingTokens(usedTokens, dailyLimit)
        return (remaining.toFloat() / dailyLimit.toFloat()).coerceIn(0f, 1f)
    }

    fun isEmptyBar(remainingRatio: Float): Boolean =
        remainingRatio.coerceIn(0f, 1f) <= EMPTY_THRESHOLD

    fun computeVisibleRightRatio(remainingRatio: Float): Float {
        val clamped = remainingRatio.coerceIn(0f, 1f)
        return (FILL_START_X + FILL_SPAN_X * clamped) / VIEWBOX_WIDTH
    }

    fun computeRemainingPercent(remainingRatio: Float): Int =
        (remainingRatio.coerceIn(0f, 1f) * 100f).roundToInt().coerceIn(0, 100)

    fun filterLimitDigits(raw: String): String =
        raw.filter { it.isDigit() }.take(MAX_LIMIT_DIGITS)

    fun formatWithDotThousands(value: Long): String {
        val digits = value.coerceAtLeast(0L).toString()
        return insertDotSeparators(digits)
    }

    fun insertDotSeparators(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        var count = 0
        for (i in digits.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) {
                sb.append('.')
            }
            sb.append(digits[i])
            count++
        }
        return sb.reverse().toString()
    }
}

class IndonesianThousandsVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val digits = text.text
        if (digits.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }
        val formatted = SettingsTokenBarMath.insertDotSeparators(digits)
        val origToTrans = IntArray(digits.length + 1)
        val transToOrig = IntArray(formatted.length + 1)

        var origIdx = 0
        for (transIdx in formatted.indices) {
            transToOrig[transIdx] = origIdx
            if (formatted[transIdx] != '.') {
                origToTrans[origIdx] = transIdx
                origIdx++
            }
        }
        origToTrans[digits.length] = formatted.length
        transToOrig[formatted.length] = digits.length

        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int =
                origToTrans[offset.coerceIn(0, digits.length)]

            override fun transformedToOriginal(offset: Int): Int =
                transToOrig[offset.coerceIn(0, formatted.length)]
        }
        return TransformedText(AnnotatedString(formatted), mapping)
    }
}

@Composable
internal fun SettingsGlassCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SettingsPalette.CardBg,
    borderColor: Color = SettingsPalette.CardBorder,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    borderColor.copy(alpha = 0.50f),
                ),
            ),
        ),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .glassEntrance(index = 1),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent,
                            Color.White.copy(alpha = 0.04f),
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            content()
        }
    }
}

private val RoleplayBarColorFilter by lazy {
    // Matches CSS filter: hue-rotate(-118deg) saturate(1.15)
    ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.004411f, 1.826932f, -0.831343f, 0f, 0f,
                0.182824f, 0.418881f, 0.398294f, 0f, 0f,
                1.127137f, 0.374925f, -0.502061f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

@Composable
internal fun SettingsLimitTokenCard(
    usedTokens: Long,
    limitInput: String,
    onLimitInputChange: (String) -> Unit,
    modelQuotaStatus: ModelQuotaStatus? = null,
    modelName: String = "",
    onCountdownExpired: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    SettingsTokenLimitCardContent(
        title = "Limit token hari ini",
        inputLabel = "Limit token per hari",
        usedTokens = usedTokens,
        limitInput = limitInput,
        onLimitInputChange = onLimitInputChange,
        modelQuotaStatus = modelQuotaStatus,
        modelName = modelName,
        onCountdownExpired = onCountdownExpired,
        cardBg = SettingsPalette.CardBg,
        cardBorder = SettingsPalette.CardBorder,
        iconTint = SettingsPalette.IconPink,
        badgeBg = SettingsPalette.BadgeBg,
        badgeText = SettingsPalette.BadgeText,
        subTextColor = SettingsPalette.TextSub,
        inputBg = SettingsPalette.InputBg,
        inputFocusBorder = SettingsPalette.InputFocusBorder,
        unitTextColor = SettingsPalette.TextMuted,
        barColorFilter = null,
        countdownBg = Color(0xCC160511),
        countdownBorder = Color(0x99FF6FB5),
        countdownTextColor = Color(0xFFFFD6EC),
        filledContentDescription = "Sisa token harian",
        emptyContentDescription = "Sisa token harian habis",
        cardTestTag = "settings_limit_card",
        badgeTestTag = "settings_token_percent_badge",
        barTestTag = "settings_token_limit_bar",
        remainingTestTag = "settings_token_remaining_text",
        inputTestTag = "settings_daily_limit_input",
        modifier = modifier,
    )
}

@Composable
internal fun SettingsRoleplayLimitTokenCard(
    usedTokens: Long,
    limitInput: String,
    onLimitInputChange: (String) -> Unit,
    modelQuotaStatus: ModelQuotaStatus? = null,
    modelName: String = "",
    onCountdownExpired: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    SettingsTokenLimitCardContent(
        title = "Limit token roleplay hari ini",
        inputLabel = "Limit token roleplay per hari",
        usedTokens = usedTokens,
        limitInput = limitInput,
        onLimitInputChange = onLimitInputChange,
        modelQuotaStatus = modelQuotaStatus,
        modelName = modelName,
        onCountdownExpired = onCountdownExpired,
        cardBg = SettingsPalette.RoleplayCardBg,
        cardBorder = SettingsPalette.RoleplayCardBorder,
        iconTint = SettingsPalette.RoleplayIconBlue,
        badgeBg = SettingsPalette.RoleplayBadgeBg,
        badgeText = SettingsPalette.RoleplayBadgeText,
        subTextColor = SettingsPalette.RoleplaySubBlue,
        inputBg = SettingsPalette.RoleplayInputBg,
        inputFocusBorder = SettingsPalette.RoleplayInputFocusBorder,
        unitTextColor = SettingsPalette.RoleplaySubBlue,
        barColorFilter = RoleplayBarColorFilter,
        countdownBg = Color(0xCC07111C),
        countdownBorder = Color(0x995FB4FF),
        countdownTextColor = Color(0xFFD6EDFF),
        filledContentDescription = "Sisa token roleplay harian",
        emptyContentDescription = "Sisa token roleplay harian habis",
        cardTestTag = "settings_roleplay_limit_card",
        badgeTestTag = "settings_roleplay_token_percent_badge",
        barTestTag = "settings_roleplay_token_limit_bar",
        remainingTestTag = "settings_roleplay_token_remaining_text",
        inputTestTag = "settings_roleplay_daily_limit_input",
        modifier = modifier,
    )
}

@Composable
private fun SettingsTokenLimitCardContent(
    title: String,
    inputLabel: String,
    usedTokens: Long,
    limitInput: String,
    onLimitInputChange: (String) -> Unit,
    modelQuotaStatus: ModelQuotaStatus?,
    modelName: String,
    onCountdownExpired: () -> Unit,
    cardBg: Color,
    cardBorder: Color,
    iconTint: Color,
    badgeBg: Color,
    badgeText: Color,
    subTextColor: Color,
    inputBg: Color,
    inputFocusBorder: Color,
    unitTextColor: Color,
    barColorFilter: ColorFilter?,
    countdownBg: Color,
    countdownBorder: Color,
    countdownTextColor: Color,
    filledContentDescription: String,
    emptyContentDescription: String,
    cardTestTag: String,
    badgeTestTag: String,
    barTestTag: String,
    remainingTestTag: String,
    inputTestTag: String,
    modifier: Modifier = Modifier,
) {
    val liveLimit = limitInput.toLongOrNull() ?: 0L
    var nowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    val nextMidnightMs = remember(nowMs / 60_000L) {
        nowMs + TokenStatsCalculator.millisUntilNextMidnight(nowMs)
    }
    val displayState = TokenBarQuotaMath.resolveBarState(
        localUsedTokens = usedTokens,
        localDailyLimit = liveLimit,
        modelQuota = modelQuotaStatus,
        nowMs = nowMs,
        nextMidnightEpochMs = nextMidnightMs,
    )

    LaunchedEffect(displayState.isExhausted, displayState.refillAtEpochMs) {
        val resetTarget = displayState.refillAtEpochMs
        if (displayState.isExhausted && resetTarget != null) {
            var expiredNotified = false
            while (true) {
                val tick = System.currentTimeMillis()
                nowMs = tick
                if (!expiredNotified && tick >= resetTarget) {
                    expiredNotified = true
                    onCountdownExpired()
                }
                delay(1_000L)
            }
        }
    }

    val context = LocalContext.current
    val remainingTokens = displayState.remainingTokens
    val remainingRatio = displayState.remainingRatio
    val isEmpty = displayState.isExhausted || SettingsTokenBarMath.isEmptyBar(remainingRatio)
    val remainingPercent = if (isEmpty) 0 else displayState.remainingPercent
    val visibleRightRatioTarget = if (isEmpty) 0f else SettingsTokenBarMath.computeVisibleRightRatio(remainingRatio)
    val animatedVisibleRightRatio by animateFloatAsState(
        targetValue = visibleRightRatioTarget,
        animationSpec = AppMotion.tweenSpec(context, AppMotion.STANDARD_DURATION_MS),
        label = "token_bar_fill_ratio",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val thousandsTransformation = remember { IndonesianThousandsVisualTransformation() }

    SettingsGlassCard(
        containerColor = cardBg,
        borderColor = cardBorder,
        modifier = modifier.testTag(cardTestTag),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
        ) {
            DashboardBarsIcon(
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = title,
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                color = SettingsPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isEmpty) countdownBg else badgeBg)
                    .border(
                        width = if (isEmpty) 1.dp else 0.dp,
                        color = if (isEmpty) countdownBorder else Color.Transparent,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 9.dp, vertical = 3.dp)
                    .testTag(badgeTestTag),
            ) {
                Text(
                    text = "$remainingPercent%",
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (isEmpty) countdownTextColor else badgeText,
                )
            }
        }

        // Bar limit (rasio 4:1, potong lurus tegak dari kiri; kosong + countdown saat habis)
        BoxWithConstraints(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f)
                .testTag(barTestTag),
        ) {
            val trackStartDp = maxWidth * (SettingsTokenBarMath.FILL_START_X / SettingsTokenBarMath.VIEWBOX_WIDTH)
            val trackWidthDp = maxWidth * (SettingsTokenBarMath.FILL_SPAN_X / SettingsTokenBarMath.VIEWBOX_WIDTH)

            if (!isEmpty) {
                Image(
                    painter = painterResource(id = R.drawable.bar_loading_latar),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = barColorFilter,
                    modifier = Modifier.fillMaxSize(),
                )
                Image(
                    painter = painterResource(id = R.drawable.bar_loading_isi_penuh),
                    contentDescription = "$filledContentDescription $remainingPercent persen",
                    contentScale = ContentScale.Fit,
                    colorFilter = barColorFilter,
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithContent {
                            val clipRight = (size.width * animatedVisibleRightRatio).coerceIn(0f, size.width)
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
                    painter = painterResource(id = R.drawable.bar_loading_bingkai),
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    colorFilter = barColorFilter,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.bar_loading_kosong),
                    contentDescription = "$emptyContentDescription, isi ulang ${displayState.countdownText}",
                    contentScale = ContentScale.Fit,
                    colorFilter = barColorFilter,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = trackStartDp)
                        .width(trackWidthDp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(countdownBg)
                            .border(1.dp, countdownBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                            .testTag("${barTestTag}_countdown"),
                    ) {
                        Text(
                            text = "Isi ulang ${displayState.countdownText}",
                            fontFamily = DmSansFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp,
                            color = countdownTextColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = SettingsTokenBarMath.formatWithDotThousands(remainingTokens),
                fontFamily = CrimsonTextFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 27.sp,
                lineHeight = 29.sp,
                color = SettingsPalette.TextPrimary,
                modifier = Modifier
                    .alignByBaseline()
                    .testTag(remainingTestTag),
            )
            Text(
                text = if (isEmpty) {
                    "habis dari ${SettingsTokenBarMath.formatWithDotThousands(displayState.effectiveLimit)} token"
                } else {
                    "sisa dari ${SettingsTokenBarMath.formatWithDotThousands(displayState.effectiveLimit)} token"
                },
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                color = subTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.alignByBaseline(),
            )
        }

        val cleanModel = modelName.trim()
        val syncSummary = when {
            displayState.isModelQuotaExhausted -> {
                val src = displayState.quotaSourceLabel ?: "API Key 9Router"
                if (cleanModel.isNotEmpty()) {
                    "Kuota model $cleanModel habis ($src)"
                } else {
                    "Kuota model AI / API key habis ($src)"
                }
            }
            displayState.isExhausted -> "Limit harian lokal habis • Isi ulang pukul 00:00"
            cleanModel.isNotEmpty() -> {
                val suffix = displayState.quotaSourceLabel?.let { " • $it" } ?: " • Terhubung API key 9Router"
                "Model: $cleanModel$suffix"
            }
            else -> null
        }
        if (!syncSummary.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = syncSummary,
                fontFamily = DmSansFontFamily,
                fontWeight = if (displayState.isExhausted) FontWeight.SemiBold else FontWeight.Normal,
                fontSize = 11.5.sp,
                color = if (displayState.isExhausted) countdownTextColor else subTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.testTag("${cardTestTag}_model_sync"),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = inputLabel,
            fontFamily = DmSansFontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            color = SettingsPalette.TextLabel,
            modifier = Modifier.padding(start = 2.dp, bottom = 6.dp),
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(inputBg)
                .border(
                    width = 1.dp,
                    color = if (isFocused) inputFocusBorder else cardBorder,
                    shape = RoundedCornerShape(16.dp),
                )
                .padding(horizontal = 14.dp),
        ) {
            BasicTextField(
                value = limitInput,
                onValueChange = { incoming ->
                    onLimitInputChange(SettingsTokenBarMath.filterLimitDigits(incoming))
                },
                singleLine = true,
                textStyle = TextStyle(
                    fontFamily = DmSansFontFamily,
                    fontSize = 15.sp,
                    color = Color.White,
                ),
                cursorBrush = SolidColor(inputFocusBorder),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                visualTransformation = thousandsTransformation,
                interactionSource = interactionSource,
                decorationBox = { innerTextField ->
                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (limitInput.isEmpty()) {
                            Text(
                                text = "0",
                                fontFamily = DmSansFontFamily,
                                fontSize = 15.sp,
                                color = SettingsPalette.TextAxis,
                            )
                        }
                        innerTextField()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag(inputTestTag),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "token",
                fontFamily = DmSansFontFamily,
                fontSize = 12.sp,
                color = unitTextColor,
            )
        }
    }
}

@Composable
internal fun DashboardBarsIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeWidth = 3.8f * sx
        drawLine(tint, Offset(5f * sx, 20f * sy), Offset(5f * sx, 12f * sy), strokeWidth, StrokeCap.Round)
        drawLine(tint, Offset(12f * sx, 20f * sy), Offset(12f * sx, 4f * sy), strokeWidth, StrokeCap.Round)
        drawLine(tint, Offset(19f * sx, 20f * sy), Offset(19f * sx, 9f * sy), strokeWidth, StrokeCap.Round)
    }
}

@Composable
internal fun PowerGlyphIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeWidth = 1.9f * sx
        drawLine(tint, Offset(12f * sx, 3f * sy), Offset(12f * sx, 11f * sy), strokeWidth, StrokeCap.Round)
        drawArc(
            color = tint,
            startAngle = -52f,
            sweepAngle = 284f,
            useCenter = false,
            topLeft = Offset(4f * sx, 5f * sy),
            size = Size(16f * sx, 16f * sy),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
        )
    }
}

@Composable
internal fun LocationPinIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val stroke = Stroke(width = 1.9f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val path = Path().apply {
            moveTo(12f * sx, 21f * sy)
            cubicTo(16f * sx, 17.5f * sy, 19f * sx, 13.5f * sy, 19f * sx, 9.5f * sy)
            cubicTo(19f * sx, 5.6f * sy, 15.9f * sx, 2.5f * sy, 12f * sx, 2.5f * sy)
            cubicTo(8.1f * sx, 2.5f * sy, 5f * sx, 5.6f * sy, 5f * sx, 9.5f * sy)
            cubicTo(5f * sx, 13.5f * sy, 8f * sx, 17.5f * sy, 12f * sx, 21f * sy)
            close()
        }
        drawPath(path, color = tint, style = stroke)
        drawCircle(
            color = tint,
            radius = 2.5f * sx,
            center = Offset(12f * sx, 9.5f * sy),
            style = stroke,
        )
    }
}

@Composable
internal fun CodeSlashesIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeWidth = 1.9f * sx
        val left = Path().apply {
            moveTo(8f * sx, 7f * sy)
            lineTo(3f * sx, 12f * sy)
            lineTo(8f * sx, 17f * sy)
        }
        val right = Path().apply {
            moveTo(16f * sx, 7f * sy)
            lineTo(21f * sx, 12f * sy)
            lineTo(16f * sx, 17f * sy)
        }
        drawPath(left, color = tint, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(right, color = tint, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(14f * sx, 4f * sy), Offset(10f * sx, 20f * sy), strokeWidth, StrokeCap.Round)
    }
}

@Composable
internal fun TerminalGlyphIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val strokeWidth = 1.9f * sx
        drawRoundRect(
            color = tint,
            topLeft = Offset(3f * sx, 4.5f * sy),
            size = Size(18f * sx, 15f * sy),
            cornerRadius = CornerRadius(3f * sx, 3f * sy),
            style = Stroke(width = strokeWidth, join = StrokeJoin.Round),
        )
        val chevron = Path().apply {
            moveTo(7.5f * sx, 10f * sy)
            lineTo(10.5f * sx, 12.5f * sy)
            lineTo(7.5f * sx, 15f * sy)
        }
        drawPath(chevron, color = tint, style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawLine(tint, Offset(13f * sx, 15f * sy), Offset(17f * sx, 15f * sy), strokeWidth, StrokeCap.Round)
    }
}

@Composable
internal fun StarGlyphIcon(
    tint: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val path = Path().apply {
            moveTo(12f * sx, 3f * sy)
            lineTo(14.4f * sx, 8.5f * sy)
            lineTo(20.4f * sx, 9.1f * sy)
            lineTo(15.9f * sx, 13.1f * sy)
            lineTo(17.2f * sx, 19f * sy)
            lineTo(12f * sx, 16f * sy)
            lineTo(6.8f * sx, 19f * sy)
            lineTo(8.1f * sx, 13.1f * sy)
            lineTo(3.6f * sx, 9.1f * sy)
            lineTo(9.6f * sx, 8.5f * sy)
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(width = 1.9f * sx, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
    }
}

@Composable
internal fun SettingsHoroscopeCard(
    selectedZodiacId: String?,
    onSelectZodiac: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selectedSign = remember(selectedZodiacId) { ZodiacSign.fromIdOrNull(selectedZodiacId) }
    val zodiacRows = remember { ZodiacSign.entries.chunked(4) }

    SettingsGlassCard(
        containerColor = SettingsPalette.HoroscopeCardBg,
        borderColor = SettingsPalette.HoroscopeCardBorder,
        modifier = modifier.testTag("settings_horoscope_card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
        ) {
            StarGlyphIcon(
                tint = SettingsPalette.HoroscopeIconPurple,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(9.dp))
            Text(
                text = "Horoskop",
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                color = SettingsPalette.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, SettingsPalette.HoroscopeCardBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp)
                    .testTag("settings_horoscope_badge"),
            ) {
                Text(
                    text = if (selectedSign != null) {
                        "${selectedSign.displayName} \u00B7 ${selectedSign.dateRange}"
                    } else {
                        "Belum dipilih"
                    },
                    fontFamily = DmSansFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 10.sp,
                    color = SettingsPalette.HoroscopeTagText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            zodiacRows.forEach { rowSigns ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rowSigns.forEach { sign ->
                        val isSelected = sign == selectedSign
                        val tileContext = LocalContext.current
                        val tileInteraction = remember { MutableInteractionSource() }
                        val isTilePressed by tileInteraction.collectIsPressedAsState()
                        val tileScale by animateFloatAsState(
                            targetValue = if (isTilePressed) 0.95f else 1f,
                            animationSpec = AppMotion.tweenSpec(tileContext, AppMotion.PRESS_DURATION_MS),
                            label = "zodiac_tile_scale_${sign.id}",
                        )
                        val tileBorderColor by animateColorAsState(
                            targetValue = if (isSelected) {
                                SettingsPalette.HoroscopeSelectedBorder
                            } else {
                                SettingsPalette.HoroscopeCardBorder
                            },
                            animationSpec = AppMotion.tweenSpec(tileContext, 180),
                            label = "zodiac_tile_border_${sign.id}",
                        )
                        val tileShape = RoundedCornerShape(14.dp)
                        val tileModifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .graphicsLayer {
                                scaleX = tileScale
                                scaleY = tileScale
                            }
                            .then(
                                if (isSelected) {
                                    Modifier.shadow(
                                        elevation = 10.dp,
                                        shape = tileShape,
                                        spotColor = SettingsPalette.HoroscopeSelectedGlow,
                                        ambientColor = SettingsPalette.HoroscopeSelectedGlow,
                                    )
                                } else {
                                    Modifier
                                },
                            )
                            .clip(tileShape)
                            .then(
                                if (isSelected) {
                                    Modifier.background(
                                        Brush.verticalGradient(
                                            listOf(
                                                SettingsPalette.HoroscopeSelectedTop,
                                                SettingsPalette.HoroscopeSelectedBottom,
                                            ),
                                        ),
                                    )
                                } else {
                                    Modifier.background(SettingsPalette.HoroscopeTileBg)
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = tileBorderColor,
                                shape = tileShape,
                            )
                            .semantics {
                                selected = isSelected
                                contentDescription = sign.displayName
                            }
                            .clickable(
                                interactionSource = tileInteraction,
                                indication = androidx.compose.foundation.LocalIndication.current,
                                onClick = { onSelectZodiac(sign.id) },
                            )
                            .testTag("settings_zodiac_${sign.id}")

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = tileModifier,
                        ) {
                            Text(
                                text = sign.glyph,
                                style = TextStyle(
                                    fontFamily = FontFamily.SansSerif,
                                    fontSize = 24.sp,
                                    lineHeight = 24.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = if (isSelected) Color.White else SettingsPalette.HoroscopeGlyphPurple,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = sign.displayName,
                                style = TextStyle(
                                    fontFamily = DmSansFontFamily,
                                    fontSize = 10.5.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = if (isSelected) Color.White else SettingsPalette.HoroscopeLabelPurple,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Pilihan ini tampil di menu Home beserta 3 persentase hariannya.",
            fontFamily = DmSansFontFamily,
            fontSize = 12.sp,
            lineHeight = 17.sp,
            color = SettingsPalette.HoroscopeInfoText,
        )
    }
}

