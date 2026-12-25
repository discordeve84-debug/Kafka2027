package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.example.ui.theme.AppMotion
import com.example.ui.theme.PlayfairDisplayFontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Size
import com.example.R
import kotlinx.coroutines.Dispatchers
import com.example.data.model.KafkaModelSheet
import com.example.data.personality.PersonalityTrait
import com.example.data.personality.SpeechStyle
import com.example.data.settings.AppThemeMode
import com.example.ui.components.GothicAtmosphereBackdrop
import com.example.ui.components.LoveMenuButton
import com.example.ui.components.MagentaPillButton
import com.example.ui.components.WingOrnamentMode
import com.example.ui.theme.MagentaAccentText
import com.example.ui.theme.MagentaBannerBg
import com.example.ui.theme.MagentaBg
import com.example.ui.theme.MagentaCard
import com.example.ui.theme.MagentaInputBg
import com.example.ui.theme.MagentaPrimaryBright
import com.example.ui.theme.MagentaSecurityBorder
import com.example.ui.theme.MagentaText
import com.example.ui.theme.MagentaTextMuted

@Composable
fun PersonalityScreen(
    activeTrait: PersonalityTrait,
    activeSpeechStyle: SpeechStyle,
    kafkaExpressionId: String,
    onApplyPersonality: (PersonalityTrait, SpeechStyle) -> Unit,
    onResetToNeutral: () -> Unit,
    onMenuClick: () -> Unit,
    themeMode: AppThemeMode = AppThemeMode.NORMAL,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val avatarRes = KafkaModelSheet.expressionDrawable(kafkaExpressionId)
    var draftTrait by remember(activeTrait) { mutableStateOf(activeTrait) }
    var draftStyle by remember(activeTrait, activeSpeechStyle) { mutableStateOf(activeSpeechStyle) }
    val traits = remember { PersonalityTrait.selectableTraits }
    val isThemedWallpaper = themeMode != AppThemeMode.NORMAL

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0D040B)),
    ) {
        // Unified high-res background cached on IO thread with smooth Crossfade per theme
        Box(modifier = Modifier.fillMaxSize()) {
            Crossfade(
                targetState = themeMode,
                animationSpec = AppMotion.tweenSpec(context, AppMotion.CROSSFADE_DURATION_MS),
                label = "personality_wallpaper_crossfade",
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
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        if (isThemedWallpaper) {
                            Brush.verticalGradient(
                                0.00f to Color(0x5712060F), // rgba(18,6,15,.34)
                                0.45f to Color(0x8512060F), // rgba(18,6,15,.52)
                                1.00f to Color(0xB812060F), // rgba(18,6,15,.72)
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0x570C020C), // rgba(12,2,12,.34)
                                    Color(0x9E080109), // rgba(8,1,9,.62)
                                ),
                            )
                        },
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.Center)
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
        ) {
            // Header: 64dp, LoveMenuButton, Avatar, Title "Persona"
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Color(0xE612060F))
                    .border(BorderStroke(1.dp, Color(0xFF5A2D52)))
                    .padding(horizontal = 14.dp),
            ) {
                LoveMenuButton(
                    onClick = onMenuClick,
                    testTag = "personality_menu_button",
                )

                Image(
                    painter = painterResource(id = avatarRes),
                    contentDescription = "Avatar Kafka",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .border(1.5.dp, Color(0xFFFFB7E0), CircleShape),
                )

                Spacer(modifier = Modifier.width(10.dp))

                Text(
                    text = "Persona",
                    style = TextStyle(
                        fontFamily = PlayfairDisplayFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 25.sp,
                    ),
                    color = Color(0xFFFF8CC6),
                    modifier = Modifier.weight(1f),
                )

                if (activeTrait != PersonalityTrait.NORMAL) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xD6220914),
                        border = BorderStroke(1.dp, Color(0xFF6E2352)),
                    ) {
                        Text(
                            text = "Aktif: ${activeTrait.displayName}",
                            style = TextStyle(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFFFCFE6),
                            ),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                // Section: Pilih sifat
                Text(
                    text = "Pilih sifat",
                    style = TextStyle(
                        fontSize = 14.sp,
                        color = Color(0xFFE6CFDC),
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
                )

                // Grid 2 kolom berisi 8 kartu sifat
                val rows = remember(traits) { traits.chunked(2) }
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    rows.forEach { pair ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                        ) {
                            pair.forEach { trait ->
                                PersonalityGridCard(
                                    trait = trait,
                                    selected = draftTrait == trait,
                                    onClick = {
                                        draftTrait = trait
                                        draftStyle = trait.defaultSpeechStyle
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Section: Bahasa bicara
                Text(
                    text = "Bahasa bicara",
                    style = TextStyle(
                        fontSize = 14.sp,
                        color = Color(0xFFE6CFDC),
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.padding(bottom = 10.dp),
                )

                Surface(
                    shape = RoundedCornerShape(15.dp),
                    color = Color(0xD61F0E1C),
                    border = BorderStroke(1.dp, Color(0xFF6E2352)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                    ) {
                        SpeechStyle.entries.forEach { style ->
                            SpeechStyleSegmentButton(
                                style = style,
                                selected = draftStyle == style,
                                onClick = { draftStyle = style },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Section: Contoh ucapan
                Text(
                    text = "Contoh ucapan",
                    style = TextStyle(
                        fontSize = 14.sp,
                        color = Color(0xFFE6CFDC),
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xD61F0E1C),
                    border = BorderStroke(1.dp, Color(0xFF5A2D52)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("personality_preview_box"),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                    ) {
                        Text(
                            text = "Pratinjau gaya bicara",
                            style = TextStyle(
                                fontSize = 11.sp,
                                color = Color(0xFFA8869B),
                            ),
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        AnimatedContent(
                            targetState = draftTrait to draftStyle,
                            transitionSpec = {
                                val enterSpec = AppMotion.tweenSpec<Float>(context, 180)
                                val exitSpec = AppMotion.tweenSpec<Float>(context, 120)
                                fadeIn(animationSpec = enterSpec) togetherWith fadeOut(animationSpec = exitSpec)
                            },
                            label = "personality_preview_quote",
                        ) { (traitState, styleState) ->
                            Text(
                                text = "\"${traitState.previewExample(styleState)}\"",
                                style = TextStyle(
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp,
                                    color = Color(0xFFFFD9EF),
                                    fontFamily = if (styleState == SpeechStyle.ROBOT) {
                                        FontFamily.Monospace
                                    } else {
                                        FontFamily.Default
                                    },
                                ),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Tombol "Pakai persona ini"
                Surface(
                    shape = RoundedCornerShape(25.dp),
                    color = Color.Transparent,
                    border = BorderStroke(2.dp, Color(0xFFFFB7E0)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFF5CAB), Color(0xFFB8127A)),
                            ),
                        )
                        .clickable(enabled = draftTrait != PersonalityTrait.NORMAL) {
                            onApplyPersonality(draftTrait, draftStyle)
                        }
                        .testTag("personality_apply_button"),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Pakai persona ini",
                                style = TextStyle(fontWeight = FontWeight.Bold, fontSize = 15.sp),
                                color = Color.White,
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Tombol teks "Kembali ke netral"
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    TextButton(
                        onClick = {
                            draftTrait = PersonalityTrait.NORMAL
                            draftStyle = SpeechStyle.MANUSIA
                            onResetToNeutral()
                        },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MagentaAccentText,
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("personality_reset_neutral_button"),
                    ) {
                        Text(
                            text = "Kembali ke netral",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun PersonalityGridCard(
    trait: PersonalityTrait,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val cardShape = RoundedCornerShape(20.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.97f else 1f,
        animationSpec = AppMotion.tweenSpec(context, AppMotion.PRESS_DURATION_MS),
        label = "personality_card_scale",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color(0xFFFF8FDC) else Color(0xFF5A2D52),
        animationSpec = AppMotion.tweenSpec(context, 180),
        label = "personality_card_border",
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 150.dp)
            .minimumInteractiveComponentSize()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(cardShape)
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(0x99781256), // rgba(120,18,86,.6)
                                    Color(0xE6280820), // rgba(40,8,32,.9)
                                ),
                            ),
                        )
                        .border(1.5.dp, borderColor, cardShape)
                } else {
                    Modifier
                        .background(Color(0xD61F0E1C)) // rgba(31,14,28,.84)
                        .border(1.dp, borderColor, cardShape)
                },
            )
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.foundation.LocalIndication.current,
                onClick = onClick,
            )
            .padding(12.dp)
            .testTag("personality_card_${trait.id}"),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 54x54 icon box
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0x12FFFFFF)),
            ) {
                if (trait.iconRes != null) {
                    Image(
                        painter = painterResource(id = trait.iconRes),
                        contentDescription = trait.displayName,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            Text(
                text = trait.displayName,
                style = TextStyle(
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                ),
                color = Color.White,
            )

            Text(
                text = trait.description,
                style = TextStyle(
                    fontSize = 11.5.sp,
                    lineHeight = 15.sp,
                ),
                color = Color(0xFFB895AA),
            )
        }

        // Active checkmark badge at top-right with smooth scale + fade
        AnimatedVisibility(
            visible = selected,
            enter = fadeIn(AppMotion.tweenSpec(context, 160)) +
                scaleIn(initialScale = 0.6f, animationSpec = AppMotion.tweenSpec(context, 180)),
            exit = fadeOut(AppMotion.tweenSpec(context, 120)) +
                scaleOut(targetScale = 0.6f, animationSpec = AppMotion.tweenSpec(context, 120)),
            modifier = Modifier.align(Alignment.TopEnd),
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFF5CAB)),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Terpilih",
                    tint = Color.White,
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

@Composable
private fun SpeechStyleSegmentButton(
    style: SpeechStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(11.dp))
            .then(
                if (selected) {
                    Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFFF0519B), Color(0xFFB8127A)),
                            ),
                        )
                } else {
                    Modifier.background(Color.Transparent)
                },
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp)
            .testTag("personality_style_${style.id}"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(id = style.iconRes),
                contentDescription = style.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = style.label,
                style = TextStyle(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.5.sp,
                ),
                color = if (selected) Color.White else Color(0xFFC3A6B8),
                textAlign = TextAlign.Center,
            )
        }
    }
}
