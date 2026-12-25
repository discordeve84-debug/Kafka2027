package com.example.data.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import com.example.data.files.HermesFileCategory
import com.example.data.files.HermesFileItem
import com.example.data.files.PreparedAttachment
import com.example.data.network.NineRouterApiClient
import com.example.data.network.OutgoingChatMessage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

/**
 * Classifies a custom theme's Card Model Sheet image into one of the exact 19
 * real genres supported by menu/theme.html using the app's configured 9Router
 * vision endpoint. Never outputs "Kustom".
 */
object ThemeGenreClassifier {

    val SUPPORTED_GENRES: List<String> = listOf(
        "Akademi",
        "Bangsawan",
        "Cosplay",
        "Dark Fantasy",
        "Fantasi",
        "Gothic",
        "Horor",
        "Kantor",
        "Liburan",
        "Medis",
        "Mitologi",
        "Musim Dingin",
        "Pantai",
        "Romantis",
        "Sci-Fi",
        "Seragam",
        "Sihir",
        "Street",
        "Tradisional",
    )

    const val FALLBACK_DEFAULT_GENRE = "Dark Fantasy"

    private val byLowercase = SUPPORTED_GENRES.associateBy { it.lowercase(Locale.ROOT) }

    private val genreAliases: List<Pair<String, String>> = listOf(
        "dark fantasy" to "Dark Fantasy",
        "musim dingin" to "Musim Dingin",
        "sci-fi" to "Sci-Fi",
        "scifi" to "Sci-Fi",
        "sci fi" to "Sci-Fi",
        "akademi" to "Akademi",
        "school" to "Akademi",
        "academy" to "Akademi",
        "sekolah" to "Akademi",
        "bangsawan" to "Bangsawan",
        "royal" to "Bangsawan",
        "imperial" to "Bangsawan",
        "queen" to "Bangsawan",
        "ratu" to "Bangsawan",
        "cosplay" to "Cosplay",
        "maid" to "Cosplay",
        "bunny" to "Cosplay",
        "sapi" to "Cosplay",
        "cow" to "Cosplay",
        "gothic" to "Gothic",
        "nun" to "Gothic",
        "biarawati" to "Gothic",
        "salib" to "Gothic",
        "horor" to "Horor",
        "horror" to "Horor",
        "hantu" to "Horor",
        "ghost" to "Horor",
        "kantor" to "Kantor",
        "office" to "Kantor",
        "blazer" to "Kantor",
        "manajer" to "Kantor",
        "sekretaris" to "Kantor",
        "liburan" to "Liburan",
        "holiday" to "Liburan",
        "natal" to "Liburan",
        "christmas" to "Liburan",
        "santa" to "Liburan",
        "medis" to "Medis",
        "medical" to "Medis",
        "nurse" to "Medis",
        "suster" to "Medis",
        "perawat" to "Medis",
        "dokter" to "Medis",
        "mitologi" to "Mitologi",
        "myth" to "Mitologi",
        "goddess" to "Mitologi",
        "dewi" to "Mitologi",
        "aphrodite" to "Mitologi",
        "winter" to "Musim Dingin",
        "snow" to "Musim Dingin",
        "salju" to "Musim Dingin",
        "cryo" to "Musim Dingin",
        "pantai" to "Pantai",
        "beach" to "Pantai",
        "bikini" to "Pantai",
        "swimsuit" to "Pantai",
        "summer" to "Pantai",
        "romantis" to "Romantis",
        "romantic" to "Romantis",
        "wedding" to "Romantis",
        "nikah" to "Romantis",
        "pengantin" to "Romantis",
        "bridal" to "Romantis",
        "cyber" to "Sci-Fi",
        "futuristic" to "Sci-Fi",
        "armor" to "Sci-Fi",
        "mecha" to "Sci-Fi",
        "seragam" to "Seragam",
        "uniform" to "Seragam",
        "polisi" to "Seragam",
        "police" to "Seragam",
        "tactical" to "Seragam",
        "taktis" to "Seragam",
        "militer" to "Seragam",
        "military" to "Seragam",
        "sihir" to "Sihir",
        "magic" to "Sihir",
        "witch" to "Sihir",
        "penyihir" to "Sihir",
        "mage" to "Sihir",
        "street" to "Street",
        "streetwear" to "Street",
        "tomboy" to "Street",
        "sneaker" to "Street",
        "tradisional" to "Tradisional",
        "traditional" to "Tradisional",
        "kimono" to "Tradisional",
        "yukata" to "Tradisional",
        "qipao" to "Tradisional",
        "cheongsam" to "Tradisional",
        "sakura" to "Tradisional",
        "fantasi" to "Fantasi",
        "fantasy" to "Fantasi",
        "dragon" to "Fantasi",
        "naga" to "Fantasi",
        "angel" to "Fantasi",
        "malaikat" to "Fantasi",
        "succubus" to "Dark Fantasy",
        "demon" to "Dark Fantasy",
        "gelap" to "Dark Fantasy",
    )

    data class GenreDetection(
        val genre: String,
        val reason: String,
    )

    sealed class DetectionResult {
        data class Success(val detection: GenreDetection) : DetectionResult()
        data class Error(val message: String) : DetectionResult()
    }

    /**
     * Maps raw AI text or persisted values strictly to one of the 19 supported genres.
     * Returns null when the input is blank, "Kustom", or unrecognized.
     */
    fun normalizeGenre(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim()
            .removePrefix("\"")
            .removeSuffix("\"")
            .replace(Regex("\\s+"), " ")
        val lower = cleaned.lowercase(Locale.ROOT)
        if (lower == "kustom" || lower == "custom") return null
        byLowercase[lower]?.let { return it }
        return genreAliases.firstOrNull { (token, _) ->
            lower == token || Regex("\\b${Regex.escape(token)}\\b").containsMatchIn(lower)
        }?.second
    }

