package ir.nursing.nims.student.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.nursing.nims.student.core.network.ApiCaller
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.sync.OutboxOp
import ir.nursing.nims.student.core.sync.SyncEngine
import ir.nursing.nims.student.core.sync.SyncQueue
import ir.nursing.nims.student.core.sync.SyncWorker
import ir.nursing.nims.student.core.util.ApiErrorCode
import ir.nursing.nims.student.core.util.AppError
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.core.util.DateUtils
import ir.nursing.nims.student.data.local.daos.LogbookDao
import ir.nursing.nims.student.data.local.daos.SessionDao
import ir.nursing.nims.student.data.local.daos.SkillRecordDao
import ir.nursing.nims.student.data.local.entities.LogbookEntity
import ir.nursing.nims.student.data.local.entities.SkillRecordEntity
import ir.nursing.nims.student.data.mapper.toDomain
import ir.nursing.nims.student.data.mapper.toDomainLight
import ir.nursing.nims.student.data.mapper.toDto
import ir.nursing.nims.student.data.mapper.toEntity
import ir.nursing.nims.student.data.remote.dto.LogbookDto
import ir.nursing.nims.student.domain.model.Attendance
import ir.nursing.nims.student.domain.model.ClinicalThinking
import ir.nursing.nims.student.domain.model.Logbook
import ir.nursing.nims.student.domain.model.LogbookStatus
import ir.nursing.nims.student.domain.model.SelfAssessment
import ir.nursing.nims.student.domain.repository.LogbookRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/**
 * مخزن لاگ‌بوک — خواندن از Room، ارسال تغییرات از طریق Outbox و تریگر SyncWorker.
 */
