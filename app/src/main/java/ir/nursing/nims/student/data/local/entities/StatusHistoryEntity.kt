package ir.nursing.nims.student.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** تاریخچه وضعیت لاگ‌بوک — از GET /logbooks/{id} */
@Entity(tableName = "status_history", indices = [Index("logbookId")])
data class StatusHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val logbookId: String,
    val status: String,
    val at: String,          // ISO
    val byName: String,
    val comment: String?,
)
