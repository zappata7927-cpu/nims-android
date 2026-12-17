package ir.nursing.nims.student.domain.model

/** اطلاعات گروه کارآموزی */
data class GroupInfo(
    val id: String,
    val name: String,
)

/** آمار صفحه اصلی از GET /students/me */
data class StudentStats(
    val sessionsPlanned: Int = 0,
    val sessionsDone: Int = 0,
    val logbooksTotal: Int = 0,
    val logbooksApproved: Int = 0,
    val logbooksRevisionRequired: Int = 0,
    val progressPercent: Int = 0,
)

data class StudentProfile(
    val userId: String,
    val studentNumber: String,
    val fullName: String,
    val term: String,
    val groupIds: List<String>,
    val groups: List<GroupInfo>,
    val professorName: String,
    val currentDepartment: String,
    val stats: StudentStats?,
)
