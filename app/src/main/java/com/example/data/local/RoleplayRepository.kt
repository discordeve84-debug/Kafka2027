package com.example.data.local

import com.example.data.roleplay.RoleplayMode
import kotlinx.coroutines.flow.Flow

class RoleplayRepository(private val roleplayDao: RoleplayDao) {

    fun observeMessages(mode: RoleplayMode): Flow<List<RoleplayMessageEntity>> =
        roleplayDao.observeMessages(mode.id)

    suspend fun getMessages(mode: RoleplayMode): List<RoleplayMessageEntity> =
        roleplayDao.getMessages(mode.id)

    suspend fun ensureInitialized(mode: RoleplayMode) {
        if (roleplayDao.getMessages(mode.id).isEmpty()) {
            roleplayDao.insertMessage(
                RoleplayMessageEntity(
                    modeId = mode.id,
                    role = "assistant",
                    content = mode.openingMessage,
                ),
            )
        }
    }

    suspend fun addMessage(
        mode: RoleplayMode,
        role: String,
        content: String,
    ): Long {
        return roleplayDao.insertMessage(
            RoleplayMessageEntity(
                modeId = mode.id,
                role = role,
                content = content,
            ),
        )
    }

    suspend fun resetMode(mode: RoleplayMode) {
        roleplayDao.clearModeMessages(mode.id)
        roleplayDao.insertMessage(
            RoleplayMessageEntity(
                modeId = mode.id,
                role = "assistant",
                content = mode.openingMessage,
            ),
        )
    }
}
