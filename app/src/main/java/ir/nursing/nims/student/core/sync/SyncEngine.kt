package ir.nursing.nims.student.core.sync

import ir.nursing.nims.student.core.di.IoDispatcher
import ir.nursing.nims.student.core.network.ApiCaller
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.offline.OutboxEntity
import ir.nursing.nims.student.core.offline.opType
import ir.nursing.nims.student.core.util.DateUtils
import ir.nursing.nims.student.data.local.daos.LogbookDao
import ir.nursing.nims.student.data.local.daos.MessageDao
import ir.nursing.nims.student.data.local.daos.SessionDao
import ir.nursing.nims.student.data.local.daos.SkillDao
import ir.nursing.nims.student.data.local.daos.SkillRecordDao
import ir.nursing.nims.student.data.local.daos.SyncMetaDao
import ir.nursing.nims.student.data.mapper.toEntity
import ir.nursing.nims.student.data.remote.dto.LogbookDto
import ir.nursing.nims.student.data.remote.dto.MessageDto
import ir.nursing.nims.student.data.remote.dto.SessionDto
import ir.nursing.nims.student.data.remote.dto.SkillDto
import ir.nursing.nims.student.data.remote.dto.SyncChangeDto
import ir.nursing.nims.student.data.remote.dto.SyncPushRequest
import ir.nursing.nims.student.data.remote.dto.SyncPullChange
import ir.nursing.nims.student.data.remote.dto.SyncResultDto
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import retrofit2.HttpException

/**
 * خطای گذرا (شبکه/سرور) — SyncWorker با backoff نمایی تلاش مجدد می‌کند.
 */
class SyncTransientException(message: String, cause: Throwable? = null) : RuntimeException(message, cause)

/**
 * موتور همگام‌سازی Offline-first:
 * ۱) Push: خواندن موارد باز Outbox به ترتیب createdAt، ساخت payload و POST /sync/push
 *    (با هدر Idempotency-Key ذخیره‌شده برای هر مورد — به‌ویژه عملیات submit)؛
 *    نتیجهٔ هر تغییر اعمال می‌شود:
 *      applied/duplicate → حذف از Outbox + به‌روزرسانی رکورد محلی از server_record؛
 *      conflict → سیاست server_wins_with_backup: بایگانی نسخهٔ محلی در conflict_backup،
 *                 جایگزینی با نسخهٔ سرور و صدور رویداد تعارض (از طریق ConflictBackupDao)؛
 *      rejected → مسدودسازی مورد و نمایش دلیل فارسی.
 * ۲) Pull: GET /sync/pull?since=lastSyncAt و upsert جلسات/پیام‌ها/مهارت‌ها/وضعیت لاگ‌بوک
 *    در Room و ذخیرهٔ lastSyncAt جدید.
 */
