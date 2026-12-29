package com.example.data.settings

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.example.R
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream

object HomeThemeAssetResponder {
    const val HOST = LoadingMediaAssetResponder.STREAM_HOST
    const val PATH_PREFIX = "/home-theme/"

    const val SLOT_BG_HOME = "bg-home"
    const val SLOT_HERO_1 = "home-hero-1"
    const val SLOT_HERO_2 = "home-hero-2"
    const val SLOT_CARD_1 = "home-card-1"
    const val SLOT_CARD_2 = "home-card-2"
    const val SLOT_THEME_CARD = "theme-card"
    const val SLOT_DRAWER = "drawer"

    private const val ASSET_BANNER_SLIDE = "menu/home_banner_slide.html"
    private const val ASSET_SIDE_SLIDE = "menu/home_side_slide.html"
    private const val ASSET_THEME_CARDS_DIR = "menu/theme_cards"

    internal data class CachedImageData(
        val mimeType: String,
        val bytes: ByteArray,
    )

    private val imageCache = LruCache<String, CachedImageData>(16)

    fun evictCache() {
        imageCache.evictAll()
    }

    fun assetUrlFor(modeId: String, slotName: String): String {
        val cleanMode = ThemeStorage.normalizeMode(modeId)
        return "https://$HOST$PATH_PREFIX${Uri.encode(cleanMode)}/${Uri.encode(slotName)}"
    }

    fun customCardUrlFor(slug: String, version: Long): String =
        "https://$HOST${PATH_PREFIX}custom/$slug/card?v=$version"

    fun customBgUrlFor(slug: String, version: Long): String =
        "https://$HOST${PATH_PREFIX}custom/$slug/bg?v=$version"

    fun previewSlotUrlFor(slotName: String, version: Long): String =
        "https://$HOST${PATH_PREFIX}preview/${Uri.encode(slotName)}?v=$version"

    fun isHomeThemeAssetUrl(url: Uri?): Boolean {
        if (url == null) return false
        if (!url.scheme.equals("https", ignoreCase = true)) return false
        if (!url.host.equals(HOST, ignoreCase = true)) return false
        val path = url.path ?: return false
        return path.startsWith(PATH_PREFIX)
    }

    fun tryInterceptAsPreview(context: Context, request: WebResourceRequest?): WebResourceResponse? {
        val url = request?.url ?: return null
        if (!isHomeThemeAssetUrl(url)) return null
        val headers = mutableMapOf(
            "Access-Control-Allow-Origin" to "*",
            "Access-Control-Allow-Methods" to "GET, HEAD, OPTIONS",
            "Cache-Control" to "no-store, no-cache, must-revalidate",
        )
        if (request.method.equals("OPTIONS", ignoreCase = true)) {
            return WebResourceResponse(
                "text/plain",
                "UTF-8",
                204,
                "No Content",
                headers,
                ByteArrayInputStream(ByteArray(0)),
            )
        }
        val segments = url.pathSegments
        if (segments.size < 3 || segments[0] != "home-theme") return null
        val slotKey = segments[2]
        val file = CustomThemeStore.resolveStagedSlotFile(context, slotKey) ?: return null
        val mime = CustomThemeStore.detectMimeType(file)
        headers["Content-Length"] = file.length().toString()
        val isHead = request.method.equals("HEAD", ignoreCase = true)
        val bodyStream = if (isHead) {
            ByteArrayInputStream(ByteArray(0))
        } else {
            runCatching { file.inputStream() }.getOrNull() ?: return null
        }
        return WebResourceResponse(mime, null, 200, "OK", headers, bodyStream)
    }

