package ir.nursing.nims.student.domain.model

/** وضعیت همگام‌سازی برای نمایش در تنظیمات و خانه */
data class SyncState(
    val lastSyncAt: String? = null,
    val lastResult: String? = null,   // success | error | null
    val pendingCount: Int = 0,
    val blockedCount: Int = 0,
) {
    val hasNeverSynced: Boolean get() = lastSyncAt.isNullOrBlank()
}

/** اعلان تعارض نسخه (server_wins_with_backup) برای دیالوگ کاربر */
data class ConflictNotice(
    val id: Long,
    val entityId: String,
    val entity: String,
    val reason: String?,
    val conflictAt: Long,
)
