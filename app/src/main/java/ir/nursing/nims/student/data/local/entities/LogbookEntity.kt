package ir.nursing.nims.student.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * رکورد لاگ‌بوک — با UUID کلاینت تولید می‌شود و همان شناسه در سرور ذخیره می‌گردد.
 * فیلدهای تفکر بالینی (۸) و خودارزیابی (۸) به‌صورت تخت ذخیره می‌شوند.
 */
@Entity(
    tableName = "logbooks",
    indices = [Index("sessionId"), Index("status"), Index("pendingSync")],
)
data class LogbookEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val groupId: String,
    val date: String?,                    // ISO yyyy-MM-dd
    val sessionNumber: Int,
    val hospitalName: String,
    val departmentId: String?,
    val supervisorUserId: String?,
    val startTime: String,
    val endTime: String,
    val attendance: String,               // present | absent | excused
    val activitiesSummary: String,
    val learnings: String,
    val newSkills: String,
    val observedProblems: String,
    val educationalChallenges: String,
    val clinicalSituation: String,
    val studyNeeds: String,
    val nextSessionPlan: String,
    // تفکر بالینی (۸ فیلد)
    val thinkSituation: String,
    val thinkMainProblem: String,
    val thinkDataGathering: String,
    val thinkPriorities: String,
    val thinkNursingDiagnoses: String,
    val thinkCareGoals: String,
    val thinkInterventions: String,
    val thinkEvaluation: String,
    // خودارزیابی (۸ اسلایدر ۱..۵)
    val selfTheoreticalKnowledge: Int,
    val selfPracticalSkill: Int,
    val selfCriticalThinking: Int,
    val selfPatientCommunication: Int,
    val selfProfessionalEthics: Int,
    val selfPatientSafety: Int,
    val selfTimeManagement: Int,
    val selfClinicalConfidence: Int,
    // وضعیت و همگام‌سازی
    val status: String,                   // draft|submitted|under_review|revision_required|approved|rejected
    val version: Int,
    val baseVersion: Int,                 // آخرین نسخه‌ای که کلاینت از سرور دیده است
    val clientUpdatedAt: String,
    val serverUpdatedAt: String?,
    val pendingSync: Boolean,             // آیا تغییر محلی هنوز push نشده؟
    val syncError: String?,               // آخرین خطای sync این رکورد
)