    fun tryIntercept(context: Context, request: WebResourceRequest?): WebResourceResponse? {
        val url = request?.url ?: return null
        if (!isHomeThemeAssetUrl(url)) return null

        val headers = mutableMapOf(
            "Access-Control-Allow-Origin" to "*",
            "Access-Control-Allow-Methods" to "GET, HEAD, OPTIONS",
            "Cache-Control" to "public, max-age=86400",
        )
        if (request.method.equals("OPTIONS", ignoreCase = true)) {
            return WebResourceResponse(
                "text/plain",
                "UTF-8",
                204,
                "No Content",
                headers,
                ByteArrayInputStream(ByteArray(0)),
            )
        }

        val segments = url.pathSegments
        // Expected: ["home-theme", "<mode>", "<slot>"], ["home-theme", "preview", "<slot>"], or ["home-theme", "custom", "<slug>", "<card|bg>"]
        if (segments.size < 3 || segments[0] != "home-theme") return null
        val isHead = request.method.equals("HEAD", ignoreCase = true)

        if (segments[1] == "preview") {
            val slotKey = segments[2]
            val file = CustomThemeStore.resolveStagedSlotFile(context, slotKey) ?: return null
            val mime = CustomThemeStore.detectMimeType(file)
            headers["Cache-Control"] = "no-store, no-cache, must-revalidate"
            headers["Content-Length"] = file.length().toString()
            val bodyStream = if (isHead) {
                ByteArrayInputStream(ByteArray(0))
            } else {
                runCatching { file.inputStream() }.getOrNull() ?: return null
            }
            return WebResourceResponse(mime, null, 200, "OK", headers, bodyStream)
        }

        if (segments[1] == "custom" && segments.size >= 4) {
            val slug = segments[2]
            val kind = segments[3]
            val slotKey = when (kind) {
                "card" -> CustomThemeStore.SLOT_CARD_SHEET
                "bg" -> SLOT_BG_HOME
                else -> return null
            }
            val file = CustomThemeStore.resolveSlotFile(CustomThemeStore.rootDir(context), slug, slotKey)
                ?: return null
            val mime = CustomThemeStore.detectMimeType(file)
            headers["Cache-Control"] = "no-store, no-cache, must-revalidate"
            headers["Content-Length"] = file.length().toString()
            val bodyStream = if (isHead) {
                ByteArrayInputStream(ByteArray(0))
            } else {
                runCatching { file.inputStream() }.getOrNull() ?: return null
            }
            return WebResourceResponse(mime, null, 200, "OK", headers, bodyStream)
        }

        val modeId = ThemeStorage.normalizeMode(segments[1])
        val slotName = segments[2]

        // Custom Theme Build pack overrides take precedence over built-in assets.
        if (slotName != SLOT_THEME_CARD) {
            val customFile = CustomThemeStore.resolveActiveSlotFile(context, slotName)
            if (customFile != null) {
                val customMime = CustomThemeStore.detectMimeType(customFile)
                headers["Cache-Control"] = "no-store, no-cache, must-revalidate"
                headers["Content-Length"] = customFile.length().toString()
                val bodyStream = if (isHead) {
                    ByteArrayInputStream(ByteArray(0))
                } else {
                    runCatching { customFile.inputStream() }.getOrNull() ?: return null
                }
                return WebResourceResponse(customMime, null, 200, "OK", headers, bodyStream)
            }
        }

        if (slotName == SLOT_DRAWER) {
            // Drawer built-in assets are bundled inside navigation_drawer.html; only custom packs serve this slot.
            return null
        }

        if (slotName == SLOT_BG_HOME) {
            val mode = AppThemeMode.fromId(modeId)
            val resId = ThemeStorage.wallpaperOrDefault(mode, R.drawable.latar_halaman)
            val mime = if (resId == R.drawable.latar_pengaturan_tanpa_gelap) "image/jpeg" else "image/webp"
            headers["Cache-Control"] = "no-store, no-cache, must-revalidate"
            if (isHead) {
                return WebResourceResponse(mime, null, 200, "OK", headers, ByteArrayInputStream(ByteArray(0)))
            }
            val stream = runCatching { context.resources.openRawResource(resId) }.getOrNull() ?: return null
            return WebResourceResponse(mime, null, 200, "OK", headers, stream)
        }

        if (slotName == SLOT_THEME_CARD) {
            if (isHead) {
                return WebResourceResponse("image/jpeg", null, 200, "OK", headers, ByteArrayInputStream(ByteArray(0)))
            }
            val assetPath = "$ASSET_THEME_CARDS_DIR/$modeId.jpg"
            val stream = runCatching { context.assets.open(assetPath) }.getOrNull() ?: return null
            return WebResourceResponse("image/jpeg", null, 200, "OK", headers, stream)
        }

        val assetFile = when (slotName) {
            SLOT_HERO_1, SLOT_HERO_2 -> ASSET_BANNER_SLIDE
            SLOT_CARD_1, SLOT_CARD_2 -> ASSET_SIDE_SLIDE
            else -> return null
        }

        val cacheKey = "$modeId|$slotName"
        val cached = imageCache.get(cacheKey) ?: run {
            val extracted = loadModeSlotsFromAsset(context, assetFile, modeId)
            extracted.forEach { (slot, data) ->
                imageCache.put("$modeId|$slot", data)
            }
            extracted[slotName]
        } ?: return null

        headers["Content-Length"] = cached.bytes.size.toString()
        val bodyStream = if (isHead) {
            ByteArrayInputStream(ByteArray(0))
        } else {
            ByteArrayInputStream(cached.bytes)
        }
        return WebResourceResponse(cached.mimeType, null, 200, "OK", headers, bodyStream)
    }

