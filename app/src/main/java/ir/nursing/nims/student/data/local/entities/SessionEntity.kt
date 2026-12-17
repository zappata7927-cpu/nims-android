package ir.nursing.nims.student.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** جلسه بالینی برنامه دوره — از سرور دریافت و کش می‌شود */
@Entity(tableName = "sessions", indices = [Index("date")])
data class SessionEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val sessionNumber: Int,
    val date: String,               // ISO yyyy-MM-dd
    val startTime: String,
    val endTime: String,
    val hospitalName: String,
    val departmentName: String,
    val departmentId: String?,
    val supervisorName: String,
    val supervisorUserId: String?,
    val topic: String?,
)
