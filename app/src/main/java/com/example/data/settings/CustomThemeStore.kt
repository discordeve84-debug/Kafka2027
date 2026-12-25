package com.example.data.settings

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.util.Locale
import java.util.Properties
import java.util.UUID
import java.util.zip.ZipInputStream

/**
 * Storage and safe importer for custom user-built theme packs created inside
 * the "Theme Build" menu. Stores packs in app-internal storage without editing
 * bundled HTML files, with strict ZIP path-traversal protection and magic-byte
 * image validation.
 */
object CustomThemeStore {
    private const val PREFS_NAME = "aisaya_custom_themes"
    private const val KEY_ACTIVE_SLUG = "active_custom_theme_slug"
    private const val ROOT_DIR_NAME = "custom_themes"
    private const val META_FILE_NAME = "meta.properties"
    private const val PREVIEW_STAGE_DIR_NAME = ".preview_stage"
    private const val CARD_SHEET_FILE_NAME = "card_sheet.img"
    const val SLOT_CARD_SHEET = "card-sheet"
    const val CUSTOM_MODE_PREFIX = "custom:"
    private val SAFE_SLUG_REGEX = Regex("^[a-z0-9][a-z0-9_-]{0,63}$")

    private const val MAX_ZIP_ENTRIES = 64
    private const val MAX_SINGLE_FILE_BYTES = 20L * 1024L * 1024L
    private const val MAX_TOTAL_UNPACKED_BYTES = 80L * 1024L * 1024L

    enum class Slot(
        val slotKey: String,
        val expectedFileName: String,
        val targetFileName: String,
        val label: String,
        val recommendedSize: String,
    ) {
        ALL(
            slotKey = HomeThemeAssetResponder.SLOT_BG_HOME,
            expectedFileName = "Semua menu.png",
            targetFileName = "all.img",
            label = "Semua menu (background global)",
            recommendedSize = "941×1672",
        ),
        NAV(
            slotKey = "drawer",
            expectedFileName = "Navigation drawer.png",
            targetFileName = "nav.img",
            label = "Navigation drawer",
            recommendedSize = "941×1672",
        ),
        HERO_1(
            slotKey = HomeThemeAssetResponder.SLOT_HERO_1,
            expectedFileName = "Kartu diatas hitung mundur 1.png",
            targetFileName = "hero1.img",
            label = "Kartu atas hitung mundur 1",
            recommendedSize = "1672×941",
        ),
        HERO_2(
            slotKey = HomeThemeAssetResponder.SLOT_HERO_2,
            expectedFileName = "Kartu diatas hitung mundur 2.png",
            targetFileName = "hero2.img",
            label = "Kartu atas hitung mundur 2",
            recommendedSize = "1672×941",
        ),
        CARD_1(
            slotKey = HomeThemeAssetResponder.SLOT_CARD_1,
            expectedFileName = "Kartu disamping terakhir dibuka + horoskop 1.png",
            targetFileName = "card1.img",
            label = "Kartu samping & horoskop 1",
            recommendedSize = "941×1672",
        ),
        CARD_2(
            slotKey = HomeThemeAssetResponder.SLOT_CARD_2,
            expectedFileName = "Kartu disamping terakhir dibuka + horoskop 2.png",
            targetFileName = "card2.img",
            label = "Kartu samping & horoskop 2",
            recommendedSize = "941×1672",
        ),
        ;

        companion object {
            private val byNormalizedName = entries.associateBy { normalizeName(it.expectedFileName) }

            fun matchByFileName(rawName: String?): Slot? {
                if (rawName.isNullOrBlank()) return null
                val base = rawName.substringAfterLast('/').substringAfterLast('\\')
                return byNormalizedName[normalizeName(base)]
            }

            fun bySlotKey(slotKey: String): Slot? = when (slotKey) {
                HomeThemeAssetResponder.SLOT_BG_HOME,
                "bg-security",
                "bg-statistik",
                "bg-roleplay",
                "bg-github",
                -> ALL
                "drawer" -> NAV
                HomeThemeAssetResponder.SLOT_HERO_1 -> HERO_1
                HomeThemeAssetResponder.SLOT_HERO_2 -> HERO_2
                HomeThemeAssetResponder.SLOT_CARD_1 -> CARD_1
                HomeThemeAssetResponder.SLOT_CARD_2 -> CARD_2
                else -> null
            }

            private fun normalizeName(raw: String): String =
                raw.trim().replace(Regex("\\s+"), " ").lowercase(Locale.ROOT)
        }
    }