    /**
     * Parses either a strict JSON object {"genre":"...","reason":"..."} or a plain-text reply.
     */
    fun parseGenreResponse(rawText: String): GenreDetection? {
        val trimmed = rawText.trim()
        if (trimmed.isBlank()) return null
        val jsonBody = extractJsonObject(trimmed)
        if (jsonBody != null) {
            val rawGenre = extractStringField(jsonBody, "genre")
            val rawReason = extractStringField(jsonBody, "reason").orEmpty()
            val mapped = normalizeGenre(rawGenre)
            if (mapped != null) {
                return GenreDetection(
                    genre = mapped,
                    reason = rawReason.ifBlank { "Cocok dengan gaya visual pada card model sheet." },
                )
            }
        }
        val direct = normalizeGenre(trimmed) ?: return null
        return GenreDetection(
            genre = direct,
            reason = "Cocok dengan gaya visual pada card model sheet.",
        )
    }

    private fun extractJsonObject(raw: String): String? {
        val stripped = raw
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = stripped.indexOf('{')
        val end = stripped.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return stripped.substring(start, end + 1)
    }

    private fun extractStringField(json: String, field: String): String? {
        val regex = Regex(""""${Regex.escape(field)}"\s*:\s*"((?:\\.|[^"\\])*)"""")
        val match = regex.find(json) ?: return null
        return match.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
            .replace("\\n", " ")
            .trim()
    }

    suspend fun detectGenreFromCardSheet(
        context: Context,
        cardSheetUri: Uri,
        serverUrl: String,
        apiKey: String,
        modelName: String,
        apiClient: NineRouterApiClient = NineRouterApiClient(),
    ): DetectionResult = withContext(Dispatchers.IO) {
        if (serverUrl.isBlank() || modelName.isBlank()) {
            return@withContext DetectionResult.Error(
                "Server atau model AI belum dikonfigurasi di Pengaturan. Pilih genre secara manual di bawah.",
            )
        }
        val dataUrl = runCatching { encodeImageAsDataUrl(context, cardSheetUri) }.getOrNull()
            ?: return@withContext DetectionResult.Error(
                "Gagal membaca gambar card model sheet untuk dianalisis.",
            )

        val genreListText = SUPPORTED_GENRES.joinToString(", ")
        val prompt = """
            Analisis gambar card model sheet ini dan tentukan SATU genre paling cocok dari daftar berikut:
            $genreListText

            Dilarang menjawab "Kustom" atau genre di luar daftar.
            Jawab HANYA JSON valid dengan format:
            {"genre":"<nama genre persis dari daftar>","reason":"<alasan singkat 1 kalimat bahasa Indonesia>"}
        """.trimIndent()

        val fakeItem = HermesFileItem(
            documentId = "card_sheet_genre_probe",
            uri = cardSheetUri,
            name = "card_sheet.jpg",
            mimeType = "image/jpeg",
            sizeBytes = dataUrl.length.toLong(),
            lastModified = System.currentTimeMillis(),
            isDirectory = false,
            category = HermesFileCategory.IMAGE,
        )
        val attachment = PreparedAttachment.ImageUrlsAttachment(
            item = fakeItem,
            dataUrls = listOf(dataUrl),
            isPdf = false,
            notice = null,
        )
        val messages = listOf(
            OutgoingChatMessage(
                role = "system",
                text = "Kamu adalah pengklasifikasi genre tema visual. Pilih tepat satu genre dari daftar yang diberikan.",
            ),
            OutgoingChatMessage(
                role = "user",
                text = prompt,
                attachments = listOf(attachment),
            ),
        )

        val result = apiClient.sendChatCompletion(
            baseUrl = serverUrl,
            apiKey = apiKey,
            model = modelName,
            messages = messages,
            maxTokens = 256,
        )
        result.fold(
            onSuccess = { completion ->
                val parsed = parseGenreResponse(completion.text)
                if (parsed != null) {
                    DetectionResult.Success(parsed)
                } else {
                    DetectionResult.Error(
                        "Respons AI tidak cocok dengan 19 genre tema. Silakan pilih genre atau coba lagi.",
                    )
                }
            },
            onFailure = { err ->
                DetectionResult.Error(
                    "Gagal menganalisis otomatis (${err.message ?: "server tidak terhubung"}). Kamu bisa mencoba lagi atau memilih genre di bawah.",
                )
            },
        )
    }

    private fun encodeImageAsDataUrl(context: Context, uri: Uri): String? {
        val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (rawBytes.isEmpty()) return null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
        val maxDim = 768
        var sample = 1
        while (bounds.outWidth / sample > maxDim * 2 || bounds.outHeight / sample > maxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts) ?: return null
        val scaled = scaleDownIfNeeded(decoded, maxDim)
        val out = ByteArrayOutputStream(32 * 1024)
        scaled.compress(Bitmap.CompressFormat.JPEG, 82, out)
        if (scaled !== decoded) scaled.recycle()
        decoded.recycle()
        val b64 = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        return "data:image/jpeg;base64,$b64"
    }

    private fun scaleDownIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
        val w = src.width
        val h = src.height
        val longest = maxOf(w, h)
        if (longest <= maxDim) return src
        val ratio = maxDim.toFloat() / longest.toFloat()
        val tw = (w * ratio).toInt().coerceAtLeast(1)
        val th = (h * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(src, tw, th, true)
    }
}
