package com.example.data.chat

/**
 * Pure utilities to keep Chat biasa and Roleplay replies concise, free of asterisks (`*`)
 * outside code blocks/inline code, and cleanly bounded at sentence endings when truncated by `max_tokens`.
 */
object ResponseTextSanitizer {
    const val CHAT_DEFAULT_MAX_TOKENS = 400
    const val ROLEPLAY_DEFAULT_MAX_TOKENS = 200

    private val BULLET_STAR_LINE_REGEX = Regex("(?m)^([ \\t]*)\\*([ \\t]+)")
    private val STANDALONE_STAR_BETWEEN_SPACES_REGEX = Regex("(?<=[ \\t])\\*+[ \\t]")
    private val SENTENCE_END_REGEX = Regex("[.!?]+[\"'”’)\\]]*(?=\\s|$)")
}

private enum class SegmentKind {
    TEXT,
    FENCED_CODE,
    INLINE_CODE,
}

private data class CodeSegment(
    val kind: SegmentKind,
    val content: String,
)

private val BULLET_LINE_REGEX = Regex("(?m)^([ \\t]*)\\*([ \\t]+)")
private val INLINE_STAR_SPACING_REGEX = Regex("(?<=[ \\t])\\*+[ \\t]")
private val SENTENCE_BOUNDARY_REGEX = Regex("[.!?]+[\"'”’)\\]]*(?=\\s|$)")

/**
 * Menghapus tanda `*` di luar blok kode (```` ``` ... ``` ```` dan `` `...` ``):
 * - Baris berformat `* item` di awal baris diubah menjadi `- item` (indentasi dipertahankan).
 * - `*aksi*`, `**tebal**`, dan tanda `*` lain di luar kode dihapus.
 * - Semua isi di dalam blok kode fenced maupun inline code dipertahankan apa adanya.
 */
fun bersihkanBintang(teks: String): String {
    if (teks.isEmpty() || !teks.contains('*')) return teks
    val segments = splitPreservingCode(teks)
    return buildString(teks.length) {
        for (segment in segments) {
            when (segment.kind) {
                SegmentKind.FENCED_CODE, SegmentKind.INLINE_CODE -> append(segment.content)
                SegmentKind.TEXT -> append(cleanNonCodeStars(segment.content))
            }
        }
    }
}

private fun cleanNonCodeStars(text: String): String {
    if (!text.contains('*')) return text
    val bulletsFixed = BULLET_LINE_REGEX.replace(text, "$1-$2")
    val spacedFixed = INLINE_STAR_SPACING_REGEX.replace(bulletsFixed, "")
    return spacedFixed.replace("*", "")
}

private fun splitPreservingCode(text: String): List<CodeSegment> {
    val segments = mutableListOf<CodeSegment>()
    val textBuf = StringBuilder()
    var i = 0
    val n = text.length

    fun flushText() {
        if (textBuf.isNotEmpty()) {
            segments += CodeSegment(SegmentKind.TEXT, textBuf.toString())
            textBuf.setLength(0)
        }
    }

    while (i < n) {
        if (text[i] == '`') {
            var fenceLen = 1
            while (i + fenceLen < n && text[i + fenceLen] == '`') {
                fenceLen++
            }
            if (fenceLen >= 3) {
                // Fenced code block: preserve until matching fence of >= fenceLen backticks or EOF (for streaming)
                val openEnd = i + fenceLen
                var searchIdx = openEnd
                var closeEnd = -1
                while (searchIdx < n) {
                    if (text[searchIdx] == '`') {
                        var run = 1
                        while (searchIdx + run < n && text[searchIdx + run] == '`') {
                            run++
                        }
                        if (run >= fenceLen) {
                            closeEnd = searchIdx + run
                            break
                        }
                        searchIdx += run
                    } else {
                        searchIdx++
                    }
                }
                flushText()
                if (closeEnd != -1) {
                    segments += CodeSegment(SegmentKind.FENCED_CODE, text.substring(i, closeEnd))
                    i = closeEnd
                } else {
                    segments += CodeSegment(SegmentKind.FENCED_CODE, text.substring(i))
                    i = n
                }
            } else {
                // Inline code span: preserve matching closing backtick run on the same line
                val openEnd = i + fenceLen
                var searchIdx = openEnd
                var closeEnd = -1
                while (searchIdx < n) {
                    val ch = text[searchIdx]
                    if (ch == '\n' || ch == '\r') {
                        break
                    }
                    if (ch == '`') {
                        var run = 1
                        while (searchIdx + run < n && text[searchIdx + run] == '`') {
                            run++
                        }
                        if (run == fenceLen) {
                            closeEnd = searchIdx + run
                            break
                        }
                        searchIdx += run
                    } else {
                        searchIdx++
                    }
                }
                if (closeEnd != -1) {
                    flushText()
                    segments += CodeSegment(SegmentKind.INLINE_CODE, text.substring(i, closeEnd))
                    i = closeEnd
                } else {
                    textBuf.append(text, i, openEnd)
                    i = openEnd
                }
            }
        } else {
            textBuf.append(text[i])
            i++
        }
    }
    flushText()
    return segments
}

