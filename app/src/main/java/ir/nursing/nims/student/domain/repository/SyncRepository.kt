package ir.nursing.nims.student.domain.repository

import ir.nursing.nims.student.core.sync.SyncOutcome
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.ConflictNotice
import ir.nursing.nims.student.domain.model.SyncState
import kotlinx.coroutines.flow.Flow

interface SyncRepository {
    val syncState: Flow<SyncState>
    val unacknowledgedConflicts: Flow<List<ConflictNotice>>

    /** زمان‌بندی یک اجرای SyncWorker (با backoff نمایی و محدودیت شبکه) */
    fun scheduleSync()

    /** اجرای همگام‌سازی به‌صورت دستی (push + pull) */
    suspend fun syncNow(): AppResult<SyncOutcome>

    /** تازه‌سازی داده‌های پایه: پروفایل، جلسات، لاگ‌بوک‌ها، مهارت‌ها، پیام‌ها */
    suspend fun refreshBaselines()

    suspend fun acknowledgeConflict(id: Long)
    suspend fun retryBlocked()
}