    data class CustomThemePack(
        val slug: String,
        val name: String,
        val genre: String,
        val createdAtMs: Long,
        val previewFile: File,
        val cardSheetFile: File,
        val dir: File,
    )

    data class StagedPreviewPack(
        val dir: File,
        val suggestedName: String,
        val versionStamp: Long,
    )

    sealed class StageResult {
        data class Success(val staged: StagedPreviewPack) : StageResult()
        data class Failure(val details: ImportResult.Failure) : StageResult()
    }

    data class NamedImageInput(
        val fileName: String,
        val openStream: () -> InputStream?,
    )

    sealed class ImportResult {
        data class Success(val pack: CustomThemePack) : ImportResult()
        data class Failure(
            val summary: String,
            val missingFiles: List<String> = emptyList(),
            val invalidFiles: List<String> = emptyList(),
            val rejectedPaths: List<String> = emptyList(),
            val corruptFiles: List<String> = emptyList(),
        ) : ImportResult() {
            fun formatDetails(): String {
                val sections = mutableListOf(summary)
                if (rejectedPaths.isNotEmpty()) {
                    sections += "Path ZIP ditolak:\n• " + rejectedPaths.joinToString("\n• ")
                }
                if (missingFiles.isNotEmpty()) {
                    sections += "File kurang:\n• " + missingFiles.joinToString("\n• ")
                }
                if (invalidFiles.isNotEmpty()) {
                    sections += "Nama file tidak dikenali:\n• " + invalidFiles.joinToString("\n• ")
                }
                if (corruptFiles.isNotEmpty()) {
                    sections += "File rusak / bukan gambar valid:\n• " + corruptFiles.joinToString("\n• ")
                }
                return sections.joinToString("\n\n")
            }
        }
    }

    fun rootDir(context: Context): File = File(context.filesDir, ROOT_DIR_NAME)

    fun isCustomModeId(raw: String?): Boolean =
        raw?.trim()?.startsWith(CUSTOM_MODE_PREFIX, ignoreCase = true) == true

    fun extractCustomSlug(raw: String?): String? {
        if (!isCustomModeId(raw)) return null
        val slug = raw!!.trim().substring(CUSTOM_MODE_PREFIX.length).trim().lowercase(Locale.ROOT)
        return slug.takeIf { isSafeSlug(it) }
    }

    internal fun isSafeSlug(slug: String?): Boolean =
        !slug.isNullOrBlank() && SAFE_SLUG_REGEX.matches(slug)

    fun customModeIdFor(slug: String): String = "$CUSTOM_MODE_PREFIX$slug"

