package com.example.data.files

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import kotlin.math.max
import kotlin.math.roundToInt

class HermesFileRepository(private val context: Context) {

    companion object {
        const val MAX_TEXT_CHARS = 100_000
        const val MAX_IMAGE_SIDE_PX = 1600
        const val MAX_PDF_PAGES = 5
        const val TERMUX_DOCUMENTS_AUTHORITY = "com.termux.documents"
        const val TERMUX_HOME_PATH = "/data/data/com.termux/files/home"
        const val TERMUX_HERMES_PATH = "/data/data/com.termux/files/home/hermes"

        private val TEXT_EXTENSIONS = setOf(
            "txt", "md", "csv", "json", "xml", "html", "htm", "log",
            "py", "js", "kt", "java", "sh", "yaml", "yml", "toml", "ini", "conf",
        )
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "webp")
        private val PDF_EXTENSIONS = setOf("pdf")

        fun buildTermuxInitialUri(path: String): Uri {
            return DocumentsContract.buildDocumentUri(TERMUX_DOCUMENTS_AUTHORITY, path)
        }

        fun isTermuxTreeUri(treeUriString: String?): Boolean {
            if (treeUriString.isNullOrBlank()) return false
            return treeUriString.contains(TERMUX_DOCUMENTS_AUTHORITY, ignoreCase = true)
        }

        fun formatDocumentIdLabel(docId: String): String {
            val trimmed = docId.trim()
            if (trimmed.isBlank()) return "Hermes"
            return when {
                trimmed.startsWith(TERMUX_HOME_PATH) -> trimmed
                trimmed.contains(':') -> {
                    val afterColon = trimmed.substringAfter(':').trim('/')
                    if (afterColon.isNotBlank()) afterColon else "Penyimpanan Internal"
                }
                else -> trimmed.trim('/').ifBlank { "Hermes" }
            }
        }

        fun classifyFile(name: String, mimeType: String, isDirectory: Boolean): HermesFileCategory {
            if (isDirectory) return HermesFileCategory.FOLDER
            val ext = name.substringAfterLast('.', "").lowercase()
            return when {
                ext in TEXT_EXTENSIONS || mimeType.startsWith("text/") -> HermesFileCategory.TEXT
                ext in IMAGE_EXTENSIONS || mimeType in setOf("image/jpeg", "image/png", "image/webp") ->
                    HermesFileCategory.IMAGE
                ext in PDF_EXTENSIONS || mimeType == "application/pdf" -> HermesFileCategory.PDF
                else -> HermesFileCategory.UNSUPPORTED
            }
        }

