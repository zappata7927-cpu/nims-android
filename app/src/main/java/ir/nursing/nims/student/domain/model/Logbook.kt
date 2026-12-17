package ir.nursing.nims.student.domain.model

import androidx.annotation.StringRes
import ir.nursing.nims.student.R

/**
 * وضعیت‌های قرارداد API («pending_sync» فقط سمت کلاینت است و با pendingSync flag مدل می‌شود).
 */
enum class LogbookStatus(
    val wire: String,
    @StringRes val labelRes: Int,
    @StringRes val descRes: Int,
) {
    DRAFT("draft", R.string.status_draft, R.string.status_draft_desc),
    SUBMITTED("submitted", R.string.status_submitted, R.string.status_submitted_desc),
    UNDER_REVIEW("under_review", R.string.status_under_review, R.string.status_under_review_desc),
    REVISION_REQUIRED("revision_required", R.string.status_revision_required, R.string.status_revision_required_desc),
    APPROVED("approved", R.string.status_approved, R.string.status_approved_desc),
    REJECTED("rejected", R.string.status_rejected, R.string.status_rejected_desc);

    /** فقط پیش‌نویس و نیازمند اصلاح قابل ویرایش هستند */
    val isEditable: Boolean
        get() = this == DRAFT || this == REVISION_REQUIRED

    /** تأییدشده فقط-خواندنی است */
    val isApproved: Boolean
        get() = this == APPROVED

    companion object {
        fun fromWire(wire: String?): LogbookStatus =
            entries.firstOrNull { it.wire == wire } ?: DRAFT
    }
}

enum class Attendance(
    val wire: String,
    @StringRes val labelRes: Int,
) {
    PRESENT("present", R.string.attendance_present),
    ABSENT("absent", R.string.attendance_absent),
    EXCUSED("excused", R.string.attendance_excused);

    companion object {
        fun fromWire(wire: String?): Attendance =
            entries.firstOrNull { it.wire == wire } ?: PRESENT
    }
}

/** ۸ فیلد تفکر بالینی */
data class ClinicalThinking(
    val situation: String = "",
    val mainProblem: String = "",
    val dataGathering: String = "",
    val priorities: String = "",
    val nursingDiagnoses: String = "",
    val careGoals: String = "",
    val interventions: String = "",
    val evaluation: String = "",
)

/** ۸ شاخص خودارزیابی ۱..۵ */
data class SelfAssessment(
    val theoreticalKnowledge: Int = 3,
    val practicalSkill: Int = 3,
    val criticalThinking: Int = 3,
    val patientCommunication: Int = 3,
    val professionalEthics: Int = 3,
    val patientSafety: Int = 3,
    val timeManagement: Int = 3,
    val clinicalConfidence: Int = 3,
)

data class StatusHistoryEntry(
    val status: LogbookStatus,
    val at: String,
    val byName: String,
    val comment: String?,
)

data class Logbook(
    val id: String,
    val sessionId: String,
    val groupId: String,
    val date: String?,
    val sessionNumber: Int,
    val hospitalName: String,
    val departmentId: String?,
    val supervisorUserId: String?,
    val startTime: String,
    val endTime: String,
    val attendance: Attendance,
    val activitiesSummary: String,
    val learnings: String,
    val newSkills: String,
    val observedProblems: String,
    val educationalChallenges: String,
    val clinicalSituation: String,
    val studyNeeds: String,
    val nextSessionPlan: String,
    val clinicalThinking: ClinicalThinking,
    val selfAssessment: SelfAssessment,
    val skillRecords: List<SkillRecord>,
    val status: LogbookStatus,
    val version: Int,
    val baseVersion: Int,
    val clientUpdatedAt: String,
    val serverUpdatedAt: String?,
    val pendingSync: Boolean,
    val syncError: String?,
    val history: List<StatusHistoryEntry> = emptyList(),
)
