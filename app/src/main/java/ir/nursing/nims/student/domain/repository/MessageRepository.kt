package ir.nursing.nims.student.domain.repository

import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface MessageRepository {
    val inbox: Flow<List<Message>>
    val unreadCount: Flow<Int>
    fun observeMessage(id: String): Flow<Message?>
    suspend fun markRead(id: String): AppResult<Unit>
    suspend fun refreshFromServer(): AppResult<Unit>
}