        fun extractFolderLabel(treeUri: Uri, rootDocumentId: String? = null): String {
            if (!rootDocumentId.isNullOrBlank()) {
                return formatDocumentIdLabel(rootDocumentId)
            }
            return try {
                val docId = DocumentsContract.getTreeDocumentId(treeUri)
                formatDocumentIdLabel(docId)
            } catch (_: Throwable) {
                treeUri.lastPathSegment ?: "Hermes"
            }
        }

        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val kb = 1024.0
            val mb = kb * 1024.0
            return when {
                bytes < kb -> "$bytes B"
                bytes < mb -> String.format("%.1f KB", bytes / kb)
                else -> String.format("%.1f MB", bytes / mb)
            }
        }
    }

    suspend fun listChildren(
        treeUriString: String,
        parentDocumentId: String? = null,
        rootDocumentId: String? = null,
    ): Result<List<HermesFileItem>> = withContext(Dispatchers.IO) {
        try {
            val treeUri = Uri.parse(treeUriString)
            val targetParentId = parentDocumentId
                ?: rootDocumentId?.takeIf { it.isNotBlank() }
                ?: DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, targetParentId)
            val items = mutableListOf<HermesFileItem>()

            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
                DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            )

            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx).orEmpty() else ""
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    if (docId.isBlank() || name.isBlank()) continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    items.add(
                        HermesFileItem(
                            documentId = docId,
                            uri = docUri,
                            name = name,
                            mimeType = mime,
                            sizeBytes = size,
                            lastModified = modified,
                            isDirectory = isDir,
                            category = classifyFile(name, mime, isDir),
                        ),
                    )
                }
            }

            val sorted = items.sortedWith(
                compareByDescending<HermesFileItem> { it.isDirectory }
                    .thenBy { it.name.lowercase() },
            )
            Result.success(sorted)
        } catch (t: SecurityException) {
            Result.failure(Exception("Izin akses folder Hermes tidak tersedia. Silakan pilih ulang di Pengaturan.", t))
        } catch (t: Throwable) {
            Result.failure(Exception(t.localizedMessage ?: "Gagal membaca folder Hermes", t))
        }
    }

    suspend fun indexAllReadableFiles(
        treeUriString: String,
        rootDocumentId: String? = null,
        maxFiles: Int = 300,
    ): List<HermesFileItem> = withContext(Dispatchers.IO) {
        val result = mutableListOf<HermesFileItem>()
        try {
            val treeUri = Uri.parse(treeUriString)
            val rootId = rootDocumentId?.takeIf { it.isNotBlank() }
                ?: DocumentsContract.getTreeDocumentId(treeUri)
            val queue = ArrayDeque<String>()
            queue.add(rootId)
            var visitedDirs = 0

            while (queue.isNotEmpty() && result.size < maxFiles && visitedDirs < 25) {
                val dirId = queue.removeFirst()
                visitedDirs++
                val children = listChildren(treeUriString, dirId, rootDocumentId).getOrNull().orEmpty()
                for (item in children) {
                    if (item.isDirectory) {
                        queue.add(item.documentId)
                    } else {
                        result.add(item)
                        if (result.size >= maxFiles) break
                    }
                }
            }
        } catch (_: Throwable) {
            // Return best-effort file index
        }
        result
    }

    suspend fun prepareAttachment(item: HermesFileItem): PrepareAttachmentOutcome =
        withContext(Dispatchers.IO) {
            when (item.category) {
                HermesFileCategory.FOLDER -> {
                    PrepareAttachmentOutcome.Unsupported("Folder tidak dapat dikirim langsung")
                }
                HermesFileCategory.UNSUPPORTED -> {
                    PrepareAttachmentOutcome.Unsupported("Jenis file belum didukung")
                }
                HermesFileCategory.TEXT -> readTextFile(item)
                HermesFileCategory.IMAGE -> encodeImageFile(item)
                HermesFileCategory.PDF -> renderPdfFile(item)
            }
        }

    private fun readTextFile(item: HermesFileItem): PrepareAttachmentOutcome {
        return try {
            val sb = StringBuilder()
            var truncated = false
            context.contentResolver.openInputStream(item.uri)?.use { stream ->
                InputStreamReader(stream, Charsets.UTF_8).use { reader ->
                    val buffer = CharArray(4096)
                    while (true) {
                        val read = reader.read(buffer)
                        if (read == -1) break
                        val remaining = MAX_TEXT_CHARS - sb.length
                        if (remaining <= 0) {
                            truncated = true
                            break
                        }
                        if (read > remaining) {
                            sb.append(buffer, 0, remaining)
                            truncated = true
                            break
                        } else {
                            sb.append(buffer, 0, read)
                        }
                    }
                }
            } ?: return PrepareAttachmentOutcome.Error("Tidak dapat membuka file ${item.name}")

            val notice = if (truncated) {
                "Isi ${item.name} dipotong karena melebihi batas 100.000 karakter."
            } else {
                null
            }
            PrepareAttachmentOutcome.Success(
                PreparedAttachment.TextAttachment(
                    item = item,
                    textContent = sb.toString(),
                    wasTruncated = truncated,
                    notice = notice,
                ),
            )
        } catch (t: Throwable) {
            PrepareAttachmentOutcome.Error("Gagal membaca ${item.name}: ${t.localizedMessage ?: "Error"}")
        }
    }

    private fun encodeImageFile(item: HermesFileItem): PrepareAttachmentOutcome {
        return try {
            val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(item.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, boundsOpts)
            }
            val origW = boundsOpts.outWidth
            val origH = boundsOpts.outHeight
            if (origW <= 0 || origH <= 0) {
                return PrepareAttachmentOutcome.Error("Gagal membaca gambar ${item.name}")
            }

            var sampleSize = 1
            val longest = max(origW, origH)
            while (longest / sampleSize > MAX_IMAGE_SIDE_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = context.contentResolver.openInputStream(item.uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return PrepareAttachmentOutcome.Error("Gagal memuat gambar ${item.name}")

            val scaled = scaleBitmapIfNeeded(decoded, MAX_IMAGE_SIDE_PX)
            if (scaled !== decoded) decoded.recycle()

            val isPng = item.name.lowercase().endsWith(".png") || item.mimeType == "image/png"
            val format = if (isPng) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val mime = if (isPng) "image/png" else "image/jpeg"
            val quality = if (isPng) 100 else 86

            val baos = ByteArrayOutputStream()
            scaled.compress(format, quality, baos)
            scaled.recycle()

            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
            PrepareAttachmentOutcome.Success(
                PreparedAttachment.ImageUrlsAttachment(
                    item = item,
                    dataUrls = listOf("data:$mime;base64,$b64"),
                    isPdf = false,
                    notice = null,
                ),
            )
        } catch (t: Throwable) {
            PrepareAttachmentOutcome.Error("Gagal memproses gambar ${item.name}: ${t.localizedMessage ?: "Error"}")
        }
    }

    private fun renderPdfFile(item: HermesFileItem): PrepareAttachmentOutcome {
        return try {
            val pfd = context.contentResolver.openFileDescriptor(item.uri, "r")
                ?: return PrepareAttachmentOutcome.Error("Tidak dapat membuka PDF ${item.name}")

            pfd.use { descriptor ->
                PdfRenderer(descriptor).use { renderer ->
                    val totalPages = renderer.pageCount
                    if (totalPages <= 0) {
                        return PrepareAttachmentOutcome.Error("PDF ${item.name} kosong")
                    }
                    val pagesToRender = minOf(totalPages, MAX_PDF_PAGES)
                    val urls = mutableListOf<String>()

                    for (index in 0 until pagesToRender) {
                        renderer.openPage(index).use { page ->
                            val maxDim = max(page.width, page.height).coerceAtLeast(1)
                            val scale = if (maxDim > MAX_IMAGE_SIDE_PX) {
                                MAX_IMAGE_SIDE_PX.toFloat() / maxDim.toFloat()
                            } else {
                                minOf(2.0f, MAX_IMAGE_SIDE_PX.toFloat() / maxDim.toFloat())
                            }
                            val targetW = (page.width * scale).roundToInt().coerceAtLeast(1)
                            val targetH = (page.height * scale).roundToInt().coerceAtLeast(1)

                            val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                            val canvas = Canvas(bitmap)
                            canvas.drawColor(Color.WHITE)
                            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

                            val baos = ByteArrayOutputStream()
                            bitmap.compress(Bitmap.CompressFormat.JPEG, 85, baos)
                            bitmap.recycle()

                            val b64 = Base64.encodeToString(baos.toByteArray(), Base64.NO_WRAP)
                            urls.add("data:image/jpeg;base64,$b64")
                        }
                    }

                    val notice = if (totalPages > MAX_PDF_PAGES) {
                        "PDF ${item.name} memiliki $totalPages halaman; hanya $MAX_PDF_PAGES halaman pertama yang dikirim."
                    } else {
                        null
                    }

                    PrepareAttachmentOutcome.Success(
                        PreparedAttachment.ImageUrlsAttachment(
                            item = item,
                            dataUrls = urls,
                            isPdf = true,
                            notice = notice,
                        ),
                    )
                }
            }
        } catch (t: Throwable) {
            PrepareAttachmentOutcome.Error("Gagal merender PDF ${item.name}: ${t.localizedMessage ?: "Error"}")
        }
    }

    private fun scaleBitmapIfNeeded(bitmap: Bitmap, maxSide: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxSide) return bitmap
        val ratio = maxSide.toFloat() / longest.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
