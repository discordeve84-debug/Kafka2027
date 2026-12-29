package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import com.example.ui.theme.AppMotion
import com.example.ui.theme.glassEntrance
import kotlinx.coroutines.Dispatchers
import com.example.data.agent.AgentProfile
import com.example.data.chat.ChatAnalysisProfile
import com.example.data.chat.bersihkanBintang
import com.example.data.files.HermesFileCategory
import com.example.data.local.ChatMessageEntity
import com.example.data.local.ChatRepository
import com.example.data.local.ChatSessionEntity
import com.example.data.local.MessageAttachmentBadge
import com.example.data.model.KafkaModelSheet
import com.example.data.personality.PersonalityTrait
import com.example.data.personality.SpeechStyle
import com.example.data.settings.AppThemeMode
import com.example.ui.PendingAttachmentUi
import com.example.ui.RouterStatus
import com.example.ui.components.DarkOutlinedPillButton
import com.example.ui.components.LoveMenuButton
import com.example.ui.components.MagentaPillButton
import com.example.ui.theme.MagentaAccentText
import com.example.ui.theme.MagentaBannerBg
import com.example.ui.theme.MagentaBorder
import com.example.ui.theme.MagentaCard
import com.example.ui.theme.MagentaChipBg
import com.example.ui.theme.MagentaInputBg
import com.example.ui.theme.MagentaOutlineButtonBorder
import com.example.ui.theme.MagentaPrimary
import com.example.ui.theme.MagentaPrimaryBright
import com.example.ui.theme.MagentaPrimaryDeep
import com.example.ui.theme.MagentaText
import com.example.ui.theme.MagentaTextMuted
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusWarning
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val ReplicaChatBg = Color(0xFF12060F)
private val ReplicaHeaderBg = Color(0x4D2A1121)
private val ReplicaHeaderTopBorder = Color(0x45FFFFFF)
private val ReplicaHeaderBottomBorder = Color(0x66FF5FB8)
private val ReplicaAvatarBorder = Color(0xFFFF5FB8)
private val ReplicaWelcomeAvatarBorder = Color(0xFFFF5FB8)
private val ReplicaWelcomeAvatarGlow = Color(0x80FF5FB8)
private val ReplicaIdentitySub = Color(0xFFE3C8D8)
private val ReplicaPillBorder = Color(0x45FFFFFF)
private val ReplicaStatusBg = Color(0x4D2A1121)
private val ReplicaStatusBorder = Color(0x45FFFFFF)
private val ReplicaStatusText = Color(0xFFE3C8D8)
private val ReplicaHistoryIconTint = Color(0xFFFF88CE)
private val ReplicaNewBtnBg = Color(0x4D2A1121)
private val ReplicaNewBtnText = Color(0xFFFDEEF7)
private val ReplicaPlusBadge = Color(0xFFFF5FB8)
private val ReplicaWelcomeTitle = Color(0xFFFDEEF7)
private val ReplicaWelcomeBody = Color(0xFFE3C8D8)
private val ReplicaAssistantBubbleBg = Color(0x522A1121)
private val ReplicaAssistantBubbleBorder = Color(0x45FFFFFF)
private val ReplicaUserBubbleBg = Color(0xFFFF5FB8)
private val ReplicaUserBubbleBorder = Color(0xFFFF9BD4)
private val ReplicaUserBubbleText = Color(0xFF1A0410)
private val ReplicaToolChipBg = Color(0x942A1121)
private val ReplicaToolChipBorder = Color(0x2EFFFFFF)
private val ReplicaToolChipText = Color(0xFFFDEEF7)
private val ReplicaToolChipActiveBg = Color(0xFFFF5FB8)
private val ReplicaToolChipActiveBorder = Color(0xFFFF5FB8)
private val ReplicaFileBtnBg = Color(0x942A1121)
private val ReplicaFileBtnBorder = Color(0x2EFFFFFF)
private val ReplicaInputShellBg = Color(0x942A1121)
private val ReplicaInputShellBorder = Color(0x2EFFFFFF)
private val ReplicaPlaceholderText = Color(0xFFD9BCCD)
private val ReplicaSendDisabledBg = Color(0xFF6B3252)
private val ReplicaSendDisabledText = Color(0xFFD9BCCD)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    modelName: String,
    kafkaExpressionId: String,
    personalityTrait: PersonalityTrait,
    speechStyle: SpeechStyle,
    routerStatus: RouterStatus,
    messages: List<ChatMessageEntity>,
    sessions: List<ChatSessionEntity>,
    activeSessionId: Long,
    inputText: String,
    pendingAttachments: List<PendingAttachmentUi>,
    isSending: Boolean,
    sendingStatusText: String,
    isWebSearchEnabled: Boolean,
    activeAgentDocumentId: String?,
    activeAgentName: String?,
    agents: List<AgentProfile>,
    agentsLoading: Boolean,
    agentsError: String?,
    agentsEmptyReason: String?,
    agentsSkippedTooLarge: List<String>,
    agentSearchQuery: String,
    hasHermesFolderConfigured: Boolean,
    isPreparingFile: Boolean,
    isDailyLimitExhausted: Boolean,
    onCheckStatus: () -> Unit,
    onMenuClick: () -> Unit,
    onOpenPersonality: () -> Unit,
    onNewChat: () -> Unit,
    onSelectSession: (Long) -> Unit,
    onDeleteSession: (Long) -> Unit,
    onInputChange: (String) -> Unit,
    onToggleWebSearch: () -> Unit,
    onOpenAgentPicker: () -> Unit,
    onAgentSearchChange: (String) -> Unit,
    onReloadAgents: () -> Unit,
    onSelectAgent: (AgentProfile?) -> Unit,
    onPickHermesFolder: () -> Unit,
    onOpenFilePicker: () -> Unit,
    onRemoveAttachment: (String) -> Unit,
    onSend: () -> Unit,
    onCancelSend: () -> Unit,
    onOpenSourceUrl: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    chatAnalysisProfile: ChatAnalysisProfile = ChatAnalysisProfile.HYDROGEN_ANALYTICAL,
    onToggleChatAnalysisProfile: () -> Unit = {},
    themeMode: AppThemeMode = AppThemeMode.NORMAL,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    var showHistorySheet by remember { mutableStateOf(false) }
    var showAgentSheet by remember { mutableStateOf(false) }
    var showLimitConfirmDialog by remember { mutableStateOf(false) }
    val avatarRes = KafkaModelSheet.expressionDrawable(kafkaExpressionId)
    val isThemedWallpaper = themeMode != AppThemeMode.NORMAL

    LaunchedEffect(messages.size, isSending) {
        val total = messages.size + if (isSending) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ReplicaChatBg),
    ) {
        // Edge-to-edge wallpaper cached off main thread with smooth Crossfade on theme switch
        Crossfade(
            targetState = themeMode,
            animationSpec = AppMotion.tweenSpec(context, AppMotion.CROSSFADE_DURATION_MS),
            label = "chat_wallpaper_crossfade",
        ) { activeMode ->
            val customBgFile = com.example.data.settings.CustomThemeStore.resolveActiveSlotFile(
                context,
                com.example.data.settings.HomeThemeAssetResponder.SLOT_BG_HOME,
            )
            val customBgStamp = customBgFile?.lastModified() ?: 0L
            val themed = activeMode != AppThemeMode.NORMAL || customBgFile != null
            val bgRes = com.example.data.settings.ThemeStorage.wallpaperOrDefault(
                activeMode,
                R.drawable.latar_halaman,
            )
            val bgRequest = remember(context, customBgFile?.absolutePath, customBgStamp, bgRes, themed) {
                ImageRequest.Builder(context)
                    .data(customBgFile ?: bgRes)
                    .apply {
                        if (customBgFile != null) {
                            memoryCacheKey("custom_bg_${customBgFile.absolutePath}_$customBgStamp")
                        }
                    }
                    .size(if (themed) Size(540, 960) else Size(540, 1200))
                    .dispatcher(Dispatchers.IO)
                    .memoryCachePolicy(CachePolicy.ENABLED)
                    .crossfade(false)
                    .build()
            }
            AsyncImage(
                model = bgRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = if (themed) Alignment.Center else BiasAlignment(horizontalBias = 0f, verticalBias = -0.24f),
                modifier = Modifier.fillMaxSize(),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isThemedWallpaper) {
                        Brush.verticalGradient(
                            0.00f to Color(0x3D0C030D), // rgba(12,3,13,.24)
                            0.55f to Color(0x7A0C030D), // rgba(12,3,13,.48)
                            1.00f to Color(0xAD08020A), // rgba(8,2,10,.68)
                        )
                    } else {
                        Brush.verticalGradient(
                            0.00f to Color(0x610C030D), // rgba(12,3,13,.38)
                            0.48f to Color(0x730C030D), // rgba(12,3,13,.45)
                            1.00f to Color(0xAD08020A), // rgba(8,2,10,.68)
                        )
                    },
                )
                .then(
                    if (isThemedWallpaper) Modifier else Modifier.background(Color(0x2108020A)),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .glassEntrance(index = 0),
        ) {
            // Unified Replica Top Header: Menu heart, Kafka + active personality, Status pill, History, + Baru
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(elevation = 14.dp, ambientColor = Color(0x88000000), spotColor = Color(0x88000000))
                    .background(ReplicaHeaderBg)
                    .drawBehind {
                        drawLine(
                            color = ReplicaHeaderTopBorder,
                            start = Offset(0f, 0f),
                            end = Offset(size.width, 0f),
                            strokeWidth = 1.dp.toPx(),
                        )
                        drawLine(
                            color = ReplicaHeaderBottomBorder,
                            start = Offset(0f, size.height),
                            end = Offset(size.width, size.height),
                            strokeWidth = 1.dp.toPx(),
                        )
                    }
                    .statusBarsPadding(),
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .align(Alignment.Center),
                ) {
                    val isCompactHeader = maxWidth < 360.dp
                    val isUltraCompactHeader = maxWidth < 330.dp

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isCompactHeader) 4.dp else 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .padding(horizontal = if (isCompactHeader) 6.dp else 10.dp),
                    ) {
                        LoveMenuButton(
                            onClick = onMenuClick,
                            testTag = "chat_menu_button",
                        )

                        // Identity: "Kafka" + selected personality (clickable to open Personality screen)
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenPersonality)
                                .padding(horizontal = 4.dp, vertical = 4.dp)
                                .testTag("chat_personality_button"),
                        ) {
                            Text(
                                text = KafkaModelSheet.CHARACTER_NAME,
                                style = TextStyle(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isCompactHeader) 15.sp else 16.sp,
                                ),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = personalityTrait.displayName,
                                style = TextStyle(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = if (isCompactHeader) 11.sp else 12.sp,
                                ),
                                color = ReplicaIdentitySub,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("chat_active_personality_label"),
                            )
                        }

                        // Status pill ("Terputus" / "Aktif" / etc.)
                        ReplicaHeaderStatusPill(
                            status = routerStatus,
                            iconOnly = isUltraCompactHeader,
                            onClick = onCheckStatus,
                            testTag = "chat_status_indicator",
                        )

                        // History button
                        IconButton(
                            onClick = { showHistorySheet = true },
                            modifier = Modifier.testTag("chat_history_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = "Riwayat chat",
                                tint = ReplicaHistoryIconTint,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        // "+ Baru" button
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(22.dp))
                                .clickable(onClick = onNewChat)
                                .testTag("chat_new_button"),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = ReplicaNewBtnBg,
                                border = BorderStroke(1.dp, ReplicaPillBorder),
                                modifier = Modifier.height(38.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = if (isCompactHeader) 8.dp else 10.dp),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .shadow(
                                                elevation = 8.dp,
                                                shape = CircleShape,
                                                ambientColor = ReplicaPlusBadge,
                                                spotColor = ReplicaPlusBadge,
                                            )
                                            .clip(CircleShape)
                                            .background(ReplicaPlusBadge),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Add,
                                            contentDescription = if (isUltraCompactHeader) "Chat baru" else null,
                                            tint = Color.White,
                                            modifier = Modifier.size(15.dp),
                                        )
                                    }
                                    if (!isUltraCompactHeader) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Baru",
                                            fontSize = if (isCompactHeader) 11.sp else 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = ReplicaNewBtnText,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Messages List or Empty Welcome State
            Box(
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxWidth()
                    .weight(1f)
                    .align(Alignment.CenterHorizontally),
            ) {
                if (messages.isEmpty() && !isSending) {
                    val welcomeShadowBlurPx = with(LocalDensity.current) { 8.dp.toPx() }
                    val welcomeShadowOffsetPx = with(LocalDensity.current) { 2.dp.toPx() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .offset(y = (-12).dp)
                            .padding(horizontal = 24.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(86.dp)
                                .drawBehind {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(ReplicaWelcomeAvatarGlow, Color.Transparent),
                                        ),
                                        radius = size.minDimension * 0.65f,
                                    )
                                },
                        ) {
                            Image(
                                painter = painterResource(id = avatarRes),
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(CircleShape)
                                    .border(3.dp, ReplicaWelcomeAvatarBorder, CircleShape),
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = "Mulai percakapan baru",
                            style = TextStyle(
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Medium,
                                shadow = Shadow(
                                    color = Color(0xFF160313),
                                    offset = Offset(0f, welcomeShadowOffsetPx),
                                    blurRadius = welcomeShadowBlurPx,
                                ),
                            ),
                            color = ReplicaWelcomeTitle,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Ketik pesan di bawah atau lampirkan file dari Folder Hermes untuk dianalisis.",
                            style = TextStyle(
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                shadow = Shadow(
                                    color = Color(0xFF160313),
                                    offset = Offset(0f, welcomeShadowOffsetPx),
                                    blurRadius = welcomeShadowBlurPx,
                                ),
                            ),
                            color = ReplicaWelcomeBody,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 310.dp),
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(messages, key = { it.id }) { msg ->
                            Box(modifier = Modifier.animateItem()) {
                                when (msg.role) {
                                    "user" -> UserChatBubble(message = msg)
                                    "error" -> ErrorChatBubble(
                                        message = msg,
                                        avatarRes = avatarRes,
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(msg.content))
                                            onShowMessage("Pesan error disalin")
                                        },
                                    )
                                    else -> AssistantChatBubble(
                                        message = msg,
                                        avatarRes = avatarRes,
                                        onOpenSourceUrl = onOpenSourceUrl,
                                        onCopy = {
                                            clipboard.setText(AnnotatedString(bersihkanBintang(msg.content)))
                                            onShowMessage("Teks disalin")
                                        },
                                    )
                                }
                            }
                        }

                        if (isSending) {
                            item(key = "loading_indicator") {
                                Box(modifier = Modifier.animateItem()) {
                                    AssistantLoadingBubble(
                                        avatarRes = avatarRes,
                                        statusText = sendingStatusText,
                                        onCancel = onCancelSend,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Composer with Replica fade scrim extending cleanly into navigation bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            0.00f to Color.Transparent,
                            0.22f to Color(0x9E08020A), // rgba(8,2,10,.62)
                            1.00f to Color(0xD108020A), // rgba(8,2,10,.82)
                        ),
                    )
                    .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars)),
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = 720.dp)
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 12.dp),
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, bottom = 10.dp),
                    ) {
                        item(key = "web_search_chip") {
                            WebSearchToggleChip(
                                enabled = isWebSearchEnabled,
                                onClick = onToggleWebSearch,
                            )
                        }

                        item(key = "agent_chip") {
                            AgentSelectorChip(
                                activeAgentName = activeAgentName,
                                onClick = {
                                    onOpenAgentPicker()
                                    showAgentSheet = true
                                },
                            )
                        }

                        item(key = "chat_analysis_chip") {
                            ChatAnalysisProfileChip(
                                profile = chatAnalysisProfile,
                                onClick = onToggleChatAnalysisProfile,
                            )
                        }

                        if (isPreparingFile) {
                            item(key = "preparing_file_chip") {
                                Surface(
                                    shape = CircleShape,
                                    color = ReplicaToolChipBg,
                                    border = BorderStroke(1.dp, ReplicaToolChipBorder),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            color = MagentaAccentText,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Memproses file…",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ReplicaToolChipText,
                                        )
                                    }
                                }
                            }
                        }

                        items(pendingAttachments, key = { it.file.documentId }) { att ->
                            PendingAttachmentChip(
                                item = att,
                                onRemove = { onRemoveAttachment(att.file.documentId) },
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // + File button matching replica (.file-btn)
                        Surface(
                            shape = RoundedCornerShape(26.dp),
                            color = ReplicaFileBtnBg,
                            border = BorderStroke(1.dp, ReplicaFileBtnBorder),
                            modifier = Modifier
                                .height(50.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .clickable(onClick = onOpenFilePicker)
                                .testTag("chat_add_file_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = null,
                                    tint = ReplicaWelcomeTitle,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "File",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = ReplicaWelcomeTitle,
                                )
                            }
                        }

                        // Input shell (.input-shell + #prompt + .send)
                        val canSend = (inputText.isNotBlank() || pendingAttachments.isNotEmpty()) && !isSending
                        val sendBrush = if (canSend) {
                            Brush.verticalGradient(
                                listOf(Color(0xFFFF6CC5), Color(0xFFED55B0), Color(0xFFB8127A)),
                            )
                        } else {
                            Brush.horizontalGradient(listOf(ReplicaSendDisabledBg, ReplicaSendDisabledBg))
                        }

                        Surface(
                            shape = RoundedCornerShape(29.dp),
                            color = ReplicaInputShellBg,
                            border = BorderStroke(1.dp, ReplicaInputShellBorder),
                            shadowElevation = 6.dp,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 54.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.CenterStart,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(vertical = 8.dp),
                                ) {
                                    if (inputText.isEmpty()) {
                                        Text(
                                            text = "Tulis pesan...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ReplicaPlaceholderText,
                                        )
                                    }
                                    BasicTextField(
                                        value = inputText,
                                        onValueChange = onInputChange,
                                        maxLines = 4,
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ReplicaWelcomeTitle),
                                        cursorBrush = SolidColor(MagentaPrimaryBright),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("chat_message_input"),
                                    )
                                }

                                Spacer(modifier = Modifier.width(8.dp))

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .defaultMinSize(minWidth = 76.dp)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(23.dp))
                                        .background(sendBrush)
                                        .clickable(enabled = canSend) {
                                            if (isDailyLimitExhausted) {
                                                showLimitConfirmDialog = true
                                            } else {
                                                onSend()
                                            }
                                        }
                                        .testTag("chat_send_button"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier.padding(horizontal = 13.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.Send,
                                            contentDescription = "Kirim pesan",
                                            tint = if (canSend) Color.White else ReplicaSendDisabledText,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Kirim",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (canSend) Color.White else ReplicaSendDisabledText,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showLimitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLimitConfirmDialog = false },
            containerColor = MagentaCard,
            titleContentColor = MagentaText,
            textContentColor = MagentaText,
            title = {
                Text(
                    text = "Limit Harian Habis",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            },
            text = {
                Text(
                    text = "Limit harian habis. Tetap kirim?",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLimitConfirmDialog = false
                        onSend()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MagentaPrimaryBright),
                    modifier = Modifier.testTag("chat_limit_confirm_send"),
                ) {
                    Text("Tetap kirim")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLimitConfirmDialog = false },
                    colors = ButtonDefaults.textButtonColors(contentColor = MagentaTextMuted),
                    modifier = Modifier.testTag("chat_limit_cancel_send"),
                ) {
                    Text("Batal")
                }
            },
        )
    }

    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = MagentaCard,
            contentColor = MagentaText,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Riwayat Chat Lokal",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (sessions.isEmpty()) {
                    Text(
                        text = "Belum ada riwayat chat.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                } else {
                    val formatter = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()) }
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        items(sessions, key = { it.id }) { session ->
                            val isCurrent = session.id == activeSessionId
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isCurrent) MagentaBannerBg.copy(alpha = 0.5f) else MagentaInputBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isCurrent) MagentaPrimary else MagentaBorder,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        onSelectSession(session.id)
                                        showHistorySheet = false
                                    },
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = "${session.modelName} • ${formatter.format(Date(session.updatedAt))}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MagentaTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSession(session.id) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.Delete,
                                            contentDescription = "Hapus riwayat",
                                            tint = MagentaTextMuted,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAgentSheet) {
        AgentPickerBottomSheet(
            agents = agents,
            activeAgentDocumentId = activeAgentDocumentId,
            searchQuery = agentSearchQuery,
            isLoading = agentsLoading,
            errorMessage = agentsError,
            emptyReason = agentsEmptyReason,
            skippedTooLargeNames = agentsSkippedTooLarge,
            hasFolderConfigured = hasHermesFolderConfigured,
            onSearchChange = onAgentSearchChange,
            onReload = onReloadAgents,
            onSelectAgent = { selected ->
                onSelectAgent(selected)
                showAgentSheet = false
            },
            onPickFolderClick = {
                showAgentSheet = false
                onPickHermesFolder()
            },
            onDismiss = { showAgentSheet = false },
        )
    }
}

