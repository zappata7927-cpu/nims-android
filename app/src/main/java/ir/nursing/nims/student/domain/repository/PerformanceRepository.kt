package ir.nursing.nims.student.domain.repository

import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.PerformanceReport
import ir.nursing.nims.student.domain.model.ProfessorEvaluation

/** گزارش عملکرد: ارزیابی خودکار + نمرات استاد (فقط-خواندنی) */
interface PerformanceRepository {
    suspend fun getAutoEvaluation(studentId: String): AppResult<PerformanceReport>
    suspend fun getCachedAutoEvaluation(): PerformanceReport?
    suspend fun getProfessorEvaluations(studentId: String): AppResult<List<ProfessorEvaluation>>
    suspend fun getCachedProfessorEvaluations(): List<ProfessorEvaluation>?
}
