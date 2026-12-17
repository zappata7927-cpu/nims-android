package ir.nursing.nims.student.core.offline

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Upsert
import ir.nursing.nims.student.core.sync.OutboxOp
import kotlinx.coroutines.flow.Flow

/**
 * صندوق ارسال (Outbox) — هر تغییر محلی پیش از همگام‌سازی اینجا ثبت می‌شود.
 * ترتیب ارسال بر اساس createdAt حفظ می‌شود.
 */
@Entity(tableName = "outbox", indices = [Index("entityId"), Index("createdAt")])
data class OutboxEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entity: String,          // نوع موجودیت: logbook
    val entityId: String,        // شناسه محلی رکورد (UUID کلاینت)
    val op: String,              // upsert | submit
    val payloadJson: String,     // اسنپ‌شات محتوای تغییر
    val createdAt: Long,
    val attempts: Int = 0,
    val lastError: String? = null,
    val idempotencyKey: String,  // کلید Idempotency-Key برای جلوگیری از ارسال تکراری
    val blocked: Boolean = false, // خطای دائمی (قابل تلاش مجدد نیست)
)

@Dao
interface OutboxDao {

    @Query("SELECT * FROM outbox WHERE blocked = 0 ORDER BY createdAt ASC")
    suspend fun pending(): List<OutboxEntity>

    @Query("SELECT * FROM outbox WHERE entityId = :entityId AND op = :op AND blocked = 0 LIMIT 1")
    suspend fun findPending(entityId: String, op: String): OutboxEntity?

    @Query("SELECT idempotencyKey FROM outbox WHERE entityId = :entityId AND blocked = 0 LIMIT 1")
    suspend fun findKey(entityId: String): String?

    @Insert
    suspend fun insert(item: OutboxEntity): Long

    @Upsert
    suspend fun upsert(item: OutboxEntity)

    @Query("UPDATE outbox SET payloadJson = :payload, createdAt = :createdAt WHERE id = :id")
    suspend fun refreshPayload(id: Long, payload: String, createdAt: Long)

    @Query("UPDATE outbox SET attempts = attempts + 1, lastError = :error WHERE id = :id")
    suspend fun recordAttempt(id: Long, error: String?)

    @Query("UPDATE outbox SET blocked = 1, lastError = :error WHERE id = :id")
    suspend fun block(id: Long, error: String?)

    @Query("UPDATE outbox SET blocked = 0, lastError = NULL")
    suspend fun unblockAll()

    @Query("DELETE FROM outbox WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    @Query("DELETE FROM outbox")
    suspend fun clearAll()

    @Query("SELECT COUNT(*) FROM outbox")
    fun countFlow(): Flow<Int>

    @Query("SELECT COUNT(*) FROM outbox WHERE blocked = 1")
    fun blockedCountFlow(): Flow<Int>
}

/** تبدیل رشته op ذخیره‌شده به نوع OutboxOp */
fun OutboxEntity.opType(): OutboxOp = OutboxOp.fromWire(op)
