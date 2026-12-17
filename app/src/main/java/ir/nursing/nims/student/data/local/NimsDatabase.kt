package ir.nursing.nims.student.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import ir.nursing.nims.student.core.offline.ConflictBackupDao
import ir.nursing.nims.student.core.offline.ConflictBackupEntity
import ir.nursing.nims.student.core.offline.OutboxDao
import ir.nursing.nims.student.core.offline.OutboxEntity
import ir.nursing.nims.student.data.local.daos.LogbookDao
import ir.nursing.nims.student.data.local.daos.MessageDao
import ir.nursing.nims.student.data.local.daos.SessionDao
import ir.nursing.nims.student.data.local.daos.SkillDao
import ir.nursing.nims.student.data.local.daos.SkillRecordDao
import ir.nursing.nims.student.data.local.daos.SyncMetaDao
import ir.nursing.nims.student.data.local.daos.UserDao
import ir.nursing.nims.student.data.local.entities.LogbookEntity
import ir.nursing.nims.student.data.local.entities.MessageEntity
import ir.nursing.nims.student.data.local.entities.SessionEntity
import ir.nursing.nims.student.data.local.entities.SkillEntity
import ir.nursing.nims.student.data.local.entities.SkillRecordEntity
import ir.nursing.nims.student.data.local.entities.StatusHistoryEntity
import ir.nursing.nims.student.data.local.entities.SyncMetaEntity
import ir.nursing.nims.student.data.local.entities.UserEntity

@Database(
    entities = [
        LogbookEntity::class,
        SkillRecordEntity::class,
        StatusHistoryEntity::class,
        SessionEntity::class,
        SkillEntity::class,
        MessageEntity::class,
        UserEntity::class,
        SyncMetaEntity::class,
        OutboxEntity::class,
        ConflictBackupEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class NimsDatabase : RoomDatabase() {
    abstract fun logbookDao(): LogbookDao
    abstract fun skillRecordDao(): SkillRecordDao
    abstract fun sessionDao(): SessionDao
    abstract fun skillDao(): SkillDao
    abstract fun messageDao(): MessageDao
    abstract fun userDao(): UserDao
    abstract fun syncMetaDao(): SyncMetaDao
    abstract fun outboxDao(): OutboxDao
    abstract fun conflictBackupDao(): ConflictBackupDao
}