    private fun loadModeSlotsFromAsset(
        context: Context,
        assetFile: String,
        modeId: String,
    ): Map<String, CachedImageData> {
        val rawMap = runCatching {
            context.assets.open(assetFile).use { stream ->
                extractModeDataUrisFromStream(stream, modeId)
            }
        }.getOrDefault(emptyMap())

        val decoded = HashMap<String, CachedImageData>(rawMap.size)
        rawMap.forEach { (slot, dataUri) ->
            parseDataUri(dataUri)?.let { decoded[slot] = it }
        }
        return decoded
    }

    private fun parseDataUri(dataUri: String): CachedImageData? {
        if (!dataUri.startsWith("data:", ignoreCase = true)) return null
        val commaIdx = dataUri.indexOf(',')
        if (commaIdx <= 5) return null
        val meta = dataUri.substring(5, commaIdx)
        val mime = meta.substringBefore(';').ifBlank { "image/webp" }
        val payload = dataUri.substring(commaIdx + 1)
        val bytes = runCatching { Base64.decode(payload, Base64.DEFAULT) }.getOrNull() ?: return null
        return CachedImageData(mimeType = mime, bytes = bytes)
    }

    internal fun extractModeDataUrisFromStream(
        inputStream: InputStream,
        modeId: String,
    ): Map<String, String> {
        val buffered = BufferedInputStream(inputStream, 64 * 1024)
        val marker = "\"$modeId\":{"
        if (!advancePastAsciiPattern(buffered, "IMG = ") && !advancePastAsciiPattern(buffered, "IMG={")) {
            return emptyMap()
        }
        if (!advancePastAsciiPattern(buffered, marker)) {
            return emptyMap()
        }

        val results = LinkedHashMap<String, String>(2)
        // We are right inside `"<modeId>":{ ... }`. Read key-value pairs until closing `}`.
        while (true) {
            val next = skipWhitespace(buffered)
            if (next == -1 || next == '}'.code) break
            if (next == ','.code) continue
            if (next != '"'.code) break
            val key = readQuotedAscii(buffered) ?: break
            val colon = skipWhitespace(buffered)
            if (colon != ':'.code) break
            val valStart = skipWhitespace(buffered)
            if (valStart != '"'.code) break
            val value = readQuotedAscii(buffered) ?: break
            results[key] = value
        }
        return results
    }

    private fun advancePastAsciiPattern(input: InputStream, pattern: String): Boolean {
        val pat = pattern.toByteArray(Charsets.US_ASCII)
        if (pat.isEmpty()) return true
        // Build KMP prefix table for exact single-pass streaming without backtracking
        val lps = IntArray(pat.size)
        var len = 0
        for (i in 1 until pat.size) {
            while (len > 0 && pat[i] != pat[len]) len = lps[len - 1]
            if (pat[i] == pat[len]) len++
            lps[i] = len
        }
        var j = 0
        while (true) {
            val b = input.read()
            if (b == -1) return false
            val byteVal = b.toByte()
            while (j > 0 && byteVal != pat[j]) j = lps[j - 1]
            if (byteVal == pat[j]) {
                j++
                if (j == pat.size) return true
            }
        }
    }

    private fun skipWhitespace(input: InputStream): Int {
        while (true) {
            val b = input.read()
            if (b == -1) return -1
            if (b != ' '.code && b != '\t'.code && b != '\n'.code && b != '\r'.code) {
                return b
            }
        }
    }

    private fun readQuotedAscii(input: InputStream): String? {
        val out = ByteArrayOutputStream(256)
        while (true) {
            val b = input.read()
            if (b == -1) return null
            if (b == '\\'.code) {
                val esc = input.read()
                if (esc == -1) return null
                out.write(esc)
                continue
            }
            if (b == '"'.code) {
                return out.toString(Charsets.US_ASCII.name())
            }
            out.write(b)
        }
    }
}
