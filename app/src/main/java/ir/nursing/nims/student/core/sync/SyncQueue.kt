package ir.nursing.nims.student.core.sync

import ir.nursing.nims.student.core.offline.IdempotencyStore
import ir.nursing.nims.student.core.offline.OutboxDao
import ir.nursing.nims.student.core.offline.OutboxEntity
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * صف همگام‌سازی (SyncQueue) — لایه دسترسی امن به Outbox.
 * برای هر (entityId, op) فقط یک مورد باز نگه داشته می‌شود و محتوای آن به‌روز می‌گردد.
 */
@Singleton
class SyncQueue @Inject constructor(
    private val outboxDao: OutboxDao,
    private val idempotencyStore: IdempotencyStore,
) {
    suspend fun enqueue(entity: String, entityId: String, op: OutboxOp, payloadJson: String) {
        val existing = outboxDao.findPending(entityId, op.wire)
        if (existing != null) {
            // همان تغییر قبلی با محتوای جدیدتر جایگزین می‌شود (آخرین وضعیت رکورد ارسال می‌شود)
            outboxDao.refreshPayload(existing.id, payloadJson, System.currentTimeMillis())
        } else {
            outboxDao.insert(
                OutboxEntity(
                    entity = entity,
                    entityId = entityId,
                    op = op.wire,
                    payloadJson = payloadJson,
                    createdAt = System.currentTimeMillis(),
                    idempotencyKey = idempotencyStore.newKey(),
                )
            )
        }
    }

    /** موارد باز صف به ترتیب createdAt (ترتیب اصلی تغییرات حفظ می‌شود) */
    suspend fun pending(): List<OutboxEntity> = outboxDao.pending()

    suspend fun markAttempt(id: Long, error: String?) = outboxDao.recordAttempt(id, error)

    suspend fun markBlocked(id: Long, error: String?) = outboxDao.block(id, error)

    suspend fun remove(ids: List<Long>) = outboxDao.deleteByIds(ids)

    suspend fun unblockAll() = outboxDao.unblockAll()

    suspend fun clear() = outboxDao.clearAll()

    fun observePendingCount(): Flow<Int> = outboxDao.countFlow()

    fun observeBlockedCount(): Flow<Int> = outboxDao.blockedCountFlow()
}
