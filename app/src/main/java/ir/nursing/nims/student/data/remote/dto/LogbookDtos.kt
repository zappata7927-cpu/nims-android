package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

/** ۸ فیلد تفکر بالینی */
@Serializable
data class ClinicalThinkingDto(
    val situation: String = "",
    val main_problem: String = "",
    val data_gathering: String = "",
    val priorities: String = "",
    val nursing_diagnoses: String = "",
    val care_goals: String = "",
    val interventions: String = "",
    val evaluation: String = "",
)

/** ۸ شاخص خودارزیابی ۱..۵ */
@Serializable
data class SelfAssessmentDto(
    val theoretical_knowledge: Int = 3,
    val practical_skill: Int = 3,
    val critical_thinking: Int = 3,
    val patient_communication: Int = 3,
    val professional_ethics: Int = 3,
    val patient_safety: Int = 3,
    val time_management: Int = 3,
    val clinical_confidence: Int = 3,
)

@Serializable
data class SkillRecordDto(
    val local_id: String,
    val skill_id: String? = null,
    val custom_name: String? = null,
    val count: Int = 0,
    val participation_level: Int = 1,
    val mastery: Int = 1,
    val needs_retraining: Boolean = false,
    val notes: String = "",
)

/**
 * رکورد کامل لاگ‌بوک — هم برای POST/PUT و هم پاسخ GET /logbooks و /logbooks/{id}
 * (در پاسخ جزئیات، status_history نیز پر می‌شود)
 */
@Serializable
data class LogbookDto(
    val id: String,
    val session_id: String = "",
    val group_id: String = "",
    val date: String = "",
    val session_number: Int = 0,
    val hospital_name: String = "",
    val department_id: String? = null,
    val supervisor_user_id: String? = null,
    val start_time: String = "",
    val end_time: String = "",
    val attendance: String = "present",
    val activities_summary: String = "",
    val learnings: String = "",
    val new_skills: String = "",
    val observed_problems: String = "",
    val educational_challenges: String = "",
    val clinical_situation: String = "",
    val study_needs: String = "",
    val next_session_plan: String = "",
    val clinical_thinking: ClinicalThinkingDto = ClinicalThinkingDto(),
    val self_assessment: SelfAssessmentDto = SelfAssessmentDto(),
    val skill_records: List<SkillRecordDto> = emptyList(),
    val client_updated_at: String = "",
    val base_version: Int = 0,
    // فیلدهای سرور در پاسخ
    val status: String = "draft",
    val version: Int = 0,
    val server_updated_at: String? = null,
    val status_history: List<StatusHistoryEntryDto> = emptyList(),
)

@Serializable
data class StatusHistoryEntryDto(
    val status: String = "",
    val at: String = "",
    val by_name: String = "",
    val comment: String? = null,
)

/** پاسخ POST /logbooks و PUT /logbooks/{id} و POST /logbooks/{id}/submit */
@Serializable
data class LogbookMutationResponse(
    val id: String = "",
    val status: String = "draft",
    val version: Int = 0,
    val server_updated_at: String? = null,
)