@Composable
private fun ReplicaHeaderStatusPill(
    status: RouterStatus,
    iconOnly: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val dotColor = when (status) {
        is RouterStatus.Connected -> StatusGreen
        is RouterStatus.Starting -> StatusWarning
        RouterStatus.Checking -> Color(0xFFFF4C9F)
        is RouterStatus.Disconnected -> Color(0xFFFF4C9F)
    }
    val label = when (status) {
        is RouterStatus.Connected -> "Aktif"
        is RouterStatus.Starting -> "Menyalakan"
        RouterStatus.Checking -> "Cek…"
        is RouterStatus.Disconnected -> "Terputus"
    }
    val borderColor = when (status) {
        is RouterStatus.Connected -> StatusGreen.copy(alpha = 0.50f)
        is RouterStatus.Starting -> StatusWarning.copy(alpha = 0.50f)
        else -> ReplicaStatusBorder
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ReplicaStatusBg,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.height(32.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.padding(horizontal = if (iconOnly) 8.dp else 9.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            ambientColor = dotColor,
                            spotColor = dotColor,
                        )
                        .clip(CircleShape)
                        .background(dotColor),
                )
                if (!iconOnly) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        color = if (status is RouterStatus.Connected) dotColor else ReplicaStatusText,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun UserChatBubble(message: ChatMessageEntity) {
    val badges = remember(message.attachmentsJson) {
        ChatRepository.decodeAttachments(message.attachmentsJson)
    }

    Row(
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.weight(1f, fill = false),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ReplicaUserBubbleBg,
                border = BorderStroke(1.dp, ReplicaUserBubbleBorder),
                shadowElevation = 4.dp,
                modifier = Modifier.widthIn(max = 290.dp),
            ) {
                SelectionContainer {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        color = ReplicaUserBubbleText,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                    )
                }
            }
            if (badges.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                badges.forEach { badge ->
                    AttachmentBadgePill(badge = badge)
                }
            }
        }
    }
}

