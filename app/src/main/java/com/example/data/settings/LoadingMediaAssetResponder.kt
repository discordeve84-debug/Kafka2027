package com.example.data.settings

import android.content.Context
import android.content.res.AssetFileDescriptor
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import com.example.R
import java.io.ByteArrayInputStream
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import kotlin.math.min

data class ByteRangeSlice(
    val start: Long,
    val endInclusive: Long,
    val totalLength: Long,
) {
    val contentLength: Long
        get() = (endInclusive - start) + 1L

    fun toContentRangeHeader(): String = "bytes $start-$endInclusive/$totalLength"
}

sealed class ParsedByteRange {
    data object FullContent : ParsedByteRange()
    data class Partial(val slice: ByteRangeSlice) : ParsedByteRange()
    data object Unsatisfiable : ParsedByteRange()
}

object LoadingMediaAssetResponder {
    const val STREAM_HOST = "appassets.androidplatform.net"
    const val PATH_NORMAL_MP4 = "/raw/video_loading.mp4"
    const val PATH_APHRODITE_MP4 = "/raw/video_loading_aphrodite.mp4"
    const val PATH_PREVIEW_APHRODITE_HTML = "/loading/preview_1.html"
    const val PATH_PREVIEW_NORMAL_HTML = "/loading/preview_2.html"

    const val URL_BASE = "https://$STREAM_HOST/"
    const val URL_NORMAL_MP4 = "https://$STREAM_HOST$PATH_NORMAL_MP4"
    const val URL_APHRODITE_MP4 = "https://$STREAM_HOST$PATH_APHRODITE_MP4"

    private const val MIME_MP4 = "video/mp4"
    private const val MIME_HTML = "text/html"

    fun rawResForPath(path: String?): Int? = when (path) {
        PATH_NORMAL_MP4 -> R.raw.video_loading
        PATH_APHRODITE_MP4 -> R.raw.video_loading_aphrodite
        else -> null
    }

    fun previewIdForPath(path: String?): String? = when (path) {
        PATH_PREVIEW_APHRODITE_HTML -> LoadingStorage.ID_APHRODITE
        PATH_PREVIEW_NORMAL_HTML -> LoadingStorage.ID_NORMAL
        else -> null
    }

    fun rawResForId(rawId: String?): Int = when (LoadingStorage.normalizeIdOrNull(rawId)) {
        LoadingStorage.ID_APHRODITE -> R.raw.video_loading_aphrodite
        else -> R.raw.video_loading
    }

    fun streamUrlForId(rawId: String?): String = when (LoadingStorage.normalizeIdOrNull(rawId)) {
        LoadingStorage.ID_APHRODITE -> URL_APHRODITE_MP4
        else -> URL_NORMAL_MP4
    }

    fun isMediaStreamUrl(url: Uri?): Boolean {
        if (url == null) return false
        if (!url.scheme.equals("https", ignoreCase = true)) return false
        if (!url.host.equals(STREAM_HOST, ignoreCase = true)) return false
        val path = url.path
        return rawResForPath(path) != null || previewIdForPath(path) != null
    }

    fun parseByteRangeHeader(rangeHeader: String?, totalLength: Long): ParsedByteRange {
        if (totalLength <= 0L) return ParsedByteRange.Unsatisfiable
        val raw = rangeHeader?.trim().orEmpty()
        if (raw.isEmpty()) return ParsedByteRange.FullContent
        if (!raw.startsWith("bytes=", ignoreCase = true)) {
            return ParsedByteRange.Unsatisfiable
        }
        val spec = raw.substring(6).trim()
        // Reject multi-range requests cleanly by serving the first range or checking syntax
        val firstRange = spec.substringBefore(',').trim()
        val dashIdx = firstRange.indexOf('-')
        if (dashIdx < 0) return ParsedByteRange.Unsatisfiable

        val startStr = firstRange.substring(0, dashIdx).trim()
        val endStr = firstRange.substring(dashIdx + 1).trim()

        val start: Long
        val end: Long
        if (startStr.isEmpty()) {
            // Suffix range: bytes=-500
            val suffix = endStr.toLongOrNull() ?: return ParsedByteRange.Unsatisfiable
            if (suffix <= 0L) return ParsedByteRange.Unsatisfiable
            start = (totalLength - suffix).coerceAtLeast(0L)
            end = totalLength - 1L
        } else {
            val parsedStart = startStr.toLongOrNull() ?: return ParsedByteRange.Unsatisfiable
            if (parsedStart < 0L || parsedStart >= totalLength) {
                return ParsedByteRange.Unsatisfiable
            }
            start = parsedStart
            end = if (endStr.isEmpty()) {
                totalLength - 1L
            } else {
                val parsedEnd = endStr.toLongOrNull() ?: return ParsedByteRange.Unsatisfiable
                if (parsedEnd < start) return ParsedByteRange.Unsatisfiable
                min(parsedEnd, totalLength - 1L)
            }
        }
        return ParsedByteRange.Partial(
            ByteRangeSlice(
                start = start,
                endInclusive = end,
                totalLength = totalLength,
            ),
        )
    }