@Singleton
class LogbookRepositoryImpl @Inject constructor(
    private val api: NimsApi,
    private val logbookDao: LogbookDao,
    private val skillRecordDao: SkillRecordDao,
    private val sessionDao: SessionDao,
    private val syncQueue: SyncQueue,
    private val json: Json,
    @ApplicationContext private val context: Context,
) : LogbookRepository {

    override fun observeLogbooks(status: LogbookStatus?): Flow<List<Logbook>> {
        val entities = if (status == null) {
            logbookDao.observeAll()
        } else {
            logbookDao.observeByStatus(status.wire)
        }
        return entities.map { list -> list.map { it.toDomainLight() } }
    }

    override fun observeLogbook(id: String): Flow<Logbook?> =
        combine(
            logbookDao.observeById(id),
            skillRecordDao.observeForLogbook(id),
            logbookDao.observeHistory(id),
        ) { entity, records, history ->
            entity?.toDomain(records, history)
        }

    override suspend fun getLogbook(id: String): Logbook? {
        val entity = logbookDao.getById(id) ?: return null
        return entity.toDomain(
            records = skillRecordDao.getForLogbook(id),
            history = logbookDao.getHistory(id),
        )
    }

    override fun observeStatusCounts(): Flow<Map<LogbookStatus, Int>> =
        logbookDao.observeAll().map { list ->
            list.groupingBy { LogbookStatus.fromWire(it.status) }.eachCount()
        }

    override suspend fun createDraftFromSession(sessionId: String): AppResult<String> {
        // اگر از قبل برای این جلسه لاگ‌بوک وجود دارد همان شناسه برمی‌گردد
        logbookDao.getBySessionId(sessionId)?.let { return AppResult.Success(it.id) }
        val session = sessionDao.getById(sessionId)
            ?: return AppResult.Error(AppError(ApiErrorCode.NOT_FOUND))

        // رکورد با UUID کلاینت ساخته می‌شود؛ همان شناسه در سرور ذخیره می‌گردد
        val nowIso = DateUtils.nowIso()
        val draft = Logbook(
            id = UUID.randomUUID().toString(),
            sessionId = session.id,
            groupId = session.groupId,
            date = session.date,
            sessionNumber = session.sessionNumber,
            hospitalName = session.hospitalName,
            departmentId = session.departmentId,
            supervisorUserId = session.supervisorUserId,
            startTime = session.startTime,
            endTime = session.endTime,
            attendance = Attendance.PRESENT,
            activitiesSummary = "",
            learnings = "",
            newSkills = "",
            observedProblems = "",
            educationalChallenges = "",
            clinicalSituation = "",
            studyNeeds = "",
            nextSessionPlan = "",
            clinicalThinking = ClinicalThinking(),
            selfAssessment = SelfAssessment(),
            skillRecords = emptyList(),
            status = LogbookStatus.DRAFT,
            version = 0,
            baseVersion = 0,
            clientUpdatedAt = nowIso,
            serverUpdatedAt = null,
            pendingSync = false,
            syncError = null,
        )
        val entity = draft.toEntity(pendingSync = false, clientUpdatedAt = nowIso)
        logbookDao.upsert(entity)
        enqueueUpsert(entity, records = emptyList())
        return AppResult.Success(entity.id)
    }

    override suspend fun saveDraft(logbook: Logbook): AppResult<Unit> {
        val current = logbookDao.getById(logbook.id)
        val currentStatus = current?.let { LogbookStatus.fromWire(it.status) } ?: LogbookStatus.DRAFT
        if (currentStatus.isApproved) {
            // گزارش تأییدشده فقط-خواندنی است
            return AppResult.Error(AppError(ApiErrorCode.LOCKED_APPROVED))
        }
        if (current != null && !currentStatus.isEditable) {
            return AppResult.Error(AppError(ApiErrorCode.VALIDATION_ERROR))
        }
        val nowIso = DateUtils.nowIso()
        val entity = logbook.copy(clientUpdatedAt = nowIso)
            .toEntity(pendingSync = true, clientUpdatedAt = nowIso)
        logbookDao.upsert(entity)
        val records = logbook.skillRecords.mapIndexed { index, record ->
            record.toEntity(entity.id, index)
        }
        skillRecordDao.deleteForLogbook(entity.id)
        skillRecordDao.upsertAll(records)
        enqueueUpsert(entity, records)
        return AppResult.Success(Unit)
    }

    override suspend fun submit(logbookId: String): AppResult<Unit> {
        val current = logbookDao.getById(logbookId)
            ?: return AppResult.Error(AppError(ApiErrorCode.NOT_FOUND))
        val status = LogbookStatus.fromWire(current.status)
        if (status.isApproved) {
            return AppResult.Error(AppError(ApiErrorCode.LOCKED_APPROVED))
        }
        if (!status.isEditable) {
            return AppResult.Error(AppError(ApiErrorCode.VALIDATION_ERROR))
        }
        val records = skillRecordDao.getForLogbook(logbookId)
        val nowIso = DateUtils.nowIso()
        val submitted = current.copy(
            status = LogbookStatus.SUBMITTED.wire,
            clientUpdatedAt = nowIso,
            pendingSync = true,
            syncError = null,
        )
        logbookDao.upsert(submitted)
        // ارسال نهایی با Idempotency-Key؛ کلید در رکورد Outbox ماندگار است
        val payload = json.encodeToString(LogbookDto.serializer(), submitted.toDto(records))
        syncQueue.enqueue(SyncEngine.ENTITY_LOGBOOK, logbookId, OutboxOp.SUBMIT, payload)
        SyncWorker.enqueueNow(context)
        return AppResult.Success(Unit)
    }

    override suspend fun refreshFromServer(): AppResult<Unit> =
        ApiCaller.call {
            val all = mutableListOf<LogbookDto>()
            var page = 1
            while (true) {
                val response = api.logbooks(page = page)
                all += response.items
                if (response.items.isEmpty() || all.size >= response.total || page >= MAX_PAGES) break
                page++
            }
            all.toList()
        }.mapResult { dtos ->
            dtos.forEach { dto ->
                // رکورد دارای تغییر محلی همگام‌نشده با دادهٔ سرور بازنویسی نمی‌شود
                if (logbookDao.getById(dto.id)?.pendingSync == true) return@forEach
                logbookDao.upsert(dto.toEntity())
                skillRecordDao.deleteForLogbook(dto.id)
                skillRecordDao.upsertAll(
                    dto.skill_records.mapIndexed { index, record -> record.toEntity(dto.id, index) },
                )
                if (dto.status_history.isNotEmpty()) {
                    logbookDao.deleteHistory(dto.id)
                    logbookDao.insertHistory(dto.status_history.map { it.toEntity(dto.id) })
                }
            }
        }

    /** ثبت تغییر در Outbox (اگر مورد بازِ همان رکورد موجود باشد محتوایش به‌روز می‌شود) + تریگر sync */
    private suspend fun enqueueUpsert(entity: LogbookEntity, records: List<SkillRecordEntity>) {
        val payload = json.encodeToString(LogbookDto.serializer(), entity.toDto(records))
        syncQueue.enqueue(SyncEngine.ENTITY_LOGBOOK, entity.id, OutboxOp.UPSERT, payload)
        SyncWorker.enqueueNow(context)
    }

    private companion object {
        const val MAX_PAGES = 20
    }
}
