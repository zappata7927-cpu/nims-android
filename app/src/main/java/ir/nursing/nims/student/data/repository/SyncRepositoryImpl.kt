package ir.nursing.nims.student.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import ir.nursing.nims.student.core.di.IoDispatcher
import ir.nursing.nims.student.core.offline.ConflictBackupDao
import ir.nursing.nims.student.core.sync.SyncEngine
import ir.nursing.nims.student.core.sync.SyncOutcome
import ir.nursing.nims.student.core.sync.SyncQueue
import ir.nursing.nims.student.core.sync.SyncTransientException
import ir.nursing.nims.student.core.sync.SyncWorker
import ir.nursing.nims.student.core.util.ApiErrorCode
import ir.nursing.nims.student.core.util.AppError
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.data.local.daos.SyncMetaDao
import ir.nursing.nims.student.data.mapper.toDomain
import ir.nursing.nims.student.domain.model.ConflictNotice
import ir.nursing.nims.student.domain.model.SyncState
import ir.nursing.nims.student.domain.repository.LogbookRepository
import ir.nursing.nims.student.domain.repository.MessageRepository
import ir.nursing.nims.student.domain.repository.ProfileRepository
import ir.nursing.nims.student.domain.repository.SessionRepository
import ir.nursing.nims.student.domain.repository.SkillRepository
import ir.nursing.nims.student.domain.repository.SyncRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class SyncRepositoryImpl @Inject constructor(
    private val syncEngine: SyncEngine,
    private val syncQueue: SyncQueue,
    private val syncMetaDao: SyncMetaDao,
    private val conflictBackupDao: ConflictBackupDao,
    private val profileRepository: ProfileRepository,
    private val sessionRepository: SessionRepository,
    private val logbookRepository: LogbookRepository,
    private val skillRepository: SkillRepository,
    private val messageRepository: MessageRepository,
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SyncRepository {

    override val syncState: Flow<SyncState> = combine(
        syncMetaDao.observe(SyncEngine.KEY_LAST_SYNC_AT),
        syncMetaDao.observe(SyncEngine.KEY_LAST_RESULT),
        syncQueue.observePendingCount(),
        syncQueue.observeBlockedCount(),
    ) { lastSyncAt, lastResult, pending, blocked ->
        SyncState(
            lastSyncAt = lastSyncAt,
            lastResult = lastResult,
            pendingCount = pending,
            blockedCount = blocked,
        )
    }

    /** رویداد تعارض نسخه برای دیالوگ «تعارض نسخه — نسخه سرور حفظ شد، نسخه شما بایگانی شد» */
    override val unacknowledgedConflicts: Flow<List<ConflictNotice>> =
        conflictBackupDao.unacknowledged().map { list -> list.map { it.toDomain() } }

    override fun scheduleSync() {
        SyncWorker.enqueueNow(context)
    }

    override suspend fun syncNow(): AppResult<SyncOutcome> = withContext(ioDispatcher) {
        try {
            AppResult.Success(syncEngine.run())
        } catch (e: SyncTransientException) {
            AppResult.Error(AppError(ApiErrorCode.NETWORK, e.message))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            AppResult.Error(AppError(ApiErrorCode.UNKNOWN, e.message))
        }
    }

    override suspend fun refreshBaselines(): Unit = withContext(ioDispatcher) {
        // تازه‌سازی داده‌های پایه؛ خطای هر بخش بقیه را متوقف نمی‌کند
        runCatching { profileRepository.refresh() }
        runCatching { sessionRepository.refreshFromServer() }
        runCatching { logbookRepository.refreshFromServer() }
        runCatching { skillRepository.refreshFromServer() }
        runCatching { messageRepository.refreshFromServer() }
    }

    override suspend fun acknowledgeConflict(id: Long) {
        conflictBackupDao.acknowledge(id)
    }

    override suspend fun retryBlocked() {
        withContext(ioDispatcher) {
            syncQueue.unblockAll()
            SyncWorker.enqueueNow(context)
        }
    }
}
