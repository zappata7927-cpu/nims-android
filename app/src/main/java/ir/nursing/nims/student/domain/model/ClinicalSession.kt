package ir.nursing.nims.student.domain.model

/** جلسه بالینی برنامه دوره */
data class ClinicalSession(
    val id: String,
    val groupId: String,
    val sessionNumber: Int,
    val date: String,
    val startTime: String,
    val endTime: String,
    val hospitalName: String,
    val departmentName: String,
    val departmentId: String?,
    val supervisorName: String,
    val supervisorUserId: String?,
    val topic: String?,
)
