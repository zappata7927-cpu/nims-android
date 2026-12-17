package ir.nursing.nims.student.domain.model

/** مهارت بانک مهارت‌های بالینی */
data class Skill(
    val id: String,
    val name: String,
    val category: String,
    val description: String?,
    val prerequisites: String?,
    val importance: Int,
    val expectedCount: Int,
    val evaluationCriteria: String?,
    val resource: String?,
    val isActive: Boolean,
)
