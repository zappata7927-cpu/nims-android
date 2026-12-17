package ir.nursing.nims.student.data.repository

import ir.nursing.nims.student.core.network.ApiCaller
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.data.local.daos.MessageDao
import ir.nursing.nims.student.data.mapper.toDomain
import ir.nursing.nims.student.data.mapper.toEntity
import ir.nursing.nims.student.data.remote.dto.MessageDto
import ir.nursing.nims.student.domain.model.Message
import ir.nursing.nims.student.domain.repository.MessageRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class MessageRepositoryImpl @Inject constructor(
    private val api: NimsApi,
    private val messageDao: MessageDao,
) : MessageRepository {

    /** صندوق پیام‌های استاد و اطلاعیه‌ها از کش محلی */
    override val inbox: Flow<List<Message>> =
        messageDao.observeAll().map { list -> list.map { it.toDomain() } }

    override val unreadCount: Flow<Int> = messageDao.observeUnreadCount()

    override fun observeMessage(id: String): Flow<Message?> =
        messageDao.observeById(id).map { it?.toDomain() }

    override suspend fun markRead(id: String): AppResult<Unit> {
        // علامت خوانده‌شدن محلی بلافاصله اعمال می‌شود؛ سپس به سرور اعلام می‌گردد
        messageDao.markRead(id)
        return ApiCaller.call { api.markMessageRead(id) }.mapResult { }
    }

    override suspend fun refreshFromServer(): AppResult<Unit> =
        ApiCaller.call {
            val all = mutableListOf<MessageDto>()
            var page = 1
            while (true) {
                val response = api.messages(box = "inbox", page = page)
                all += response.items
                if (response.items.isEmpty() || all.size >= response.total || page >= MAX_PAGES) break
                page++
            }
            all.toList()
        }.mapResult { dtos ->
            dtos.forEach { dto ->
                // وضعیت خوانده‌شدن محلی با کش سرور ترکیب می‌شود
                val existing = messageDao.getById(dto.id)
                messageDao.upsert(dto.toEntity(existingIsRead = existing?.isRead))
            }
        }

    private companion object {
        const val MAX_PAGES = 20
    }
}
