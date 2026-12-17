package ir.nursing.nims.student.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * پروفایل دانشجو (تک‌ردیف با id ثابت "me") — کش آفلاین GET /students/me
 * آمار به‌صورت ستون‌های عددی ذخیره می‌شود.
 */
@Entity(tableName = "user_profile")
data class UserEntity(
    @PrimaryKey val id: String,               // همیشه "me"
    val userId: String,
    val studentNumber: String,
    val fullName: String,
    val term: String,
    val groupIdsCsv: String,                  // شناسه گروه‌ها با جداکننده ,
    val groupNamesCsv: String,                // نام گروه‌ها با جداکننده \n
    val professorName: String,
    val currentDepartment: String,
    val sessionsPlanned: Int,
    val sessionsDone: Int,
    val logbooksTotal: Int,
    val logbooksApproved: Int,
    val logbooksRevisionRequired: Int,
    val progressPercent: Int,
    val cachedAt: Long,
)
