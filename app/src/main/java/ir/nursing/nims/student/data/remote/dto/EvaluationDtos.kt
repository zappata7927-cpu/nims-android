package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class EvaluationIndicatorDto(
    val key: String = "",
    val title: String = "",
    val score: Int = 0,
    val weight: Float = 0f,
    val detail: String? = null,
)

@Serializable
data class AutoEvaluationDto(
    val student_id: String = "",
    val computed_at: String = "",
    val total_score: Int = 0,
    val indicators: List<EvaluationIndicatorDto> = emptyList(),
    val summary: String = "",
)

@Serializable
data class EvaluationDto(
    val id: String = "",
    val student_id: String = "",
    val group_id: String = "",
    val type: String = "midterm",
    val scores: Map<String, Int> = emptyMap(),
    val strengths: String = "",
    val weaknesses: String = "",
    val improvement_plan: String = "",
    val comment: String = "",
)
