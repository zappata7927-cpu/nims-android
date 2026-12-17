package ir.nursing.nims.student.core.sync

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkRequest
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import ir.nursing.nims.student.core.datastore.TokenStore
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException

/**
 * Worker همگام‌سازی — روی دیسپچر IO اجرا می‌شود و با backoff نمایی تلاش مجدد می‌کند.
 */
@HiltWorker
class SyncWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val syncEngine: SyncEngine,
    private val tokenStore: TokenStore,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        // کاربر وارد نشده است؛ همگام‌سازی معنا ندارد
        if (!tokenStore.hasSession) return Result.success()

        return try {
            syncEngine.run()
            Result.success()
        } catch (e: SyncTransientException) {
            // خطای گذرا (شبکه/سرور) — تلاش مجدد با backoff نمایی
            Result.retry()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // خطای غیرمنتظره؛ تا سقف مشخصی تلاش مجدد می‌شود
            if (runAttemptCount >= MAX_ATTEMPTS) Result.failure() else Result.retry()
        }
    }

    companion object {
        const val UNIQUE_ONCE = "nims_sync_once"
        const val UNIQUE_PERIODIC = "nims_sync_periodic"
        private const val MAX_ATTEMPTS = 6

        /**
         * اجرای فوری یک‌باره؛ با سیاست REPLACE تا تغییر تازه جای اجرای معلق قبلی را بگیرد.
         */
        fun enqueueNow(context: Context) {
            val request = OneTimeWorkRequestBuilder<SyncWorker>()
                .setConstraints(networkConstraints())
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS,
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniqueWork(UNIQUE_ONCE, ExistingWorkPolicy.REPLACE, request)
        }

        /**
         * زمان‌بندی دوره‌ای هر ۱۵ دقیقه با محدودیت اتصال شبکه (سیاست KEEP).
         */
        fun schedulePeriodic(context: Context) {
            val request = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(networkConstraints())
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    WorkRequest.MIN_BACKOFF_MILLIS,
                    TimeUnit.MILLISECONDS,
                )
                .build()
            WorkManager.getInstance(context)
                .enqueueUniquePeriodicWork(UNIQUE_PERIODIC, ExistingPeriodicWorkPolicy.KEEP, request)
        }

        private fun networkConstraints(): Constraints =
            Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
    }
}