    fun tryIntercept(context: Context, request: WebResourceRequest?): WebResourceResponse? {
        val url = request?.url ?: return null
        if (!isMediaStreamUrl(url)) return null

        val headers = baseCorsHeaders()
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

        val isHeadRequest = request.method.equals("HEAD", ignoreCase = true)

        val previewId = previewIdForPath(url.path)
        if (previewId != null) {
            val rawHtml = runCatching {
                context.assets.open(LoadingStorage.assetPathForId(previewId))
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }
            }.getOrElse {
                runCatching {
                    context.assets.open(LoadingStorage.ASSET_NORMAL)
                        .bufferedReader(Charsets.UTF_8)
                        .use { it.readText() }
                }.getOrNull()
            } ?: return null

            val playableBytes = LoadingStorage.preparePlayableHtml(previewId, rawHtml)
                .toByteArray(Charsets.UTF_8)
            headers["Content-Length"] = playableBytes.size.toString()
            return WebResourceResponse(
                MIME_HTML,
                "UTF-8",
                200,
                "OK",
                headers,
                if (isHeadRequest) ByteArrayInputStream(ByteArray(0)) else ByteArrayInputStream(playableBytes),
            )
        }

        val resId = rawResForPath(url.path) ?: return null

        val afd = runCatching { context.resources.openRawResourceFd(resId) }.getOrNull()
        if (afd != null && afd.length > 0L) {
            return buildAfdResponse(afd, request.requestHeaders, headers, isHeadRequest)
        }
        runCatching { afd?.close() }

        // Fallback when raw resource is compressed or Afd length unavailable
        val bytes = runCatching {
            context.resources.openRawResource(resId).use { it.readBytes() }
        }.getOrNull() ?: return null