/**
 * Jika respons terpotong oleh `max_tokens` (`finish_reason == "length"`),
 * potong di akhir kalimat terakhir yang utuh agar tidak berhenti di tengah kata.
 */
fun potongDiAkhirKalimatJikaTerpotong(
    teks: String,
    finishReason: String?,
): String {
    val trimmed = teks.trimEnd()
    if (trimmed.isEmpty()) return ""
    if (!finishReason.equals("length", ignoreCase = true)) return trimmed

    val segments = splitPreservingCode(trimmed)
    var lastSentenceEnd = -1
    var cursor = 0
    for (segment in segments) {
        if (segment.kind == SegmentKind.TEXT) {
            for (match in SENTENCE_BOUNDARY_REGEX.findAll(segment.content)) {
                lastSentenceEnd = cursor + match.range.last + 1
            }
        }
        cursor += segment.content.length
    }

    if (lastSentenceEnd > 0) {
        return trimmed.substring(0, lastSentenceEnd).trimEnd()
    }
    return trimmed
}

fun bersihkanDanRapikanBalasan(
    rawText: String,
    finishReason: String? = null,
): String {
    val cleaned = bersihkanBintang(rawText)
    return potongDiAkhirKalimatJikaTerpotong(cleaned, finishReason).trim()
}

/**
 * Akumulator streaming yang menahan tanda `*` di ujung potongan sebelum dipastikan
 * bukan bullet `* item` atau pembungkus `*...*`, lalu membersihkan teks terkumpul.
 */
class StreamingStarSanitizer {
    private val rawBuffer = StringBuilder()

    fun appendChunk(chunk: String): String {
        if (chunk.isNotEmpty()) {
            rawBuffer.append(chunk)
        }
        return currentDisplayText()
    }

    fun currentDisplayText(): String {
        val raw = rawBuffer.toString()
        if (raw.isEmpty()) return ""

        // If the stream currently ends with a lone/repeated `*` outside a closed block
        // (e.g. start of `* butir` or split `*aksi*`), hold the trailing `*` run until the next chunk arrives.
        var trailingStars = 0
        while (trailingStars < raw.length && raw[raw.length - 1 - trailingStars] == '*') {
            trailingStars++
        }
        val effectiveRaw = if (trailingStars > 0 && isTrailingOutsideCode(raw, raw.length - trailingStars)) {
            raw.substring(0, raw.length - trailingStars)
        } else {
            raw
        }
        return bersihkanBintang(effectiveRaw)
    }

    fun finish(finishReason: String? = null): String {
        return bersihkanDanRapikanBalasan(rawBuffer.toString(), finishReason)
    }

    fun rawText(): String = rawBuffer.toString()

    private fun isTrailingOutsideCode(full: String, offset: Int): Boolean {
        val segments = splitPreservingCode(full)
        var cursor = 0
        for (segment in segments) {
            val end = cursor + segment.content.length
            if (offset in cursor until end) {
                return segment.kind == SegmentKind.TEXT
            }
            cursor = end
        }
        return true
    }
}
