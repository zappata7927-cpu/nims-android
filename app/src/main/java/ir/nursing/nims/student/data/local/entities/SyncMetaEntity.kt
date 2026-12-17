package ir.nursing.nims.student.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/** متادیتای همگام‌سازی (lastSyncAt و ...) — ذخیره کلید/مقدار */
@Entity(tableName = "sync_meta")
data class SyncMetaEntity(
    @PrimaryKey val key: String,
    val value: String,
)
