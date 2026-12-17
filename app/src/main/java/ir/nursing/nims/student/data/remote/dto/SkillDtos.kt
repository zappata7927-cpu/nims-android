package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class SkillDto(
    val id: String = "",
    val name: String = "",
    val category: String = "",
    val description: String? = null,
    val prerequisites: String? = null,
    val importance: Int = 1,
    val expected_count: Int = 0,
    val evaluation_criteria: String? = null,
    val resource: String? = null,
    val is_active: Boolean = true,
)

@Serializable
data class SkillCategoriesDto(
    val categories: List<String> = emptyList(),
)
