package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SessionDto(
    val id: String = "",
    val group_id: String = "",
    val session_number: Int = 0,
    val date: String = "",
    val start_time: String = "",
    val end_time: String = "",
    val hospital_name: String = "",
    val department_name: String = "",
    val department_id: String? = null,
    val supervisor_name: String = "",
    val supervisor_user_id: String? = null,
    val topic: String? = null,
)
