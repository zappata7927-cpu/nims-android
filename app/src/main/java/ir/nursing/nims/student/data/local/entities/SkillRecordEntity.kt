package ir.nursing.nims.student.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** رکورد مهارت انجام‌شده داخل یک لاگ‌بوک (لیست پویا) */
@Entity(tableName = "skill_records", indices = [Index("logbookId")])
data class SkillRecordEntity(
    @PrimaryKey val localId: String,
    val logbookId: String,
    val skillId: String?,          // از بانک مهارت‌ها؛ برای مهارت دلخواه null
    val customName: String?,       // نام مهارت دلخواه
    val count: Int,
    val participationLevel: Int,   // 1..4
    val mastery: Int,              // 1..5
    val needsRetraining: Boolean,
    val notes: String,
    val sortOrder: Int,
)