        return buildByteArrayResponse(bytes, request.requestHeaders, headers, isHeadRequest)
    }

    private fun buildAfdResponse(
        afd: AssetFileDescriptor,
        requestHeaders: Map<String, String>?,
        baseHeaders: MutableMap<String, String>,
        isHeadRequest: Boolean = false,
    ): WebResourceResponse {
        val totalLength = afd.length
        val rangeHeader = findHeaderCaseInsensitive(requestHeaders, "Range")
        return when (val parsed = parseByteRangeHeader(rangeHeader, totalLength)) {
            ParsedByteRange.Unsatisfiable -> {
                runCatching { afd.close() }
                baseHeaders["Content-Range"] = "bytes */$totalLength"
                baseHeaders["Content-Length"] = "0"
                WebResourceResponse(
                    MIME_MP4,
                    null,
                    416,
                    "Range Not Satisfiable",
                    baseHeaders,
                    ByteArrayInputStream(ByteArray(0)),
                )
            }
            ParsedByteRange.FullContent -> {
                baseHeaders["Content-Length"] = totalLength.toString()
                if (isHeadRequest) {
                    runCatching { afd.close() }
                    return WebResourceResponse(
                        MIME_MP4,
                        null,
                        200,
                        "OK",
                        baseHeaders,
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
                val stream = runCatching { openBoundedAfdStream(afd, 0L, totalLength) }.getOrNull()
                if (stream == null) {
                    runCatching { afd.close() }
                    return WebResourceResponse(
                        MIME_MP4,
                        null,
                        500,
                        "Internal Server Error",
                        baseHeaders,
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
                WebResourceResponse(
                    MIME_MP4,
                    null,
                    200,
                    "OK",
                    baseHeaders,
                    stream,
                )
            }
            is ParsedByteRange.Partial -> {
                val slice = parsed.slice
                baseHeaders["Content-Length"] = slice.contentLength.toString()
                baseHeaders["Content-Range"] = slice.toContentRangeHeader()
                if (isHeadRequest) {
                    runCatching { afd.close() }
                    return WebResourceResponse(
                        MIME_MP4,
                        null,
                        206,
                        "Partial Content",
                        baseHeaders,
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
                val stream = runCatching {
                    openBoundedAfdStream(afd, slice.start, slice.contentLength)
                }.getOrNull()
                if (stream == null) {
                    runCatching { afd.close() }
                    return WebResourceResponse(
                        MIME_MP4,
                        null,
                        500,
                        "Internal Server Error",
                        baseHeaders,
                        ByteArrayInputStream(ByteArray(0)),
                    )
                }
                WebResourceResponse(
                    MIME_MP4,
                    null,
                    206,
                    "Partial Content",
                    baseHeaders,
                    stream,
                )
            }
        }
    }

    private fun buildByteArrayResponse(
        bytes: ByteArray,
        requestHeaders: Map<String, String>?,
        baseHeaders: MutableMap<String, String>,
        isHeadRequest: Boolean = false,
    ): WebResourceResponse {
        val totalLength = bytes.size.toLong()
        val rangeHeader = findHeaderCaseInsensitive(requestHeaders, "Range")
        return when (val parsed = parseByteRangeHeader(rangeHeader, totalLength)) {
            ParsedByteRange.Unsatisfiable -> {
                baseHeaders["Content-Range"] = "bytes */$totalLength"
                baseHeaders["Content-Length"] = "0"
                WebResourceResponse(
                    MIME_MP4,
                    null,
                    416,
                    "Range Not Satisfiable",
                    baseHeaders,
                    ByteArrayInputStream(ByteArray(0)),
                )
            }
            ParsedByteRange.FullContent -> {
                baseHeaders["Content-Length"] = totalLength.toString()
                WebResourceResponse(
                    MIME_MP4,
                    null,
                    200,
                    "OK",
                    baseHeaders,
                    if (isHeadRequest) ByteArrayInputStream(ByteArray(0)) else ByteArrayInputStream(bytes),
                )
            }
            is ParsedByteRange.Partial -> {
                val slice = parsed.slice
                val lenInt = slice.contentLength.toInt()
                baseHeaders["Content-Length"] = lenInt.toString()
                baseHeaders["Content-Range"] = slice.toContentRangeHeader()
                WebResourceResponse(
                    MIME_MP4,
                    null,
                    206,
                    "Partial Content",
                    baseHeaders,
                    if (isHeadRequest) ByteArrayInputStream(ByteArray(0)) else ByteArrayInputStream(bytes, slice.start.toInt(), lenInt),
                )
            }
        }
    }

    private fun openBoundedAfdStream(
        afd: AssetFileDescriptor,
        startOffset: Long,
        length: Long,
    ): InputStream {
        val rawStream = afd.createInputStream()
        var skipped = 0L
        while (skipped < startOffset) {
            val delta = rawStream.skip(startOffset - skipped)
            if (delta > 0L) {
                skipped += delta
            } else {
                val b = rawStream.read()
                if (b == -1) break
                skipped++
            }
        }
        return BoundedAfdInputStream(rawStream, afd, length)
    }

    private fun findHeaderCaseInsensitive(
        headers: Map<String, String>?,
        targetKey: String,
    ): String? {
        if (headers == null) return null
        return headers.entries.firstOrNull { it.key.equals(targetKey, ignoreCase = true) }?.value
    }

    private fun baseCorsHeaders(): MutableMap<String, String> = mutableMapOf(
        "Accept-Ranges" to "bytes",
        "Access-Control-Allow-Origin" to "*",
        "Access-Control-Allow-Methods" to "GET, HEAD, OPTIONS",
        "Access-Control-Allow-Headers" to "Range",
        "Cache-Control" to "public, max-age=3600",
    )

    private class BoundedAfdInputStream(
        private val inner: InputStream,
        private val afd: AssetFileDescriptor,
        private var remaining: Long,
    ) : FilterInputStream(inner) {

        @Throws(IOException::class)
        override fun read(): Int {
            if (remaining <= 0L) return -1
            val value = inner.read()
            if (value >= 0) remaining--
            return value
        }

        @Throws(IOException::class)
        override fun read(b: ByteArray, off: Int, len: Int): Int {
            if (remaining <= 0L) return -1
            val toRead = min(len.toLong(), remaining).toInt()
            val count = inner.read(b, off, toRead)
            if (count > 0) remaining -= count.toLong()
            return count
        }

        @Throws(IOException::class)
        override fun available(): Int = min(inner.available().toLong(), remaining).toInt()

        @Throws(IOException::class)
        override fun close() {
            var firstError: IOException? = null
            try {
                inner.close()
            } catch (e: IOException) {
                firstError = e
            }
            runCatching { afd.close() }
            if (firstError != null) throw firstError
        }
    }
}
