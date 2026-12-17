package ir.nursing.nims.student.domain.repository

import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.model.LogbookStatus
import kotlinx.coroutines.flow.Flow

interface LogbookRepository {
    fun observeLogbooks(status: LogbookStatus?): Flow<List<Logbook>>
    fun observeLogbook(id: String): Flow<Logbook?>
    suspend fun getLogbook(id: String): Logbook?
    fun observeStatusCounts(): Flow<Map<LogbookStatus, Int>>

    /** ساخت پیش‌نویس جدید برای جلسه؛ اگر از قبل موجود باشد همان شناسه برمی‌گردد */
    suspend fun createDraftFromSession(sessionId: String): AppResult<String>

    /** ذخیره خودکار/دستی پیش‌نویس + ثبت در Outbox */
    suspend fun saveDraft(logbook: Logbook): AppResult<Unit>

    /** ارسال نهایی + ثبت در Outbox با Idempotency-Key */
    suspend fun submit(logbookId: String): AppResult<Unit>

    /** دریافت فهرست لاگ‌بوک‌ها از سرور و به‌روزرسانی کش (رکوردهای pendingSync دست‌نخورده می‌مانند) */
    suspend fun refreshFromServer(): AppResult<Unit>
}