    fun getActiveSlug(context: Context): String? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val slug = prefs.getString(KEY_ACTIVE_SLUG, null)?.takeIf { isSafeSlug(it) } ?: return null
        val packDir = File(rootDir(context), slug)
        return slug.takeIf { isCompletePackDir(packDir) }
    }

    fun getActiveCustomThemeId(context: Context): String =
        getActiveSlug(context)?.let(::customModeIdFor).orEmpty()

    fun getPackName(context: Context, slug: String): String? {
        if (!isSafeSlug(slug)) return null
        val dir = File(rootDir(context), slug)
        if (!isCompletePackDir(dir)) return null
        return readPackMeta(dir).name
    }

    fun setActiveSlug(context: Context, slug: String?): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val clean = slug?.trim()?.takeIf { it.isNotEmpty() }
        if (clean != null && (!isSafeSlug(clean) || !isCompletePackDir(File(rootDir(context), clean)))) {
            return false
        }
        val ok = prefs.edit().putString(KEY_ACTIVE_SLUG, clean).commit()
        HomeThemeAssetResponder.evictCache()
        return ok
    }

    fun clearActiveCustomTheme(context: Context) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_ACTIVE_SLUG)
            .commit()
        HomeThemeAssetResponder.evictCache()
    }

    fun toThemeListJson(context: Context): String = toThemeListJson(rootDir(context))

    internal fun toThemeListJson(root: File): String {
        val packs = listPacks(root)
        if (packs.isEmpty()) return "[]"
        val sb = StringBuilder("[")
        packs.forEachIndexed { idx, pack ->
            if (idx > 0) sb.append(',')
            val cardFile = resolveSlotFile(root, pack.slug, SLOT_CARD_SHEET)
            val bgFile = File(pack.dir, Slot.ALL.targetFileName)
            val cardStamp = cardFile?.lastModified() ?: 0L
            val bgStamp = bgFile.lastModified()
            val cardUrl = HomeThemeAssetResponder.customCardUrlFor(pack.slug, cardStamp)
            val bgUrl = HomeThemeAssetResponder.customBgUrlFor(pack.slug, bgStamp)
            val safeGenre = ThemeGenreClassifier.normalizeGenre(pack.genre)
                ?: ThemeGenreClassifier.FALLBACK_DEFAULT_GENRE
            sb.append('{')
                .append("\"slug\":").append(jsonQuote(pack.slug)).append(',')
                .append("\"name\":").append(jsonQuote(pack.name)).append(',')
                .append("\"genre\":").append(jsonQuote(safeGenre)).append(',')
                .append("\"cardUrl\":").append(jsonQuote(cardUrl)).append(',')
                .append("\"bgUrl\":").append(jsonQuote(bgUrl))
                .append('}')
        }
        sb.append(']')
        return sb.toString()
    }

    private fun jsonQuote(value: String): String {
        val out = StringBuilder(value.length + 2)
        out.append('"')
        for (ch in value) {
            when (ch) {
                '"' -> out.append("\\\"")
                '\\' -> out.append("\\\\")
                '\b' -> out.append("\\b")
                '\u000C' -> out.append("\\f")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                '\t' -> out.append("\\t")
                else -> if (ch < ' ') {
                    out.append(String.format(Locale.ROOT, "\\u%04x", ch.code))
                } else {
                    out.append(ch)
                }
            }
        }
        out.append('"')
        return out.toString()
    }

    fun resolveActiveSlotFile(context: Context, slotKey: String): File? {
        val slug = getActiveSlug(context) ?: return null
        return resolveSlotFile(rootDir(context), slug, slotKey)
    }

    fun resolveStagedSlotFile(context: Context, slotKey: String): File? =
        resolveStagedSlotFile(rootDir(context), slotKey)

    internal fun resolveStagedSlotFile(root: File, slotKey: String): File? {
        val stageDir = File(root, PREVIEW_STAGE_DIR_NAME)
        val slot = Slot.bySlotKey(slotKey) ?: return null
        val file = File(stageDir, slot.targetFileName)
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    fun clearStagedPreview(context: Context) {
        val stageDir = File(rootDir(context), PREVIEW_STAGE_DIR_NAME)
        if (stageDir.exists()) stageDir.deleteRecursively()
    }

    internal fun resolveSlotFile(root: File, slug: String, slotKey: String): File? {
        if (!isSafeSlug(slug)) return null
        val packDir = File(root, slug)
        if (slotKey == SLOT_CARD_SHEET) {
            val cardSheet = File(packDir, CARD_SHEET_FILE_NAME)
            if (cardSheet.isFile && cardSheet.length() > 0L) return cardSheet
            val fallback = File(packDir, Slot.HERO_1.targetFileName)
            return fallback.takeIf { it.isFile && it.length() > 0L }
        }
        val slot = Slot.bySlotKey(slotKey) ?: return null
        val file = File(packDir, slot.targetFileName)
        return file.takeIf { it.isFile && it.length() > 0L }
    }

    fun listPacks(context: Context): List<CustomThemePack> = listPacks(rootDir(context))

    internal fun listPacks(root: File): List<CustomThemePack> {
        val dirs = root.listFiles() ?: return emptyList()
        return dirs.asSequence()
            .filter { it.isDirectory && !it.name.startsWith(".") && isCompletePackDir(it) }
            .map { dir -> readPackMeta(dir) }
            .sortedByDescending { it.createdAtMs }
            .toList()
    }

    fun deletePack(context: Context, slug: String): Boolean {
        if (getActiveSlug(context) == slug) {
            clearActiveCustomTheme(context)
        }
        val dir = File(rootDir(context), slug)
        return if (dir.exists()) dir.deleteRecursively() else true
    }

    fun detectMimeType(file: File): String {
        val header = ByteArray(12)
        val n = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
        return detectMimeFromHeader(header, n) ?: "application/octet-stream"
    }

    internal fun detectMimeFromHeader(header: ByteArray, length: Int): String? {
        if (length >= 8 &&
            header[0] == 0x89.toByte() &&
            header[1] == 0x50.toByte() &&
            header[2] == 0x4E.toByte() &&
            header[3] == 0x47.toByte() &&
            header[4] == 0x0D.toByte() &&
            header[5] == 0x0A.toByte() &&
            header[6] == 0x1A.toByte() &&
            header[7] == 0x0A.toByte()
        ) return "image/png"
        if (length >= 3 &&
            header[0] == 0xFF.toByte() &&
            header[1] == 0xD8.toByte() &&
            header[2] == 0xFF.toByte()
        ) return "image/jpeg"
        if (length >= 12 &&
            header[0] == 'R'.code.toByte() &&
            header[1] == 'I'.code.toByte() &&
            header[2] == 'F'.code.toByte() &&
            header[3] == 'F'.code.toByte() &&
            header[8] == 'W'.code.toByte() &&
            header[9] == 'E'.code.toByte() &&
            header[10] == 'B'.code.toByte() &&
            header[11] == 'P'.code.toByte()
        ) return "image/webp"
        return null
    }

    fun stageFromZipUri(context: Context, zipUri: Uri): StageResult {
        val suggestedName = (queryDisplayName(context, zipUri) ?: "Tema Baru")
            .removeSuffix(".zip")
            .removeSuffix(".ZIP")
            .trim()
            .ifBlank { "Tema Baru" }
        val stream = runCatching { context.contentResolver.openInputStream(zipUri) }.getOrNull()
            ?: return StageResult.Failure(ImportResult.Failure("Tidak dapat membuka file ZIP yang dipilih."))
        return stream.use { stageFromZip(rootDir(context), suggestedName, it) }
    }

    fun stageFromImageUris(context: Context, uris: List<Uri>): StageResult {
        if (uris.isEmpty()) {
            return StageResult.Failure(
                ImportResult.Failure(
                    summary = "Belum ada gambar yang dipilih.",
                    missingFiles = Slot.entries.map { it.expectedFileName },
                ),
            )
        }
        val sources = uris.map { uri ->
            NamedImageInput(
                fileName = queryDisplayName(context, uri) ?: uri.lastPathSegment.orEmpty(),
                openStream = { runCatching { context.contentResolver.openInputStream(uri) }.getOrNull() },
            )
        }
        return stageFromImages(rootDir(context), "Tema Baru", sources)
    }

    internal fun stageFromZip(root: File, suggestedName: String, zipStream: InputStream): StageResult {
        val temp = File(root, ".stage_tmp_${UUID.randomUUID()}")
        if (!temp.mkdirs()) {
            return StageResult.Failure(ImportResult.Failure("Gagal menyiapkan folder pratinjau."))
        }
        return try {
            val validation = extractZipToDir(zipStream, temp)
            if (validation != null) {
                return StageResult.Failure(validation)
            }
            moveDirToPreviewStage(root, temp, suggestedName)
        } catch (e: Exception) {
            StageResult.Failure(ImportResult.Failure("Gagal membaca ZIP: ${e.message ?: "format tidak valid"}."))
        } finally {
            if (temp.exists()) temp.deleteRecursively()
        }
    }

    internal fun stageFromImages(root: File, suggestedName: String, sources: List<NamedImageInput>): StageResult {
        val temp = File(root, ".stage_tmp_${UUID.randomUUID()}")
        if (!temp.mkdirs()) {
            return StageResult.Failure(ImportResult.Failure("Gagal menyiapkan folder pratinjau."))
        }
        return try {
            val validation = extractImagesToDir(sources, temp)
            if (validation != null) {
                return StageResult.Failure(validation)
            }
            moveDirToPreviewStage(root, temp, suggestedName)
        } catch (e: Exception) {
            StageResult.Failure(ImportResult.Failure("Gagal memproses gambar: ${e.message ?: "kesalahan tidak dikenal"}."))
        } finally {
            if (temp.exists()) temp.deleteRecursively()
        }
    }

    private fun moveDirToPreviewStage(root: File, temp: File, suggestedName: String): StageResult {
        val stageDir = File(root, PREVIEW_STAGE_DIR_NAME)
        if (stageDir.exists()) stageDir.deleteRecursively()
        if (!temp.renameTo(stageDir)) {
            return StageResult.Failure(ImportResult.Failure("Gagal memindahkan gambar ke pratinjau."))
        }
        return StageResult.Success(
            StagedPreviewPack(
                dir = stageDir,
                suggestedName = suggestedName.trim().ifBlank { "Tema Baru" },
                versionStamp = System.currentTimeMillis(),
            ),
        )
    }

    fun commitStagedPack(
        context: Context,
        displayName: String,
        genre: String,
        cardSheetUri: Uri,
    ): ImportResult {
        val cardStream = runCatching { context.contentResolver.openInputStream(cardSheetUri) }.getOrNull()
            ?: return ImportResult.Failure("Tidak dapat membaca gambar card model sheet.")
        return cardStream.use {
            commitStagedPack(
                root = rootDir(context),
                displayName = displayName,
                genre = genre,
                cardSheetStream = it,
            )
        }
    }

    internal fun commitStagedPack(
        root: File,
        displayName: String,
        genre: String,
        cardSheetStream: InputStream,
    ): ImportResult {
        val cleanName = displayName.trim()
        if (cleanName.isBlank()) {
            return ImportResult.Failure("Nama theme wajib diisi.")
        }
        val cleanGenre = ThemeGenreClassifier.normalizeGenre(genre)
            ?: return ImportResult.Failure("Genre tidak valid. Pilih salah satu dari 19 genre tema yang tersedia.")
        val stageDir = File(root, PREVIEW_STAGE_DIR_NAME)
        if (!isCompletePackDir(stageDir)) {
            return ImportResult.Failure("Pratinjau belum siap atau 6 gambar tema belum lengkap.")
        }
        val cardTarget = File(stageDir, CARD_SHEET_FILE_NAME)
        val written = copyBounded(cardSheetStream, cardTarget, MAX_SINGLE_FILE_BYTES)
        if (written < 0L) {
            cardTarget.delete()
            return ImportResult.Failure("Card model sheet melebihi batas 20 MB.")
        }
        if (!isValidImageFile(cardTarget)) {
            cardTarget.delete()
            return ImportResult.Failure("Card model sheet bukan file gambar yang valid (PNG/JPG/WEBP).")
        }
        val slug = toSlug(cleanName)
        val result = finalizePack(root, slug, cleanName, cleanGenre, stageDir)
        if (result is ImportResult.Success && stageDir.exists()) {
            stageDir.deleteRecursively()
        }
        return result
    }

    fun importFromZipUri(context: Context, customName: String, zipUri: Uri): ImportResult {
        val rawName = customName.trim().ifBlank {
            (queryDisplayName(context, zipUri) ?: "Tema Baru")
                .removeSuffix(".zip")
                .removeSuffix(".ZIP")
                .trim()
                .ifBlank { "Tema Baru" }
        }
        val stream = runCatching { context.contentResolver.openInputStream(zipUri) }.getOrNull()
            ?: return ImportResult.Failure("Tidak dapat membuka file ZIP yang dipilih.")
        return stream.use { importFromZip(rootDir(context), rawName, it) }
    }

    fun importFromImageUris(context: Context, customName: String, uris: List<Uri>): ImportResult {
        if (uris.isEmpty()) {
            return ImportResult.Failure(
                summary = "Belum ada gambar yang dipilih.",
                missingFiles = Slot.entries.map { it.expectedFileName },
            )
        }
        val name = customName.trim().ifBlank { "Tema Baru" }
        val sources = uris.map { uri ->
            NamedImageInput(
                fileName = queryDisplayName(context, uri) ?: uri.lastPathSegment.orEmpty(),
                openStream = { runCatching { context.contentResolver.openInputStream(uri) }.getOrNull() },
            )
        }
        return importFromImages(rootDir(context), name, sources)
    }

    internal fun importFromZip(
        root: File,
        displayName: String,
        zipStream: InputStream,
        genre: String = ThemeGenreClassifier.FALLBACK_DEFAULT_GENRE,
    ): ImportResult {
        val cleanName = displayName.trim().ifBlank { "Tema Baru" }
        val slug = toSlug(cleanName)
        val staging = File(root, ".staging_${slug}_${UUID.randomUUID()}")
        if (!staging.mkdirs()) {
            return ImportResult.Failure("Gagal menyiapkan folder sementara penyimpanan internal.")
        }
        try {
            val validation = extractZipToDir(zipStream, staging)
            if (validation != null) return validation
            return finalizePack(root, slug, cleanName, genre, staging)
        } catch (e: Exception) {
            return ImportResult.Failure("Gagal membaca ZIP: ${e.message ?: "format tidak valid"}.")
        } finally {
            if (staging.exists()) staging.deleteRecursively()
        }
    }

    private fun extractZipToDir(zipStream: InputStream, staging: File): ImportResult.Failure? {
        val canonicalRoot = staging.canonicalFile
        val canonicalPrefix = canonicalRoot.path + File.separator
        val matched = LinkedHashSet<Slot>()
        val invalid = mutableListOf<String>()
        val rejected = mutableListOf<String>()
        val corrupt = mutableListOf<String>()
        var count = 0
        var total = 0L

        ZipInputStream(zipStream).use { zis ->
            while (true) {
                val entry = zis.nextEntry ?: break
                val entryName = entry.name
                if (++count > MAX_ZIP_ENTRIES) {
                    return ImportResult.Failure("ZIP ditolak: terlalu banyak file (maksimal $MAX_ZIP_ENTRIES).")
                }
                if (!isSafeZipEntryPath(canonicalRoot, canonicalPrefix, entryName)) {
                    rejected += entryName
                    zis.closeEntry()
                    continue
                }
                if (entry.isDirectory) {
                    zis.closeEntry()
                    continue
                }
                val base = entryName.substringAfterLast('/').substringAfterLast('\\')
                if (entryName.startsWith("__MACOSX/") || base.equals(".DS_Store", ignoreCase = true)) {
                    zis.closeEntry()
                    continue
                }
                val slot = Slot.matchByFileName(base)
                if (slot == null) {
                    invalid += base
                    zis.closeEntry()
                    continue
                }
                val out = File(canonicalRoot, slot.targetFileName)
                val written = copyBounded(zis, out, MAX_SINGLE_FILE_BYTES)
                zis.closeEntry()
                if (written < 0L) {
                    out.delete()
                    corrupt += "$base (melebihi batas 20 MB)"
                    continue
                }
                total += written
                if (total > MAX_TOTAL_UNPACKED_BYTES) {
                    return ImportResult.Failure("ZIP ditolak: ukuran hasil ekstrak melebihi 80 MB.")
                }
                if (!isValidImageFile(out)) {
                    out.delete()
                    corrupt += base
                    continue
                }
                matched += slot
            }
        }

        if (rejected.isNotEmpty()) {
            return ImportResult.Failure(
                summary = "ZIP ditolak demi keamanan karena ada path keluar dari folder tujuan.",
                rejectedPaths = rejected,
                invalidFiles = invalid,
                corruptFiles = corrupt,
            )
        }
        val missing = Slot.entries.filterNot { matched.contains(it) }.map { it.expectedFileName }
        if (missing.isNotEmpty() || invalid.isNotEmpty() || corrupt.isNotEmpty()) {
            return ImportResult.Failure(
                summary = "Paket tema belum lengkap atau ada nama file salah. Tidak ada perubahan diterapkan.",
                missingFiles = missing,
                invalidFiles = invalid,
                corruptFiles = corrupt,
            )
        }
        return null
    }

    internal fun importFromImages(
        root: File,
        displayName: String,
        sources: List<NamedImageInput>,
        genre: String = ThemeGenreClassifier.FALLBACK_DEFAULT_GENRE,
    ): ImportResult {
        val cleanName = displayName.trim().ifBlank { "Tema Baru" }
        val slug = toSlug(cleanName)
        val staging = File(root, ".staging_${slug}_${UUID.randomUUID()}")
        if (!staging.mkdirs()) {
            return ImportResult.Failure("Gagal menyiapkan folder sementara penyimpanan internal.")
        }
        try {
            val validation = extractImagesToDir(sources, staging)
            if (validation != null) return validation
            return finalizePack(root, slug, cleanName, genre, staging)
        } catch (e: Exception) {
            return ImportResult.Failure("Gagal memproses gambar: ${e.message ?: "kesalahan tidak dikenal"}.")
        } finally {
            if (staging.exists()) staging.deleteRecursively()
        }
    }

    private fun extractImagesToDir(sources: List<NamedImageInput>, staging: File): ImportResult.Failure? {
        val matched = LinkedHashSet<Slot>()
        val invalid = mutableListOf<String>()
        val corrupt = mutableListOf<String>()
        var total = 0L

        for (src in sources) {
            val base = src.fileName.substringAfterLast('/').substringAfterLast('\\')
            val slot = Slot.matchByFileName(base)
            if (slot == null) {
                invalid += base.ifBlank { "(tanpa nama)" }
                continue
            }
            val stream = src.openStream()
            if (stream == null) {
                corrupt += base
                continue
            }
            val out = File(staging, slot.targetFileName)
            val written = stream.use { copyBounded(it, out, MAX_SINGLE_FILE_BYTES) }
            if (written < 0L) {
                out.delete()
                corrupt += "$base (melebihi batas 20 MB)"
                continue
            }
            total += written
            if (total > MAX_TOTAL_UNPACKED_BYTES) {
                return ImportResult.Failure("Total ukuran gambar melebihi batas 80 MB.")
            }
            if (!isValidImageFile(out)) {
                out.delete()
                corrupt += base
                continue
            }
            matched += slot
        }
        val missing = Slot.entries.filterNot { matched.contains(it) }.map { it.expectedFileName }
        if (missing.isNotEmpty() || invalid.isNotEmpty() || corrupt.isNotEmpty()) {
            return ImportResult.Failure(
                summary = "Gambar belum lengkap atau ada nama file salah. Tidak ada perubahan diterapkan.",
                missingFiles = missing,
                invalidFiles = invalid,
                corruptFiles = corrupt,
            )
        }
        return null
    }

    internal fun isSafeZipEntryPath(canonicalRoot: File, canonicalPrefix: String, entryName: String): Boolean {
        if (entryName.isBlank() || entryName.indexOf('\u0000') >= 0) return false
        if (entryName.startsWith("/") || entryName.startsWith("\\")) return false
        if (entryName.length >= 2 && entryName[1] == ':' && entryName[0].isLetter()) return false
        val normalized = entryName.replace('\\', '/')
        if (normalized.split('/').any { it == ".." }) return false
        val candidate = runCatching { File(canonicalRoot, normalized).canonicalFile }.getOrNull() ?: return false
        return candidate.path == canonicalRoot.path || candidate.path.startsWith(canonicalPrefix)
    }

    private fun finalizePack(
        root: File,
        slug: String,
        name: String,
        genre: String,
        staging: File,
    ): ImportResult {
        val cleanGenre = ThemeGenreClassifier.normalizeGenre(genre)
            ?: ThemeGenreClassifier.FALLBACK_DEFAULT_GENRE
        val now = System.currentTimeMillis()
        val props = Properties().apply {
            setProperty("slug", slug)
            setProperty("name", name)
            setProperty("genre", cleanGenre)
            setProperty("createdAtMs", now.toString())
        }
        File(staging, META_FILE_NAME).bufferedWriter(Charsets.UTF_8).use { writer ->
            props.store(writer, null)
        }

        val target = File(root, slug)
        val backup = File(root, ".backup_${slug}_${UUID.randomUUID()}")
        val hadPrev = target.exists()
        if (hadPrev && !target.renameTo(backup)) {
            return ImportResult.Failure("Gagal memperbarui paket tema lama.")
        }
        if (!staging.renameTo(target)) {
            if (hadPrev && backup.exists()) backup.renameTo(target)
            return ImportResult.Failure("Gagal menyimpan paket tema ke penyimpanan internal.")
        }
        if (backup.exists()) backup.deleteRecursively()
        return ImportResult.Success(readPackMeta(target))
    }

    private fun isCompletePackDir(dir: File): Boolean =
        dir.isDirectory && Slot.entries.all { slot ->
            val f = File(dir, slot.targetFileName)
            f.isFile && f.length() > 0L
        }

    private fun readPackMeta(dir: File): CustomThemePack {
        val metaFile = File(dir, META_FILE_NAME)
        val props = Properties()
        if (metaFile.isFile) {
            runCatching {
                metaFile.bufferedReader(Charsets.UTF_8).use { reader ->
                    props.load(reader)
                }
            }
        }
        val name = props.getProperty("name")?.takeIf { it.isNotBlank() } ?: dir.name
        val genre = ThemeGenreClassifier.normalizeGenre(props.getProperty("genre"))
            ?: ThemeGenreClassifier.FALLBACK_DEFAULT_GENRE
        val created = props.getProperty("createdAtMs")?.toLongOrNull() ?: dir.lastModified()
        val cardSheet = File(dir, CARD_SHEET_FILE_NAME).takeIf { it.isFile && it.length() > 0L }
            ?: File(dir, Slot.HERO_1.targetFileName)
        return CustomThemePack(
            slug = dir.name,
            name = name,
            genre = genre,
            createdAtMs = created,
            previewFile = File(dir, Slot.ALL.targetFileName),
            cardSheetFile = cardSheet,
            dir = dir,
        )
    }

    private fun toSlug(raw: String): String {
        val clean = raw.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        return clean.ifBlank { "tema_${System.currentTimeMillis()}" }.take(40)
    }

    private fun copyBounded(input: InputStream, target: File, maxBytes: Long): Long {
        var total = 0L
        val buf = ByteArray(16 * 1024)
        FileOutputStream(target).use { out ->
            while (true) {
                val read = input.read(buf)
                if (read == -1) break
                total += read
                if (total > maxBytes) return -1L
                out.write(buf, 0, read)
            }
            out.flush()
        }
        return total
    }

    private fun isValidImageFile(file: File): Boolean {
        if (!file.isFile || file.length() < 12L) return false
        val header = ByteArray(12)
        val n = runCatching { file.inputStream().use { it.read(header) } }.getOrDefault(0)
        return detectMimeFromHeader(header, n) != null
    }

    private fun queryDisplayName(context: Context, uri: Uri): String? = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) c.getString(idx) else null
            } else null
        }
    }.getOrNull()
}
