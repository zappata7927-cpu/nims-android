package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class GroupDto(
    val id: String = "",
    val name: String = "",
    val course_id: String? = null,
    val department_id: String? = null,
    val start_date: String? = null,
    val end_date: String? = null,
)

/** آمار صفحه اصلی — فیلدهای ناشناخته سرور نادیده گرفته می‌شوند */
@Serializable
data class StudentStatsDto(
    val sessions_planned: Int = 0,
    val sessions_done: Int = 0,
    val logbooks_total: Int = 0,
    val logbooks_approved: Int = 0,
    val logbooks_revision_required: Int = 0,
    val progress_percent: Int = 0,
)

@Serializable
data class StudentMeDto(
    val user_id: String = "",
    val student_number: String = "",
    val full_name: String = "",
    val term: String = "",
    val group_ids: List<String> = emptyList(),
    val groups: List<GroupDto> = emptyList(),
    val professor_name: String = "",
    val current_department: String = "",
    val stats: StudentStatsDto? = null,
)
