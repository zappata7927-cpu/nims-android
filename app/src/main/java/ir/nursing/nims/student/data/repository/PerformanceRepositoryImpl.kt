package ir.nursing.nims.student.data.repository

import ir.nursing.nims.student.core.network.ApiCaller
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.data.local.daos.SyncMetaDao
import ir.nursing.nims.student.data.remote.dto.AutoEvaluationDto
import ir.nursing.nims.student.data.remote.dto.EvaluationDto
import ir.nursing.nims.student.data.remote.dto.EvaluationIndicatorDto
import ir.nursing.nims.student.domain.model.EvaluationIndicator
import ir.nursing.nims.student.domain.model.EvaluationType
import ir.nursing.nims.student.domain.model.PerformanceReport
import ir.nursing.nims.student.domain.model.ProfessorEvaluation
import ir.nursing.nims.student.domain.repository.PerformanceRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** نگاشت DTO ارزیابی به مدل دامنه (خارج از Mappers.kt تا فایل مشترک تغییر نکند) */
private fun EvaluationIndicatorDto.toDomain(): EvaluationIndicator = EvaluationIndicator(
    key = key,
    title = title,
    score = score,
    weight = weight,
    detail = detail,
)

private fun AutoEvaluationDto.toDomain(): PerformanceReport = PerformanceReport(
    studentId = student_id,
    computedAt = computed_at,
    totalScore = total_score,
    indicators = indicators.map { it.toDomain() },
    summary = summary,
)

private fun EvaluationDto.toDomain(): ProfessorEvaluation = ProfessorEvaluation(
    id = id,
    type = EvaluationType.fromWire(type),
    scores = scores,
    strengths = strengths,
    weaknesses = weaknesses,
    improvementPlan = improvement_plan,
    comment = comment,
)

/**
 * گزارش عملکرد — شبکه برای دریافت و جدول sync_meta (کلید/مقدار JSON) برای کش آفلاین.
 */
@Singleton
class PerformanceRepositoryImpl @Inject constructor(
    private val api: NimsApi,
    private val syncMetaDao: SyncMetaDao,
    private val json: Json,
) : PerformanceRepository {

    override suspend fun getAutoEvaluation(studentId: String): AppResult<PerformanceReport> =
        ApiCaller.call { api.autoEvaluation(studentId) }.mapResult { dto ->
            cacheAutoEvaluation(dto)
            dto.toDomain()
        }

    override suspend fun getCachedAutoEvaluation(): PerformanceReport? =
        syncMetaDao.get(KEY_AUTO_EVAL)?.let { cached ->
            runCatching {
                json.decodeFromString(AutoEvaluationDto.serializer(), cached).toDomain()
            }.getOrNull()
        }

    override suspend fun getProfessorEvaluations(studentId: String): AppResult<List<ProfessorEvaluation>> =
        ApiCaller.call { api.evaluations(studentId = studentId).items }.mapResult { dtos ->
            cacheProfessorEvaluations(dtos)
            dtos.map { it.toDomain() }
        }

    override suspend fun getCachedProfessorEvaluations(): List<ProfessorEvaluation>? =
        syncMetaDao.get(KEY_PROF_EVALS)?.let { cached ->
            runCatching {
                json.decodeFromString(ListSerializer(EvaluationDto.serializer()), cached)
                    .map { it.toDomain() }
            }.getOrNull()
        }

    private suspend fun cacheAutoEvaluation(dto: AutoEvaluationDto) {
        runCatching {
            syncMetaDao.putKeyValue(KEY_AUTO_EVAL, json.encodeToString(AutoEvaluationDto.serializer(), dto))
        }
    }

    private suspend fun cacheProfessorEvaluations(dtos: List<EvaluationDto>) {
        runCatching {
            val payload = json.encodeToString(ListSerializer(EvaluationDto.serializer()), dtos)
            syncMetaDao.putKeyValue(KEY_PROF_EVALS, payload)
        }
    }

    private companion object {
        const val KEY_AUTO_EVAL = "cache_auto_evaluation"
        const val KEY_PROF_EVALS = "cache_professor_evaluations"
    }
}
