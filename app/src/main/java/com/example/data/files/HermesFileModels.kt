package com.example.data.files

import android.net.Uri

enum class HermesFileCategory {
    FOLDER,
    TEXT,
    IMAGE,
    PDF,
    UNSUPPORTED,
}

data class HermesFileItem(
    val documentId: String,
    val uri: Uri,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val lastModified: Long,
    val isDirectory: Boolean,
    val category: HermesFileCategory,
)

sealed class PreparedAttachment {
    abstract val item: HermesFileItem
    abstract val notice: String?

    data class TextAttachment(
        override val item: HermesFileItem,
        val textContent: String,
        val wasTruncated: Boolean,
        override val notice: String?,
    ) : PreparedAttachment()

    data class ImageUrlsAttachment(
        override val item: HermesFileItem,
        val dataUrls: List<String>,
        val isPdf: Boolean,
        override val notice: String?,
    ) : PreparedAttachment()
}

sealed class PrepareAttachmentOutcome {
    data class Success(val attachment: PreparedAttachment) : PrepareAttachmentOutcome()
    data class Unsupported(val message: String) : PrepareAttachmentOutcome()
    data class Error(val message: String) : PrepareAttachmentOutcome()
}
