package ir.nursing.nims.student.core.offline

import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * تولید و بازیابی کلید Idempotency برای عملیات‌های ارسال (submit).
 * کلید در رکورد Outbox نگهداری می‌شود تا در تلاش‌های مجدد همان کلید استفاده شود.
 */
@Singleton
class IdempotencyStore @Inject constructor(
    private val outboxDao: OutboxDao,
) {
    fun newKey(): String = UUID.randomUUID().toString()

    /** کلید ذخیره‌شده برای شناسه رکورد؛ اگر موجود نباشد null */
    suspend fun keyFor(entityId: String): String? = outboxDao.findKey(entityId)
}
