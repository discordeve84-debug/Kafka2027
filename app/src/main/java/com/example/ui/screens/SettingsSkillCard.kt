package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Color as AndroidColor
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.settings.AppThemeMode
import com.example.data.settings.CustomThemeStore
import com.example.data.settings.HomeThemeAssetResponder
import com.example.ui.components.DmSansFontFamily
import com.example.ui.theme.AppMotion
import com.example.ui.theme.glassEntrance
import org.json.JSONObject

private const val SKILL_ASSET_URL = "file:///android_asset/menu/skill.html"
private const val SKILL_PREFS_NAME = "aisaya_skills_prefs"
private const val KEY_SKILL_PROMPTS_JSON = "skill_prompts_json"

@Composable
internal fun SettingsSkillCard(
    onOpenSkill: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(20.dp)
    val context = LocalContext.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.975f else 1f,
        animationSpec = AppMotion.tweenSpec(context, AppMotion.PRESS_DURATION_MS),
        label = "settings_skill_btn_scale",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .glassEntrance(index = 3)
            .clip(cardShape)
            .background(SettingsPalette.CardBg)
            .border(1.dp, SettingsPalette.CardBorder, cardShape)
            .padding(14.dp)
            .testTag("settings_skill_card"),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            SkillSparkleIcon(
                tint = SettingsPalette.IconPink,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = "Skill",
                fontFamily = DmSansFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.5.sp,
                color = SettingsPalette.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(SettingsPalette.BadgeBg)
                    .border(1.dp, SettingsPalette.CardBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "caveman, humanizer",
                    fontFamily = DmSansFontFamily,
                    fontSize = 11.5.sp,
                    color = SettingsPalette.BadgeText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Instruksi tambahan untuk Chat dan chat Roleplay (Sekolah, Succubus, Putri).",
            fontFamily = DmSansFontFamily,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            color = SettingsPalette.TextSub,
        )

        Spacer(modifier = Modifier.height(10.dp))

        val pillShape = RoundedCornerShape(999.dp)
        Surface(
            shape = pillShape,
            color = SettingsPalette.PillBg,
            border = BorderStroke(1.5.dp, SettingsPalette.PillBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .graphicsLayer {
                    scaleX = pressScale
                    scaleY = pressScale
                }
                .clip(pillShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.foundation.LocalIndication.current,
                    onClick = onOpenSkill,
                )
                .testTag("settings_open_skill_button"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "Buka Skill",
                    fontFamily = DmSansFontFamily,
                    fontSize = 15.sp,
                    color = SettingsPalette.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SkillSparkleIcon(
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier) {
        val sx = size.width / 24f
        val sy = size.height / 24f
        val path = Path().apply {
            moveTo(12f * sx, 3f * sy)
            lineTo(14.2f * sx, 9.8f * sy)
            lineTo(21f * sx, 12f * sy)
            lineTo(14.2f * sx, 14.2f * sy)
            lineTo(12f * sx, 21f * sy)
            lineTo(9.8f * sx, 14.2f * sy)
            lineTo(3f * sx, 12f * sy)
            lineTo(9.8f * sx, 9.8f * sy)
            close()
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = (2f * sx).coerceAtLeast(1.4f),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
            ),
        )
    }
}

private class SkillAndroidJsBridge(
    private val appContext: Context,
    private val onClose: () -> Unit,
) {
    private val mainHandler = Handler(Looper.getMainLooper())

    @JavascriptInterface
    fun goBack() {
        mainHandler.post { onClose() }
    }

    @JavascriptInterface
    fun navigate(route: String?) {
        mainHandler.post { onClose() }
    }

    @JavascriptInterface
    fun setSkills(json: String?) {
        if (json.isNullOrBlank()) return
        appContext.getSharedPreferences(SKILL_PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SKILL_PROMPTS_JSON, json)
            .apply()
    }

    @JavascriptInterface
    fun getInstalledSkills(): String = "[]"

    @JavascriptInterface
    fun checkSkillUpdates(): Boolean = false

    @JavascriptInterface
    fun copyText(text: String?) {
        val safe = text.orEmpty()
        mainHandler.post {
            val cm = appContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Skill", safe))
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun SkillWebViewDialog(
    themeMode: AppThemeMode,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        BackHandler(enabled = true) {
            latestOnDismiss()
        }

        val webView = remember(context, themeMode) {
            val customBgFile = CustomThemeStore.resolveActiveSlotFile(
                appContext,
                HomeThemeAssetResponder.SLOT_BG_HOME,
            )
            val bgUrl = if (customBgFile != null) {
                "${HomeThemeAssetResponder.assetUrlFor(themeMode.id, HomeThemeAssetResponder.SLOT_BG_HOME)}?v=${customBgFile.lastModified()}"
            } else {
                HomeThemeAssetResponder.assetUrlFor(themeMode.id, HomeThemeAssetResponder.SLOT_BG_HOME)
            }
            val bgCss = "linear-gradient(180deg,rgba(10,8,12,.42),rgba(10,8,12,.68)),url(\"$bgUrl\") 58% top/cover no-repeat"

            WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(AndroidColor.parseColor("#12060F"))
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = View.OVER_SCROLL_NEVER
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    allowFileAccess = true
                    allowContentAccess = false
                    allowFileAccessFromFileURLs = false
                    allowUniversalAccessFromFileURLs = false
                    cacheMode = WebSettings.LOAD_NO_CACHE
                    setSupportZoom(false)
                    builtInZoomControls = false
                    displayZoomControls = false
                }
                addJavascriptInterface(
                    SkillAndroidJsBridge(appContext) { latestOnDismiss() },
                    "Android",
                )
                webViewClient = object : WebViewClient() {
                    override fun shouldInterceptRequest(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): WebResourceResponse? {
                        return HomeThemeAssetResponder.tryIntercept(appContext, request)
                            ?: super.shouldInterceptRequest(view, request)
                    }

                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val reqUri = request?.url
                        if (HomeThemeAssetResponder.isHomeThemeAssetUrl(reqUri)) return false
                        return reqUri?.toString()?.startsWith(SKILL_ASSET_URL) != true
                    }

                    override fun onPageFinished(view: WebView?, url: String?) {
                        super.onPageFinished(view, url)
                        if (themeMode != AppThemeMode.NORMAL || customBgFile != null) {
                            val quotedBg = JSONObject.quote(bgCss)
                            view?.evaluateJavascript(
                                "try{var b=document.getElementById('bg');if(b)b.style.background=$quotedBg;}catch(e){}",
                                null,
                            )
                        }
                    }
                }
                loadUrl("$SKILL_ASSET_URL?theme=${themeMode.id}")
            }
        }

        DisposableEffect(webView) {
            onDispose {
                runCatching { webView.removeJavascriptInterface("Android") }
                runCatching { webView.stopLoading() }
                runCatching { webView.loadUrl("about:blank") }
                runCatching { (webView.parent as? ViewGroup)?.removeView(webView) }
                runCatching { webView.destroy() }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(SettingsPalette.BgDark)
                .testTag("skill_webview_dialog"),
        ) {
            AndroidView(
                factory = { webView },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("skill_webview"),
            )
        }
    }
}