@Singleton
class SyncEngine @Inject constructor(
    private val api: NimsApi,
    private val syncQueue: SyncQueue,
    private val conflictResolver: ConflictResolver,
    private val logbookDao: LogbookDao,
    private val skillRecordDao: SkillRecordDao,
    private val sessionDao: SessionDao,
    private val skillDao: SkillDao,
    private val messageDao: MessageDao,
    private val syncMetaDao: SyncMetaDao,
    private val json: Json,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) {

    suspend fun run(): SyncOutcome = withContext(ioDispatcher) {
        var outcome = SyncOutcome()

        // ۱) Push — ارسال تغییرات محلی به ترتیب صف
        for (item in syncQueue.pending()) {
            outcome = pushOne(item, outcome)
        }

        // ۲) Pull — دریافت تغییرات سرور از آخرین همگام‌سازی
        try {
            val since = syncMetaDao.get(KEY_LAST_SYNC_AT)
            val pull = api.syncPull(since)
            outcome = applyPull(pull.changes, outcome)
            syncMetaDao.putKeyValue(KEY_LAST_SYNC_AT, pull.server_time.ifBlank { DateUtils.nowIso() })
        } catch (e: HttpException) {
            if (e.code() >= 500 || e.code() == 429) failTransient(e)
            val (code, message) = ApiCaller.parseErrorCode(e)
            outcome = outcome.mergeError(message ?: code.name)
        } catch (e: IOException) {
            failTransient(e)
        }

        syncMetaDao.putKeyValue(
            KEY_LAST_RESULT,
            if (outcome.errors.isEmpty()) RESULT_SUCCESS else RESULT_ERROR,
        )
        outcome
    }

    // ---------------------------------------------------------------------------
    // Push
    // ---------------------------------------------------------------------------

    private suspend fun pushOne(item: OutboxEntity, outcome: SyncOutcome): SyncOutcome {
        var current = outcome
        try {
            val payload = json.decodeFromString(LogbookDto.serializer(), item.payloadJson)
            val change = SyncChangeDto(
                entity = item.entity,
                local_id = item.entityId,
                data = json.encodeToJsonElement(LogbookDto.serializer(), payload),
                client_updated_at = payload.client_updated_at.ifBlank { DateUtils.nowIso() },
                base_version = payload.base_version,
            )
            // هدر Idempotency-Key از رکورد Outbox؛ در تلاش‌های مجدد همان کلید ارسال می‌شود
            val response = api.syncPush(SyncPushRequest(changes = listOf(change)), item.idempotencyKey)
            val result = response.results.firstOrNull { it.local_id == item.entityId }
                ?: response.results.firstOrNull()

            if (result == null) {
                current = current.mergeError("پاسخ ناقص سرور برای تغییر ${item.entityId}")
                return current
            }

            when (PushResultStatus.fromWire(result.status)) {
                PushResultStatus.APPLIED, PushResultStatus.DUPLICATE -> {
                    syncQueue.remove(listOf(item.id))
                    applyServerRecord(result, item, payload)
                    logbookDao.setSyncError(item.entityId, null)
                    if (result.status == PushResultStatus.APPLIED.wire) {
                        current = current.copy(pushed = current.pushed + 1)
                    } else {
                        current = current.copy(duplicates = current.duplicates + 1)
                    }
                    if (item.opType() == OutboxOp.SUBMIT) {
                        current = current.copy(submitted = current.submitted + 1)
                    }
                }

                PushResultStatus.CONFLICT -> {
                    // سیاست server_wins_with_backup: بایگانی نسخهٔ محلی و اعمال نسخهٔ سرور
                    conflictResolver.archiveLocalVersion(
                        entity = item.entity,
                        entityId = item.entityId,
                        localPayloadJson = item.payloadJson,
                        serverRecordJson = result.server_record?.toString(),
                        reason = result.reason,
                    )
                    applyServerRecord(result, item, payload)
                    syncQueue.remove(listOf(item.id))
                    // دلیل فارسی تعارض در رکورد محلی نمایش داده می‌شود
                    logbookDao.setSyncError(item.entityId, result.reason)
                    current = current.copy(conflicts = current.conflicts + 1)
                }

                PushResultStatus.REJECTED -> {
                    // رد سرور دائمی است (مثلاً LOCKED_APPROVED)؛ مورد مسدود و دلیل فارسی نمایش داده می‌شود
                    syncQueue.markBlocked(item.id, result.reason)
                    logbookDao.setSyncError(item.entityId, result.reason)
                    current = current
                        .copy(rejected = current.rejected + 1)
                        .mergeError(result.reason ?: "تغییر ${item.entityId} توسط سرور رد شد")
                }
            }
        } catch (e: HttpException) {
            if (e.code() >= 500 || e.code() == 429) failTransient(e)
            // خطای 4xx قابل تلاش مجدد نیست؛ مورد از صف مسدود می‌شود
            val (code, message) = ApiCaller.parseErrorCode(e)
            syncQueue.markBlocked(item.id, message)
            logbookDao.setSyncError(item.entityId, message)
            current = current
                .copy(rejected = current.rejected + 1)
                .mergeError(message ?: code.name)
        } catch (e: IOException) {
            failTransient(e)
        } catch (e: SerializationException) {
            // payload خراب — دائمی؛ تلاش مجدد بی‌فایده است
            syncQueue.markBlocked(item.id, e.message)
            current = current.mergeError(e.message ?: "خطای پردازش صف همگام‌سازی")
        }
        return current
    }

    /** به‌روزرسانی رکورد محلی از نسخهٔ سرور (applied/duplicate/conflict) */
    private suspend fun applyServerRecord(result: SyncResultDto, item: OutboxEntity, fallback: LogbookDto) {
        val serverDto = result.server_record?.let { element ->
            runCatching { json.decodeFromJsonElement(LogbookDto.serializer(), element) }.getOrNull()
        }
        if (serverDto != null) {
            applyServerLogbook(serverDto)
        } else {
            // سرور رکورد کامل برنگردانده؛ فقط وضعیت نگاشت‌شدهٔ محلی اعمال می‌شود
            logbookDao.applyServerState(
                id = item.entityId,
                status = fallback.status,
                version = fallback.version,
                serverUpdatedAt = fallback.server_updated_at,
            )
        }
    }

    private suspend fun applyServerLogbook(dto: LogbookDto) {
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

    // ---------------------------------------------------------------------------
    // Pull
    // ---------------------------------------------------------------------------

    private suspend fun applyPull(changes: List<SyncPullChange>, outcome: SyncOutcome): SyncOutcome {
        var pulled = outcome.pulled
        for (change in changes) {
            when (change.entity) {
                ENTITY_SESSION -> applySessionChange(change)
                ENTITY_LOGBOOK_STATUS -> applyLogbookStatusChange(change)
                ENTITY_MESSAGE, ENTITY_ANNOUNCEMENT, ENTITY_NOTIFICATION -> applyMessageChange(change)
                ENTITY_SKILL -> applySkillChange(change)
                // موجودیت‌های دیگر برای اپ دانشجو نادیده گرفته می‌شوند
            }
            pulled++
        }
        return outcome.copy(pulled = pulled)
    }

    private suspend fun applySessionChange(change: SyncPullChange) {
        if (change.action == ACTION_DELETE) {
            val id = (change.data as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
            if (id != null) sessionDao.delete(id)
            return
        }
        val dto = runCatching { json.decodeFromJsonElement(SessionDto.serializer(), change.data) }.getOrNull()
            ?: return
        sessionDao.upsert(dto.toEntity())
    }

    private suspend fun applyLogbookStatusChange(change: SyncPullChange) {
        val obj = change.data as? JsonObject ?: return
        // اگر رکورد کامل لاگ‌بوک ارسال شده باشد کل رکورد به‌روزرسانی می‌شود؛ وگرنه فقط وضعیت
        if (obj.containsKey("session_id")) {
            runCatching { json.decodeFromJsonElement(LogbookDto.serializer(), change.data) }
                .getOrNull()
                ?.let { applyServerLogbook(it) }
            return
        }
        if (change.action == ACTION_DELETE) return
        val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: return
        val status = obj["status"]?.jsonPrimitive?.contentOrNull ?: return
        val version = obj["version"]?.jsonPrimitive?.intOrNull ?: return
        val serverUpdatedAt = obj["server_updated_at"]?.jsonPrimitive?.contentOrNull
        logbookDao.applyServerState(id, status, version, serverUpdatedAt)
    }

    private suspend fun applyMessageChange(change: SyncPullChange) {
        if (change.action == ACTION_DELETE) return // صندوق کاربر حفظ می‌شود؛ هیچ داده‌ای حذف نمی‌شود
        val dto = runCatching { json.decodeFromJsonElement(MessageDto.serializer(), change.data) }.getOrNull()
            ?: return
        // وضعیت خوانده‌شدن محلی از بین نمی‌رود
        val existing = messageDao.getById(dto.id)
        messageDao.upsert(dto.toEntity(existingIsRead = existing?.isRead))
    }

    private suspend fun applySkillChange(change: SyncPullChange) {
        if (change.action == ACTION_DELETE) {
            val id = (change.data as? JsonObject)?.get("id")?.jsonPrimitive?.contentOrNull
            if (id != null) skillDao.delete(id)
            return
        }
        val dto = runCatching { json.decodeFromJsonElement(SkillDto.serializer(), change.data) }.getOrNull()
            ?: return
        skillDao.upsertAll(listOf(dto.toEntity()))
    }

    private suspend fun failTransient(cause: Throwable): Nothing {
        syncMetaDao.putKeyValue(KEY_LAST_RESULT, RESULT_ERROR)
        throw SyncTransientException(cause.message ?: "خطای گذرا در همگام‌سازی", cause)
    }

    companion object {
        const val KEY_LAST_SYNC_AT = "last_sync_at"
        const val KEY_LAST_RESULT = "last_result"
        const val RESULT_SUCCESS = "success"
        const val RESULT_ERROR = "error"

        // موجودیت‌های قرارداد sync
        const val ENTITY_LOGBOOK = "logbook"
        internal const val ENTITY_SESSION = "session"
        internal const val ENTITY_LOGBOOK_STATUS = "logbook_status"
        internal const val ENTITY_MESSAGE = "message"
        internal const val ENTITY_ANNOUNCEMENT = "announcement"
        internal const val ENTITY_NOTIFICATION = "notification"
        internal const val ENTITY_SKILL = "skill"
        internal const val ACTION_UPSERT = "upsert"
        internal const val ACTION_DELETE = "delete"
    }
}
