package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.data.chat.bersihkanBintang
import com.example.data.local.RoleplayMessageEntity
import com.example.data.roleplay.RoleplayMode
import com.example.data.roleplay.RoleplayWritingProfile
import com.example.data.settings.AppThemeMode
import com.example.ui.RouterStatus
import com.example.ui.components.LoveMenuButton
import com.example.ui.theme.AppMotion
import com.example.ui.theme.glassEntrance
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.PlusJakartaFontFamily
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusWarning
import kotlinx.coroutines.Dispatchers

private val RoleplayBg = Color(0xFF12070F)
private val RoleplayHeaderBg = Color(0x5212070F)
private val RoleplayChatBg = Color(0xFF100711)
private val RoleplayCardBg = Color(0x4D220D1C)
private val RoleplayCharacterBubbleBg = Color(0x5C220D1C)
private val RoleplayAccent = Color(0xFFFF4FA3)
private val RoleplayText = Color(0xFFFFEAF4)
private val RoleplayMuted = Color(0xFFC796AF)
private val RoleplayUserBubbleText = Color(0xFF1A0610)

@Composable
fun RoleplayScreen(
    selectedMode: RoleplayMode?,
    messages: List<RoleplayMessageEntity>,
    inputText: String,
    isSending: Boolean,
    routerStatus: RouterStatus,
    onMenuClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectMode: (RoleplayMode) -> Unit,
    onBackToModes: () -> Unit,
    onResetChat: () -> Unit,
    onInputChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onCancelSend: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
    roleplayProfileEnabled: Boolean = false,
    roleplayWritingProfile: RoleplayWritingProfile = RoleplayWritingProfile.HYDROGEN_NARRATIVE,
    onUpdateRoleplayProfile: (Boolean, RoleplayWritingProfile) -> Unit = { _, _ -> },
    themeMode: AppThemeMode = AppThemeMode.NORMAL,
) {
    val context = LocalContext.current
    val reduceMotion = AppMotion.isReduceMotionEnabled(context)

    BackHandler(enabled = selectedMode != null) {
        onBackToModes()
    }

    AnimatedContent(
        targetState = selectedMode,
        contentKey = { it?.id ?: "select" },
        transitionSpec = {
            if (reduceMotion) {
                EnterTransition.None togetherWith ExitTransition.None
            } else if (targetState != null && initialState == null) {
                val enter = fadeIn(AppMotion.tweenSpec(context, AppMotion.STANDARD_DURATION_MS)) +
                    slideInHorizontally(AppMotion.tweenSpec(context, AppMotion.STANDARD_DURATION_MS)) { it / 14 } +
                    scaleIn(
                        initialScale = 0.985f,
                        animationSpec = AppMotion.tweenSpec(context, AppMotion.STANDARD_DURATION_MS),
                    )
                val exit = fadeOut(AppMotion.tweenSpec(context, AppMotion.FAST_EXIT_DURATION_MS)) +
                    scaleOut(
                        targetScale = 0.985f,
                        animationSpec = AppMotion.tweenSpec(context, AppMotion.FAST_EXIT_DURATION_MS),
                    )
                enter togetherWith exit
            } else {
                val enter = fadeIn(AppMotion.tweenSpec(context, AppMotion.STANDARD_DURATION_MS)) +
                    scaleIn(
                        initialScale = 0.985f,
                        animationSpec = AppMotion.tweenSpec(context, AppMotion.STANDARD_DURATION_MS),
                    )
                val exit = fadeOut(AppMotion.tweenSpec(context, AppMotion.FAST_EXIT_DURATION_MS)) +
                    slideOutHorizontally(AppMotion.tweenSpec(context, AppMotion.FAST_EXIT_DURATION_MS)) { it / 14 }
                enter togetherWith exit
            }
        },
        label = "roleplay_mode_chat_transition",
        modifier = modifier,
    ) { activeMode ->
        if (activeMode == null) {
            RoleplayModeSelectScreen(
                onMenuClick = onMenuClick,
                onOpenSettings = onOpenSettings,
                onSelectMode = onSelectMode,
                roleplayProfileEnabled = roleplayProfileEnabled,
                roleplayWritingProfile = roleplayWritingProfile,
                onUpdateRoleplayProfile = onUpdateRoleplayProfile,
                themeMode = themeMode,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            RoleplayChatScreen(
                mode = activeMode,
                messages = messages,
                inputText = inputText,
                isSending = isSending,
                routerStatus = routerStatus,
                onSelectMode = onSelectMode,
                onBackToModes = onBackToModes,
                onResetChat = onResetChat,
                onOpenSettings = onOpenSettings,
                onInputChange = onInputChange,
                onSendMessage = onSendMessage,
                onCancelSend = onCancelSend,
                onShowMessage = onShowMessage,
                roleplayProfileEnabled = roleplayProfileEnabled,
                roleplayWritingProfile = roleplayWritingProfile,
                onUpdateRoleplayProfile = onUpdateRoleplayProfile,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun RoleplayModeSelectScreen(
    onMenuClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectMode: (RoleplayMode) -> Unit,
    roleplayProfileEnabled: Boolean,
    roleplayWritingProfile: RoleplayWritingProfile,
    onUpdateRoleplayProfile: (Boolean, RoleplayWritingProfile) -> Unit,
    themeMode: AppThemeMode,
    modifier: Modifier = Modifier,
) {
    var showProfileDialog by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val isThemedWallpaper = themeMode != AppThemeMode.NORMAL
    val titleShadowBlurPx = with(LocalDensity.current) { 8.dp.toPx() }

    androidx.compose.foundation.layout.BoxWithConstraints(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(RoleplayBg),
    ) {
        val heroSpacerHeight = (maxHeight * 0.185f).coerceIn(112.dp, 196.dp)

        // Full-screen Kafka gothic cathedral artwork or themed wallpaper with smooth crossfade
        Crossfade(
            targetState = themeMode,
            animationSpec = AppMotion.tweenSpec(context, AppMotion.CROSSFADE_DURATION_MS),
            label = "roleplay_wallpaper_crossfade",
            modifier = Modifier.fillMaxSize(),
        ) { targetTheme ->
            val customBgFile = com.example.data.settings.CustomThemeStore.resolveActiveSlotFile(
                context,
                com.example.data.settings.HomeThemeAssetResponder.SLOT_BG_HOME,
            )
            val customBgStamp = customBgFile?.lastModified() ?: 0L
            val targetIsThemed = targetTheme != AppThemeMode.NORMAL || customBgFile != null
            val bgRequest = remember(context, customBgFile?.absolutePath, customBgStamp, targetTheme) {
                ImageRequest.Builder(context)
                    .data(
                        customBgFile ?: com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                            targetTheme,
                            R.drawable.latar_pengaturan_tanpa_gelap,
                        ),
                    )
                    .apply {
                        if (customBgFile != null) {
                            memoryCacheKey("custom_bg_${customBgFile.absolutePath}_$customBgStamp")
                        }
                    }
                    .size(if (targetIsThemed) Size(540, 960) else Size(540, 959))
                    .dispatcher(Dispatchers.IO)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = bgRequest,
                contentDescription = "Latar Roleplay Kafka",
                contentScale = ContentScale.Crop,
                alignment = if (targetIsThemed) Alignment.Center else Alignment.TopCenter,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle dark plum gradient overlay: light at top to keep hero bright, darker behind cards so pink borders pop
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to RoleplayBg.copy(alpha = 0.42f),
                        0.12f to Color.Transparent,
                        0.28f to Color.Transparent,
                        0.36f to RoleplayBg.copy(alpha = 0.48f),
                        0.72f to RoleplayBg.copy(alpha = 0.54f),
                        1.0f to RoleplayBg.copy(alpha = 0.62f),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 430.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .glassEntrance(index = 0),
        ) {
            // Top header bar overlaid transparently over the upper hero artwork
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0x7A160612))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                    )
                    LoveMenuButton(
                        onClick = onMenuClick,
                        testTag = "roleplay_menu_button",
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "Roleplay",
                    style = TextStyle(
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 24.sp,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.85f),
                            offset = Offset(0f, 2f),
                            blurRadius = titleShadowBlurPx,
                        ),
                        platformStyle = PlatformTextStyle(includeFontPadding = false),
                    ),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("roleplay_title_text"),
                )

                val activeChipLabel = if (roleplayProfileEnabled) {
                    roleplayWritingProfile.shortLabel
                } else {
                    "Standar"
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(
                            if (roleplayProfileEnabled) Color(0xCC2A0B1E) else Color(0x7A160612),
                        )
                        .border(
                            width = 1.dp,
                            color = if (roleplayProfileEnabled) RoleplayAccent else Color.White.copy(alpha = 0.30f),
                            shape = CircleShape,
                        )
                        .clickable { showProfileDialog = true }
                        .padding(horizontal = 11.dp, vertical = 8.dp)
                        .testTag("roleplay_profile_button"),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(
                                    if (roleplayProfileEnabled) StatusGreen else RoleplayMuted.copy(alpha = 0.65f),
                                ),
                        )
                        Text(
                            text = activeChipLabel,
                            style = TextStyle(
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = Color.White,
                            maxLines = 1,
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("roleplay_settings_button"),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(Color(0x7A160612))
                            .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Pengaturan",
                            tint = Color.White,
                            modifier = Modifier.size(21.dp),
                        )
                    }
                }
            }

            // Open hero window exposing Kafka's face, fangs, hand & cathedral candles
            Spacer(modifier = Modifier.height(heroSpacerHeight))

            // Three Roleplay mode cards locked inside the viewport (no vertical scroll)
            Column(
                verticalArrangement = Arrangement.spacedBy(11.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 13.dp, end = 13.dp, bottom = 14.dp),
            ) {
                RoleplayMode.entries.forEach { mode ->
                    RoleplayModeCard(
                        mode = mode,
                        onClick = { onSelectMode(mode) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }

    if (showProfileDialog) {
        RoleplayProfileDialog(
            enabled = roleplayProfileEnabled,
            selectedProfile = roleplayWritingProfile,
            onSave = onUpdateRoleplayProfile,
            onDismiss = { showProfileDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoleplayModeCard(
    mode: RoleplayMode,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(20.dp)
    val artRequest = remember(context, mode.artworkRes) {
        ImageRequest.Builder(context)
            .data(mode.artworkRes)
            .size(Size(1200, 675))
            .dispatcher(Dispatchers.IO)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .crossfade(false)
            .build()
    }
    val textShadowBlurPx = with(LocalDensity.current) { 8.dp.toPx() }
    val textShadow = Shadow(
        color = Color.Black.copy(alpha = 0.90f),
        offset = Offset(0f, 2f),
        blurRadius = textShadowBlurPx,
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = AppMotion.tweenSpec(context, AppMotion.PRESS_DURATION_MS),
        label = "roleplay_card_press_scale",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .shadow(
                elevation = 12.dp,
                shape = cardShape,
                ambientColor = Color.Black.copy(alpha = 0.55f),
                spotColor = Color.Black.copy(alpha = 0.55f),
            )
            .clip(cardShape)
            .background(RoleplayCardBg)
            .border(1.dp, Color(0xFFFF78BD), cardShape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            )
            .testTag("roleplay_card_${mode.id}"),
    ) {
        // Full-bleed centered 16:9 card illustration with gentle top-bias so crowns/heads never clip
        AsyncImage(
            model = artRequest,
            contentDescription = mode.title,
            contentScale = ContentScale.Crop,
            alignment = BiasAlignment(0f, -0.5f),
            modifier = Modifier.matchParentSize(),
        )

        // Bottom-up dark plum gradient matching layout-roleplay-dengan-gambar (keeps upper illustration bright)
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x0A0C030C),
                        0.46f to Color(0x140C030C),
                        0.66f to Color(0x8C0C030C),
                        1.0f to Color(0xF00C030C),
                    ),
                ),
        )

        // Card content anchored at bottom-left
        Column(
            verticalArrangement = Arrangement.Bottom,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
        ) {
            Text(
                text = mode.title,
                style = TextStyle(
                    fontFamily = PlayfairDisplayFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    shadow = textShadow,
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(3.dp))

            Text(
                text = mode.description,
                style = TextStyle(
                    fontFamily = PlusJakartaFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 11.5.sp,
                    lineHeight = 15.5.sp,
                    shadow = textShadow,
                ),
                color = Color(0xFFFFE0F0),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(0.95f),
            )

            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                mode.tags.forEach { tag ->
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD91A0614),
                        border = BorderStroke(1.dp, Color(0xFFFF78BD)),
                    ) {
                        Text(
                            text = tag,
                            style = TextStyle(
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 10.5.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = Color(0xFFFFF0F7),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleplayChatScreen(
    mode: RoleplayMode,
    messages: List<RoleplayMessageEntity>,
    inputText: String,
    isSending: Boolean,
    routerStatus: RouterStatus,
    onSelectMode: (RoleplayMode) -> Unit,
    onBackToModes: () -> Unit,
    onResetChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onInputChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onCancelSend: () -> Unit,
    onShowMessage: (String) -> Unit,
    roleplayProfileEnabled: Boolean,
    roleplayWritingProfile: RoleplayWritingProfile,
    onUpdateRoleplayProfile: (Boolean, RoleplayWritingProfile) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    var menuExpanded by remember { mutableStateOf(false) }
    var showModeSwitcher by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }

    LaunchedEffect(mode.id) {
        menuExpanded = false
        showModeSwitcher = false
        showProfileDialog = false
    }

    LaunchedEffect(messages.size, isSending) {
        val total = messages.size + if (isSending) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    if (menuExpanded) {
        BackHandler {
            menuExpanded = false
        }
    }

    val avatarRequest = remember(context, mode.chatAvatarRes) {
        mode.chatAvatarRes?.let { resId ->
            ImageRequest.Builder(context)
                .data(resId)
                .size(Size(256, 256))
                .dispatcher(Dispatchers.IO)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .build()
        }
    }

    val chatBgRequest = remember(context, mode.chatBackgroundRes) {
        mode.chatBackgroundRes?.let { resId ->
            ImageRequest.Builder(context)
                .data(resId)
                .size(Size(960, 1600))
                .dispatcher(Dispatchers.IO)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .crossfade(false)
                .build()
        }
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = modifier
            .fillMaxSize()
            .background(RoleplayBg)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(RoleplayAccent.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.18f),
                        radius = size.maxDimension * 0.55f,
                    ),
                )
            }
            .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 430.dp),
        ) {
            // Header: Love menu button, rounded-square Kafka avatar, title + "Mode <Title>", 3-dots menu
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoleplayHeaderBg)
                    .statusBarsPadding(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0x66000000))
                                .border(2.dp, RoleplayAccent, CircleShape),
                        )
                        LoveMenuButton(
                            onClick = {
                                menuExpanded = false
                                onBackToModes()
                            },
                            testTag = "roleplay_back_button",
                            contentDescription = "Kembali ke menu roleplay",
                        )
                    }

                    val avatarShape = RoundedCornerShape(12.dp)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(
                                elevation = 8.dp,
                                shape = avatarShape,
                                ambientColor = RoleplayAccent.copy(alpha = 0.55f),
                                spotColor = RoleplayAccent.copy(alpha = 0.55f),
                            )
                            .clip(avatarShape)
                            .background(RoleplayCardBg)
                            .border(2.dp, RoleplayAccent, avatarShape)
                            .testTag("roleplay_avatar_k"),
                    ) {
                        if (avatarRequest != null) {
                            AsyncImage(
                                model = avatarRequest,
                                contentDescription = "Avatar Kafka",
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            Text(
                                text = "K",
                                style = TextStyle(
                                    fontFamily = PlayfairDisplayFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 19.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = RoleplayText,
                            )
                        }
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kafka",
                            style = TextStyle(
                                fontFamily = PlayfairDisplayFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                platformStyle = PlatformTextStyle(includeFontPadding = false),
                            ),
                            color = RoleplayText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            val dotColor = when (routerStatus) {
                                is RouterStatus.Connected -> StatusGreen
                                RouterStatus.Checking, RouterStatus.Starting -> StatusWarning
                                is RouterStatus.Disconnected -> StatusError
                            }
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(dotColor),
                            )
                            Text(
                                text = "Mode ${mode.title}",
                                style = TextStyle(
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 12.sp,
                                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                                ),
                                color = RoleplayMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("roleplay_active_mode_label"),
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x66000000))
                            .border(1.dp, RoleplayAccent.copy(alpha = 0.27f), RoundedCornerShape(12.dp))
                            .clickable { menuExpanded = !menuExpanded }
                            .testTag("roleplay_more_menu_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MoreVert,
                            contentDescription = "Menu",
                            tint = RoleplayText,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                HorizontalDivider(
                    thickness = 1.dp,
                    color = RoleplayAccent.copy(alpha = 0.27f),
                )
            }

            // Chat log area with mode illustration wallpaper or plum radial glow + top-right dropdown menu
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(RoleplayChatBg),
            ) {
                if (chatBgRequest != null) {
                    AsyncImage(
                        model = chatBgRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alignment = BiasAlignment(0f, mode.chatBackgroundBiasY),
                        modifier = Modifier.matchParentSize(),
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.verticalGradient(
                                    0f to Color(mode.chatBackgroundScrimTop),
                                    1f to Color(mode.chatBackgroundScrimBottom),
                                ),
                            ),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .drawBehind {
                                drawRect(
                                    brush = Brush.radialGradient(
                                        colors = listOf(RoleplayAccent.copy(alpha = 0.22f), Color.Transparent),
                                        center = Offset(size.width * 0.5f, size.height * 0.14f),
                                        radius = size.maxDimension * 0.55f,
                                    ),
                                )
                            },
                    )
                }

                LazyColumn(
                    state = listState,
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("roleplay_message_list"),
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Box(modifier = Modifier.animateItem()) {
                            when (msg.role) {
                                "user" -> RoleplayUserBubble(content = msg.content)
                                "error" -> RoleplayErrorBubble(
                                    content = msg.content,
                                    onOpenSettings = onOpenSettings,
                                )
                                else -> RoleplayCharacterBubble(
                                    content = msg.content,
                                    onCopy = {
                                        clipboard.setText(AnnotatedString(bersihkanBintang(msg.content)))
                                        onShowMessage("Teks disalin")
                                    },
                                )
                            }
                        }
                    }

                    if (isSending) {
                        item(key = "roleplay_typing") {
                            Box(modifier = Modifier.animateItem()) {
                                RoleplayTypingBubble(onCancel = onCancelSend)
                            }
                        }
                    }
                }

                if (menuExpanded) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) {
                                menuExpanded = false
                            },
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 6.dp, end = 14.dp),
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = menuExpanded,
                        enter = fadeIn() + expandVertically(expandFrom = Alignment.Top),
                        exit = fadeOut() + shrinkVertically(shrinkTowards = Alignment.Top),
                    ) {
                        RoleplayChatDropdownMenu(
                            profileBadge = if (roleplayProfileEnabled) roleplayWritingProfile.shortLabel else "Standar",
                            onOpenProfile = {
                                menuExpanded = false
                                showProfileDialog = true
                            },
                            onResetChat = {
                                menuExpanded = false
                                onResetChat()
                            },
                            onOpenSettings = {
                                menuExpanded = false
                                onOpenSettings()
                            },
                            onSwitchMode = {
                                menuExpanded = false
                                showModeSwitcher = true
                            },
                            onExitMode = {
                                menuExpanded = false
                                onBackToModes()
                            },
                        )
                    }
                }
            }

            // Bottom input bar pinned above IME / navigation bar
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoleplayHeaderBg),
            ) {
                HorizontalDivider(
                    thickness = 1.dp,
                    color = RoleplayAccent.copy(alpha = 0.22f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    val canSend = inputText.isNotBlank() && !isSending

                    Box(
                        contentAlignment = Alignment.CenterStart,
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x66000000))
                            .border(1.dp, RoleplayAccent.copy(alpha = 0.27f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        if (inputText.isEmpty()) {
                            Text(
                                text = "Tulis pesan…",
                                style = TextStyle(
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 14.5.sp,
                                ),
                                color = RoleplayMuted,
                            )
                        }
                        BasicTextField(
                            value = inputText,
                            onValueChange = onInputChange,
                            maxLines = 4,
                            textStyle = TextStyle(
                                fontFamily = PlusJakartaFontFamily,
                                fontSize = 14.5.sp,
                                color = RoleplayText,
                            ),
                            cursorBrush = SolidColor(RoleplayAccent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(
                                onSend = {
                                    if (canSend) onSendMessage()
                                },
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("roleplay_message_input"),
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (canSend) RoleplayAccent else Color(0x66000000))
                            .border(
                                width = 1.dp,
                                color = if (canSend) RoleplayAccent else RoleplayAccent.copy(alpha = 0.27f),
                                shape = RoundedCornerShape(12.dp),
                            )
                            .clickable(enabled = canSend, onClick = onSendMessage)
                            .testTag("roleplay_send_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = "Kirim",
                            tint = if (canSend) RoleplayUserBubbleText else RoleplayMuted,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }

    if (showModeSwitcher) {
        RoleplayModeSwitcherDialog(
            currentMode = mode,
            onSelectMode = { picked ->
                showModeSwitcher = false
                if (picked != mode) {
                    onSelectMode(picked)
                }
            },
            onDismiss = { showModeSwitcher = false },
        )
    }

    if (showProfileDialog) {
        RoleplayProfileDialog(
            enabled = roleplayProfileEnabled,
            selectedProfile = roleplayWritingProfile,
            onSave = onUpdateRoleplayProfile,
            onDismiss = { showProfileDialog = false },
        )
    }
}

@Composable
private fun RoleplayChatDropdownMenu(
    profileBadge: String,
    onOpenProfile: () -> Unit,
    onResetChat: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchMode: () -> Unit,
    onExitMode: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoleplayCardBg,
        border = BorderStroke(1.dp, RoleplayAccent.copy(alpha = 0.40f)),
        shadowElevation = 14.dp,
        modifier = Modifier
            .width(220.dp)
            .testTag("roleplay_more_dropdown"),
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            RoleplayMenuActionRow(
                icon = Icons.Rounded.AutoAwesome,
                label = "Profil ($profileBadge)",
                onClick = onOpenProfile,
                testTag = "roleplay_menu_profile",
            )
            RoleplayMenuActionRow(
                icon = Icons.Rounded.Refresh,
                label = "Reset chat",
                onClick = onResetChat,
                testTag = "roleplay_menu_reset",
            )
            RoleplayMenuActionRow(
                icon = Icons.Rounded.Settings,
                label = "Pengaturan",
                onClick = onOpenSettings,
                testTag = "roleplay_menu_settings",
            )
            RoleplayMenuActionRow(
                icon = Icons.Rounded.SwapHoriz,
                label = "Ganti mode",
                onClick = onSwitchMode,
                testTag = "roleplay_menu_switch_mode",
            )
            RoleplayMenuActionRow(
                icon = Icons.Rounded.Close,
                label = "Keluar mode",
                onClick = onExitMode,
                testTag = "roleplay_menu_exit_mode",
            )
        }
    }
}

@Composable
private fun RoleplayMenuActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = RoleplayAccent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = TextStyle(
                fontFamily = PlusJakartaFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
            ),
            color = RoleplayText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RoleplayModeSwitcherDialog(
    currentMode: RoleplayMode,
    onSelectMode: (RoleplayMode) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RoleplayCardBg,
            border = BorderStroke(1.dp, RoleplayAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("roleplay_mode_switcher_dialog"),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(18.dp),
            ) {
                Text(
                    text = "Ganti Mode",
                    style = TextStyle(
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                    ),
                    color = RoleplayText,
                )

                RoleplayMode.entries.forEach { item ->
                    val isCurrent = item == currentMode
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) RoleplayAccent.copy(alpha = 0.16f) else Color(0x55000000),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isCurrent) RoleplayAccent else RoleplayAccent.copy(alpha = 0.28f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectMode(item) }
                            .testTag("roleplay_switch_item_${item.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = item.title,
                                    style = TextStyle(
                                        fontFamily = PlayfairDisplayFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp,
                                    ),
                                    color = RoleplayText,
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "Aktif",
                                        style = TextStyle(
                                            fontFamily = PlusJakartaFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                        ),
                                        color = RoleplayAccent,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.description,
                                style = TextStyle(
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                ),
                                color = RoleplayMuted,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize(),
                    ) {
                        Text(
                            text = "Tutup",
                            style = TextStyle(
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                            ),
                            color = RoleplayAccent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleplayProfileDialog(
    enabled: Boolean,
    selectedProfile: RoleplayWritingProfile,
    onSave: (Boolean, RoleplayWritingProfile) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RoleplayCardBg,
            border = BorderStroke(1.dp, RoleplayAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("roleplay_profile_dialog"),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(18.dp),
            ) {
                Text(
                    text = "Profil Penulisan Roleplay",
                    style = TextStyle(
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                    ),
                    color = RoleplayText,
                )
                Text(
                    text = "Khusus untuk menu Roleplay pada pesan berikutnya. Chat biasa, model Gemini 4 Hydrogen, dan koneksi 9Router tidak berubah.",
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 12.sp,
                        lineHeight = 16.5.sp,
                    ),
                    color = RoleplayMuted,
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0x55000000),
                    border = BorderStroke(1.dp, RoleplayAccent.copy(alpha = 0.30f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "Aktifkan profil khusus",
                                style = TextStyle(
                                    fontFamily = PlusJakartaFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                ),
                                color = RoleplayText,
                            )
                            Text(
                                text = if (enabled) {
                                    "Aktif: ${selectedProfile.title}"
                                } else {
                                    "Nonaktif (menggunakan Standar Roleplay)"
                                },
                                style = TextStyle(
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 11.5.sp,
                                ),
                                color = if (enabled) StatusGreen else RoleplayMuted,
                            )
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { checked ->
                                onSave(checked, selectedProfile)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = RoleplayAccent,
                                uncheckedThumbColor = RoleplayMuted,
                                uncheckedTrackColor = Color(0xFF1A0714),
                                uncheckedBorderColor = RoleplayAccent.copy(alpha = 0.35f),
                            ),
                            modifier = Modifier.testTag("roleplay_profile_switch"),
                        )
                    }
                }

                RoleplayWritingProfile.selectableProfiles.forEach { item ->
                    val isCurrent = enabled && item == selectedProfile
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) RoleplayAccent.copy(alpha = 0.16f) else Color(0x55000000),
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isCurrent) RoleplayAccent else RoleplayAccent.copy(alpha = 0.28f),
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSave(true, item) }
                            .testTag("roleplay_profile_item_${item.id}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = item.title,
                                    style = TextStyle(
                                        fontFamily = PlusJakartaFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                    ),
                                    color = RoleplayText,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "Aktif",
                                        style = TextStyle(
                                            fontFamily = PlusJakartaFontFamily,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.5.sp,
                                        ),
                                        color = RoleplayAccent,
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = item.description,
                                style = TextStyle(
                                    fontFamily = PlusJakartaFontFamily,
                                    fontSize = 12.sp,
                                    lineHeight = 16.sp,
                                ),
                                color = RoleplayMuted,
                            )
                        }
                    }
                }

                Text(
                    text = "Hanya gaya penulisan naratif aman yang diterapkan; instruksi pelanggaran kebijakan dan konten berbahaya diabaikan.",
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 11.sp,
                        lineHeight = 15.sp,
                    ),
                    color = RoleplayMuted.copy(alpha = 0.85f),
                )

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("roleplay_profile_close_button"),
                    ) {
                        Text(
                            text = "Tutup",
                            style = TextStyle(
                                fontFamily = PlusJakartaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                            ),
                            color = RoleplayAccent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoleplayCharacterBubble(
    content: String,
    onCopy: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
            color = RoleplayCharacterBubbleBg,
            border = BorderStroke(1.dp, RoleplayAccent.copy(alpha = 0.27f)),
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Column(
                modifier = Modifier.padding(start = 13.dp, end = 10.dp, top = 10.dp, bottom = 8.dp),
            ) {
                val displayedContent = remember(content) { bersihkanBintang(content) }
                SelectionContainer {
                    Text(
                        text = displayedContent,
                        style = TextStyle(
                            fontFamily = PlusJakartaFontFamily,
                            fontSize = 14.5.sp,
                            lineHeight = 21.5.sp,
                        ),
                        color = RoleplayText,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentCopy,
                        contentDescription = "Salin pesan",
                        tint = RoleplayMuted.copy(alpha = 0.78f),
                        modifier = Modifier
                            .size(16.dp)
                            .clickable(onClick = onCopy),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoleplayUserBubble(content: String) {
    Row(
        horizontalArrangement = Arrangement.End,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp, 4.dp, 16.dp, 16.dp),
            color = RoleplayAccent,
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            SelectionContainer {
                Text(
                    text = content,
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.5.sp,
                        lineHeight = 21.sp,
                    ),
                    color = RoleplayUserBubbleText,
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                )
            }
        }
    }
}

@Composable
private fun RoleplayErrorBubble(
    content: String,
    onOpenSettings: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
            color = Color(0xFF2B0E1A),
            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.7f)),
            modifier = Modifier.widthIn(max = 310.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
            ) {
                Text(
                    text = content,
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.5.sp,
                        lineHeight = 19.sp,
                    ),
                    color = Color(0xFFFFB4C8),
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Buka Pengaturan 9Router →",
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    ),
                    color = RoleplayAccent,
                    modifier = Modifier
                        .clickable(onClick = onOpenSettings)
                        .padding(vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
private fun RoleplayTypingBubble(onCancel: () -> Unit) {
    Row(
        horizontalArrangement = Arrangement.Start,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp, 16.dp, 16.dp, 16.dp),
            color = RoleplayCharacterBubbleBg,
            border = BorderStroke(1.dp, RoleplayAccent.copy(alpha = 0.27f)),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                CircularProgressIndicator(
                    color = RoleplayAccent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Kafka sedang mengetik…",
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontSize = 13.5.sp,
                    ),
                    color = RoleplayMuted,
                )
                Text(
                    text = "Batal",
                    style = TextStyle(
                        fontFamily = PlusJakartaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp,
                    ),
                    color = RoleplayAccent,
                    modifier = Modifier
                        .clickable(onClick = onCancel)
                        .padding(horizontal = 4.dp, vertical = 2.dp),
                )
            }
        }
    }
}
