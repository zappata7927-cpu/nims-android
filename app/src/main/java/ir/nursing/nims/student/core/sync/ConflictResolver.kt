package ir.nursing.nims.student.core.sync

import ir.nursing.nims.student.core.offline.ConflictBackupDao
import ir.nursing.nims.student.core.offline.ConflictBackupEntity
import javax.inject.Inject
import javax.inject.Singleton

/**
 * سیاست حل تعارض: server_wins_with_backup
 * نسخه سرور حفظ می‌شود، نسخه کلاینت در جدول conflict_backup بایگانی و
 * از طریق دیالوگ به کاربر اطلاع‌رسانی می‌شود؛ هیچ داده‌ای حذف نمی‌شود.
 */
@Singleton
class ConflictResolver @Inject constructor(
    private val conflictBackupDao: ConflictBackupDao,
) {
    suspend fun archiveLocalVersion(
        entity: String,
        entityId: String,
        localPayloadJson: String,
        serverRecordJson: String?,
        reason: String?,
    ) {
        conflictBackupDao.insert(
            ConflictBackupEntity(
                entity = entity,
                entityId = entityId,
                localPayloadJson = localPayloadJson,
                serverRecordJson = serverRecordJson,
                reason = reason,
                conflictAt = System.currentTimeMillis(),
            )
        )
    }
}
