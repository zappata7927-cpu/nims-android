package ir.nursing.nims.student.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** بانک مهارت‌های بالینی (کش محلی از سرور) */
@Entity(tableName = "skills", indices = [Index("category")])
data class SkillEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val description: String?,
    val prerequisites: String?,
    val importance: Int,            // 1..5
    val expectedCount: Int,
    val evaluationCriteria: String?,
    val resource: String?,
    val isActive: Boolean,
)
