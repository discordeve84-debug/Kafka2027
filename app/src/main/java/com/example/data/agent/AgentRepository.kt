package com.example.data.agent

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import com.example.data.files.HermesFileItem
import com.example.data.files.HermesFileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

class AgentRepository(
    private val context: Context,
    private val hermesRepository: HermesFileRepository = HermesFileRepository(context),
) {

    suspend fun loadAgents(
        treeUriString: String?,
        rootDocumentId: String?,
    ): AgentLoadOutcome = withContext(Dispatchers.IO) {
        if (treeUriString.isNullOrBlank()) {
            return@withContext AgentLoadOutcome.NoHermesFolder(
                "Folder Hermes belum dipilih. Pilih folder Hermes yang berisi subfolder \"agents\".",
            )
        }

        val rootResult = hermesRepository.listChildren(
            treeUriString = treeUriString,
            parentDocumentId = null,
            rootDocumentId = rootDocumentId,
        )
        val rootItems = rootResult.getOrElse { err ->
            return@withContext AgentLoadOutcome.Error(
                err.message ?: "Gagal membaca Folder Hermes",
            )
        }

        val agentsDir = rootItems.firstOrNull { item ->
            item.isDirectory && item.name.equals("agents", ignoreCase = true)
        } ?: return@withContext AgentLoadOutcome.EmptyOrMissingAgentsFolder(
            reason = "Subfolder \"agents\" belum ada di dalam Folder Hermes yang dipilih.",
        )

        val mdItems = collectMarkdownFilesInsideAgents(
            treeUriString = treeUriString,
            agentsDirId = agentsDir.documentId,
            rootDocumentId = rootDocumentId,
        )

        val loaded = mutableListOf<AgentProfile>()
        val skippedTooLarge = mutableListOf<String>()

        for (item in mdItems) {
            if (item.sizeBytes > AgentMarkdownParser.MAX_AGENT_FILE_BYTES) {
                skippedTooLarge += item.name
                continue
            }
            when (val readResult = readUtf8WithinLimit(item.uri, AgentMarkdownParser.MAX_AGENT_FILE_BYTES)) {
                is ReadOutcome.Success -> {
                    val profile = AgentMarkdownParser.parse(
                        fileName = item.name,
                        rawMarkdown = readResult.content,
                        documentId = item.documentId,
                        sizeBytes = readResult.byteCount,
                    )
                    if (profile.instructions.isNotBlank()) {
                        loaded += profile
                    }
                }
                ReadOutcome.TooLarge -> {
                    skippedTooLarge += item.name
                }
                ReadOutcome.Unreadable -> Unit
            }
        }

        val sorted = loaded.sortedWith(
            compareBy<AgentProfile> { it.name.lowercase() }
                .thenBy { it.fileName.lowercase() },
        )

        if (sorted.isEmpty()) {
            val reason = if (skippedTooLarge.isNotEmpty()) {
                "Semua file .md di subfolder \"agents\" melebihi batas 60 KB."
            } else {
                "Subfolder \"agents\" belum memiliki file agent (.md)."
            }
            return@withContext AgentLoadOutcome.EmptyOrMissingAgentsFolder(
                reason = reason,
                skippedTooLargeNames = skippedTooLarge,
            )
        }

        AgentLoadOutcome.Loaded(
            agents = sorted,
            skippedTooLargeNames = skippedTooLarge,
        )
    }

    suspend fun loadAgentByDocumentId(
        treeUriString: String?,
        documentId: String?,
    ): AgentProfile? = withContext(Dispatchers.IO) {
        if (treeUriString.isNullOrBlank() || documentId.isNullOrBlank()) return@withContext null
        try {
            val treeUri = Uri.parse(treeUriString)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, documentId)

            var displayName: String? = null
            var sizeBytes = 0L
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE,
                DocumentsContract.Document.COLUMN_SIZE,
            )
            context.contentResolver.query(docUri, projection, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                    val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) return@withContext null
                    displayName = if (nameIdx >= 0) cursor.getString(nameIdx) else null
                    sizeBytes = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                }
            }

            val resolvedName = displayName?.takeIf { it.isNotBlank() } ?: return@withContext null
            if (!resolvedName.endsWith(".md", ignoreCase = true)) return@withContext null
            if (sizeBytes > AgentMarkdownParser.MAX_AGENT_FILE_BYTES) return@withContext null

            when (val readResult = readUtf8WithinLimit(docUri, AgentMarkdownParser.MAX_AGENT_FILE_BYTES)) {
                is ReadOutcome.Success -> {
                    val profile = AgentMarkdownParser.parse(
                        fileName = resolvedName,
                        rawMarkdown = readResult.content,
                        documentId = documentId,
                        sizeBytes = readResult.byteCount,
                    )
                    if (profile.instructions.isNotBlank()) profile else null
                }
                else -> null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private suspend fun collectMarkdownFilesInsideAgents(
        treeUriString: String,
        agentsDirId: String,
        rootDocumentId: String?,
    ): List<HermesFileItem> {
        val result = mutableListOf<HermesFileItem>()
        val queue = ArrayDeque<String>()
        queue.add(agentsDirId)
        var visitedDirs = 0

        while (queue.isNotEmpty() && visitedDirs < 40 && result.size < 400) {
            val dirId = queue.removeFirst()
            visitedDirs++
            val children = hermesRepository.listChildren(
                treeUriString = treeUriString,
                parentDocumentId = dirId,
                rootDocumentId = rootDocumentId,
            ).getOrNull().orEmpty()

            for (child in children) {
                if (child.isDirectory) {
                    queue.add(child.documentId)
                } else if (child.name.endsWith(".md", ignoreCase = true)) {
                    result.add(child)
                    if (result.size >= 400) break
                }
            }
        }
        return result
    }

    private sealed class ReadOutcome {
        data class Success(val content: String, val byteCount: Long) : ReadOutcome()
        data object TooLarge : ReadOutcome()
        data object Unreadable : ReadOutcome()
    }

    private fun readUtf8WithinLimit(uri: Uri, maxBytes: Long): ReadOutcome {
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val baos = ByteArrayOutputStream()
                val buffer = ByteArray(4096)
                var total = 0L
                while (true) {
                    val read = stream.read(buffer)
                    if (read == -1) break
                    total += read
                    if (total > maxBytes) {
                        return ReadOutcome.TooLarge
                    }
                    baos.write(buffer, 0, read)
                }
                ReadOutcome.Success(
                    content = baos.toByteArray().toString(Charsets.UTF_8),
                    byteCount = total,
                )
            } ?: ReadOutcome.Unreadable
        } catch (_: Throwable) {
            ReadOutcome.Unreadable
        }
    }
}
