package com.example.data.local

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

data class MessageAttachmentBadge(
    val name: String,
    val type: String, // "text", "image", "pdf", "web_source"
    val note: String? = null,
)

class ChatRepository(private val chatDao: ChatDao) {

    val sessions: Flow<List<ChatSessionEntity>> = chatDao.observeSessions()

    fun observeMessages(sessionId: Long): Flow<List<ChatMessageEntity>> =
        chatDao.observeMessages(sessionId)

    suspend fun getMessagesForSession(sessionId: Long): List<ChatMessageEntity> =
        chatDao.getMessagesForSession(sessionId)

    suspend fun getOrCreateLatestSession(modelName: String): Long {
        val latest = chatDao.getLatestSession()
        if (latest != null) return latest.id
        return createSession(modelName = modelName)
    }

    suspend fun createSession(title: String = "Chat baru", modelName: String): Long {
        val now = System.currentTimeMillis()
        return chatDao.insertSession(
            ChatSessionEntity(
                title = title,
                modelName = modelName,
                createdAt = now,
                updatedAt = now,
            ),
        )
    }

    suspend fun addMessage(
        sessionId: Long,
        role: String,
        content: String,
        attachments: List<MessageAttachmentBadge> = emptyList(),
        modelName: String,
        updateTitleIfFirst: Boolean = false,
    ): Long {
        val now = System.currentTimeMillis()
        val id = chatDao.insertMessage(
            ChatMessageEntity(
                sessionId = sessionId,
                role = role,
                content = content,
                attachmentsJson = encodeAttachments(attachments),
                timestamp = now,
            ),
        )
        if (updateTitleIfFirst) {
            val previewTitle = content.trim()
                .ifBlank { attachments.firstOrNull()?.name ?: "Chat baru" }
                .replace('\n', ' ')
                .take(42)
            chatDao.updateSessionTitle(sessionId, previewTitle, now)
        } else {
            chatDao.touchSession(sessionId, modelName, now)
        }
        return id
    }

    suspend fun deleteSession(sessionId: Long) {
        chatDao.deleteSession(sessionId)
    }

    companion object {
        const val TYPE_WEB_SOURCE = "web_source"

        fun encodeAttachments(list: List<MessageAttachmentBadge>): String {
            val arr = JSONArray()
            list.forEach { item ->
                val obj = JSONObject()
                obj.put("name", item.name)
                obj.put("type", item.type)
                if (item.note != null) obj.put("note", item.note)
                arr.put(obj)
            }
            return arr.toString()
        }

        fun decodeAttachments(json: String): List<MessageAttachmentBadge> {
            if (json.isBlank() || json == "[]") return emptyList()
            return try {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            MessageAttachmentBadge(
                                name = obj.optString("name"),
                                type = obj.optString("type", "text"),
                                note = obj.optString("note").takeIf { it.isNotBlank() },
                            ),
                        )
                    }
                }
            } catch (_: Throwable) {
                emptyList()
            }
        }
    }
}
