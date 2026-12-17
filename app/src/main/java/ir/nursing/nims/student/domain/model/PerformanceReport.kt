package ir.nursing.nims.student.domain.model

import androidx.annotation.StringRes
import ir.nursing.nims.student.R

data class EvaluationIndicator(
    val key: String,
    val title: String,
    val score: Int,
    val weight: Float,
    val detail: String?,
)

/** خروجی GET /evaluations/auto/{student_id} */
data class PerformanceReport(
    val studentId: String,
    val computedAt: String,
    val totalScore: Int,
    val indicators: List<EvaluationIndicator>,
    val summary: String,
)

enum class EvaluationType(
    val wire: String,
    @StringRes val labelRes: Int,
) {
    MIDTERM("midterm", R.string.evaluation_midterm),
    FINAL("final", R.string.evaluation_final);

    companion object {
        fun fromWire(wire: String?): EvaluationType =
            entries.firstOrNull { it.wire == wire } ?: MIDTERM
    }
}

/** نمرات استاد (میان‌ترم/پایان‌ترم) — فقط-خواندنی */
data class ProfessorEvaluation(
    val id: String,
    val type: EvaluationType,
    val scores: Map<String, Int>,
    val strengths: String,
    val weaknesses: String,
    val improvementPlan: String,
    val comment: String,
)