@Composable
private fun AssistantChatBubble(
    message: ChatMessageEntity,
    avatarRes: Int,
    onOpenSourceUrl: (String) -> Unit,
    onCopy: () -> Unit,
) {
    val webSources = remember(message.attachmentsJson) {
        ChatRepository.decodeAttachments(message.attachmentsJson)
            .filter { it.type == ChatRepository.TYPE_WEB_SOURCE && !it.note.isNullOrBlank() }
    }

    Row(
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Image(
            painter = painterResource(id = avatarRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .border(1.dp, ReplicaAvatarBorder, CircleShape),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = ReplicaAssistantBubbleBg,
            border = BorderStroke(1.dp, ReplicaAssistantBubbleBorder),
            shadowElevation = 4.dp,
            modifier = Modifier.widthIn(max = 296.dp),
        ) {
            Column(modifier = Modifier.padding(start = 13.dp, end = 13.dp, top = 10.dp, bottom = 6.dp)) {
                val displayedContent = remember(message.content) { bersihkanBintang(message.content) }
                SelectionContainer {
                    Text(
                        text = displayedContent,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                        ),
                        color = ReplicaWelcomeTitle,
                    )
                }
                if (webSources.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Sumber web:",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MagentaAccentText,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        webSources.forEachIndexed { idx, source ->
                            val url = source.note.orEmpty()
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MagentaInputBg.copy(alpha = 0.92f),
                                border = BorderStroke(1.dp, MagentaBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenSourceUrl(url) }
                                    .testTag("chat_web_source_${idx + 1}"),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                ) {
                                    Text(
                                        text = "[${idx + 1}]",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MagentaPrimaryBright,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = source.name.ifBlank { url },
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                                            color = MagentaText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MagentaTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.OpenInNew,
                                        contentDescription = "Buka sumber di Chrome",
                                        tint = MagentaAccentText,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                        }
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = onCopy,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.height(30.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin jawaban",
                            tint = MagentaAccentText,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Salin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MagentaAccentText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorChatBubble(
    message: ChatMessageEntity,
    avatarRes: Int,
    onCopy: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Image(
            painter = painterResource(id = avatarRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .border(1.dp, StatusError, CircleShape),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF331422),
            border = BorderStroke(1.dp, StatusError.copy(alpha = 0.7f)),
            modifier = Modifier.widthIn(max = 280.dp),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = "Error dari server",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = StatusError,
                )
                Spacer(modifier = Modifier.height(4.dp))
                SelectionContainer {
                    Text(
                        text = message.content,
                        style = MaterialTheme.typography.bodySmall,
                        color = MagentaText,
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = onCopy,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                        modifier = Modifier.height(28.dp),
                    ) {
                        Text(
                            text = "Salin",
                            style = MaterialTheme.typography.labelSmall,
                            color = MagentaAccentText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AssistantLoadingBubble(
    avatarRes: Int,
    statusText: String,
    onCancel: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Image(
            painter = painterResource(id = avatarRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .border(1.dp, MagentaPrimaryBright, CircleShape),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MagentaCard,
            border = BorderStroke(1.dp, MagentaBorder),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            ) {
                CircularProgressIndicator(
                    color = MagentaPrimaryBright,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = statusText.ifBlank { "Menunggu jawaban…" },
                    style = MaterialTheme.typography.bodySmall,
                    color = MagentaText,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = CircleShape,
                    color = MagentaInputBg,
                    border = BorderStroke(1.dp, MagentaOutlineButtonBorder),
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onCancel)
                        .testTag("chat_cancel_button"),
                ) {
                    Text(
                        text = "Batal",
                        style = MaterialTheme.typography.labelMedium,
                        color = MagentaAccentText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun WebSearchToggleChip(
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("chat_web_toggle_chip"),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (enabled) ReplicaToolChipActiveBg else ReplicaToolChipBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (enabled) ReplicaToolChipActiveBorder else ReplicaToolChipBorder,
            ),
            modifier = Modifier.height(34.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Language,
                    contentDescription = if (enabled) "Pencarian Web aktif" else "Pencarian Web nonaktif",
                    tint = if (enabled) Color.White else ReplicaToolChipText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = "Web",
                    fontSize = 12.sp,
                    fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (enabled) Color.White else ReplicaToolChipText,
                )
                if (enabled) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ReplicaWelcomeAvatarBorder),
                    )
                }
            }
        }
    }
}

@Composable
private fun AgentSelectorChip(
    activeAgentName: String?,
    onClick: () -> Unit,
) {
    val hasActiveAgent = !activeAgentName.isNullOrBlank()
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("chat_agent_chip"),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (hasActiveAgent) ReplicaToolChipActiveBg else ReplicaToolChipBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (hasActiveAgent) ReplicaToolChipActiveBorder else ReplicaToolChipBorder,
            ),
            modifier = Modifier.height(34.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = if (hasActiveAgent) "Agent aktif: $activeAgentName" else "Pilih Agent",
                    tint = if (hasActiveAgent) Color.White else ReplicaToolChipText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = if (hasActiveAgent) activeAgentName.orEmpty() else "Agent",
                    fontSize = 12.sp,
                    fontWeight = if (hasActiveAgent) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (hasActiveAgent) Color.White else ReplicaToolChipText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.widthIn(max = 148.dp),
                )
                if (hasActiveAgent) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ReplicaWelcomeAvatarBorder),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatAnalysisProfileChip(
    profile: ChatAnalysisProfile,
    onClick: () -> Unit,
) {
    val enabled = profile == ChatAnalysisProfile.HYDROGEN_ANALYTICAL
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("chat_analysis_profile_chip"),
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = if (enabled) ReplicaToolChipActiveBg else ReplicaToolChipBg,
            border = BorderStroke(
                width = 1.dp,
                color = if (enabled) ReplicaToolChipActiveBorder else ReplicaToolChipBorder,
            ),
            modifier = Modifier.height(34.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = if (enabled) {
                        "Mode analisis Hydrogen aktif"
                    } else {
                        "Mode analisis standar"
                    },
                    tint = if (enabled) Color.White else ReplicaToolChipText,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = profile.shortLabel,
                    fontSize = 12.sp,
                    fontWeight = if (enabled) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (enabled) Color.White else ReplicaToolChipText,
                )
                if (enabled) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(ReplicaWelcomeAvatarBorder),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AgentPickerBottomSheet(
    agents: List<AgentProfile>,
    activeAgentDocumentId: String?,
    searchQuery: String,
    isLoading: Boolean,
    errorMessage: String?,
    emptyReason: String?,
    skippedTooLargeNames: List<String>,
    hasFolderConfigured: Boolean,
    onSearchChange: (String) -> Unit,
    onReload: () -> Unit,
    onSelectAgent: (AgentProfile?) -> Unit,
    onPickFolderClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val filteredAgents = remember(agents, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            agents
        } else {
            agents.filter {
                it.name.contains(q, ignoreCase = true) ||
                    it.description.contains(q, ignoreCase = true) ||
                    it.fileName.contains(q, ignoreCase = true)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MagentaCard,
        contentColor = MagentaText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Psychology,
                    contentDescription = null,
                    tint = MagentaAccentText,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pilih Agent",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Baca file .md dari subfolder agents di Folder Hermes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MagentaTextMuted,
                    )
                }
                IconButton(
                    onClick = onReload,
                    modifier = Modifier.testTag("agent_reload_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Muat ulang daftar agent",
                        tint = MagentaAccentText,
                    )
                }
                IconButton(
                    onClick = onPickFolderClick,
                    modifier = Modifier.testTag("agent_header_pick_folder_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Folder,
                        contentDescription = "Pilih Folder Hermes",
                        tint = MagentaTextMuted,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Cari agent…", color = MagentaTextMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = MagentaTextMuted,
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Hapus pencarian",
                                tint = MagentaTextMuted,
                            )
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MagentaInputBg,
                    unfocusedContainerColor = MagentaInputBg,
                    focusedBorderColor = MagentaPrimary,
                    unfocusedBorderColor = MagentaBorder,
                    focusedTextColor = MagentaText,
                    unfocusedTextColor = MagentaText,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("agent_search_input"),
            )

            if (skippedTooLargeNames.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MagentaInputBg.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, MagentaBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "Dilewati (> 60 KB): ${skippedTooLargeNames.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MagentaAccentText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Option "Tanpa agent"
            val isNoneSelected = activeAgentDocumentId.isNullOrBlank()
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isNoneSelected) MagentaBannerBg.copy(alpha = 0.55f) else MagentaInputBg,
                border = BorderStroke(1.dp, if (isNoneSelected) MagentaPrimaryBright else MagentaBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectAgent(null) }
                    .testTag("agent_none_option"),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tanpa agent",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MagentaText,
                        )
                        Text(
                            text = "Gunakan mode chat standar tanpa instruksi keahlian khusus",
                            style = MaterialTheme.typography.labelSmall,
                            color = MagentaTextMuted,
                        )
                    }
                    if (isNoneSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Aktif",
                            tint = MagentaPrimaryBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 180.dp, max = 360.dp),
            ) {
                when {
                    isLoading -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                        ) {
                            CircularProgressIndicator(color = MagentaPrimaryBright)
                        }
                    }

                    !hasFolderConfigured || emptyReason != null -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp, horizontal = 8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderOpen,
                                contentDescription = null,
                                tint = MagentaAccentText,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = emptyReason
                                    ?: "Folder Hermes belum dipilih. Pilih folder yang berisi subfolder agents.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MagentaTextMuted,
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            MagentaPillButton(
                                text = "Pilih Folder Hermes",
                                onClick = onPickFolderClick,
                                icon = Icons.Rounded.FolderOpen,
                                testTag = "agent_pick_folder_button",
                            )
                        }
                    }

                    errorMessage != null -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp),
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = StatusError,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                DarkOutlinedPillButton(
                                    text = "Muat ulang",
                                    onClick = onReload,
                                    icon = Icons.Rounded.Refresh,
                                )
                                DarkOutlinedPillButton(
                                    text = "Pilih Folder",
                                    onClick = onPickFolderClick,
                                    icon = Icons.Rounded.FolderOpen,
                                )
                            }
                        }
                    }

                    filteredAgents.isEmpty() -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                        ) {
                            Text(
                                text = "Tidak ada agent yang cocok dengan \"$searchQuery\"",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MagentaTextMuted,
                            )
                        }
                    }

                    else -> {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(filteredAgents, key = { it.documentId }) { agent ->
                                val selected = agent.documentId == activeAgentDocumentId
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) MagentaBannerBg.copy(alpha = 0.55f) else MagentaInputBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (selected) MagentaPrimaryBright else MagentaBorder,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .minimumInteractiveComponentSize()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectAgent(agent) }
                                        .testTag("agent_list_item"),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = agent.name,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = MagentaText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            if (agent.description.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = agent.description,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MagentaTextMuted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            } else {
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = agent.fileName,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MagentaTextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                        }
                                        if (selected) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Aktif",
                                                tint = MagentaPrimaryBright,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PendingAttachmentChip(
    item: PendingAttachmentUi,
    onRemove: () -> Unit,
) {
    val icon = when (item.file.category) {
        HermesFileCategory.IMAGE -> Icons.Rounded.Image
        HermesFileCategory.PDF -> Icons.Rounded.PictureAsPdf
        else -> Icons.Rounded.Description
    }
    Surface(
        shape = CircleShape,
        color = MagentaChipBg,
        border = BorderStroke(1.dp, MagentaOutlineButtonBorder),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 10.dp, end = 6.dp, top = 5.dp, bottom = 5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MagentaAccentText,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = item.file.name,
                style = MaterialTheme.typography.labelMedium,
                color = MagentaText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 160.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Hapus lampiran ${item.file.name}",
                tint = MagentaTextMuted,
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onRemove)
                    .padding(2.dp),
            )
        }
    }
}

@Composable
private fun AttachmentBadgePill(badge: MessageAttachmentBadge) {
    val icon = when (badge.type) {
        "image" -> Icons.Rounded.Image
        "pdf" -> Icons.Rounded.PictureAsPdf
        else -> Icons.Rounded.Description
    }
    Surface(
        shape = CircleShape,
        color = MagentaCard.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MagentaBorder),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MagentaPrimaryBright,
                modifier = Modifier.size(15.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = badge.name,
                style = MaterialTheme.typography.labelMedium,
                color = MagentaText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
