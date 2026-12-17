package ir.nursing.nims.student

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import dagger.hilt.android.HiltAndroidApp
import ir.nursing.nims.student.core.datastore.SettingsStore
import ir.nursing.nims.student.core.sync.SyncWorker
import ir.nursing.nims.student.core.util.ConnectivityObserver
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@HiltAndroidApp
class NimsApp : Application(), Configuration.Provider {

    @Inject
    lateinit var workerFactory: HiltWorkerFactory

    @Inject
    lateinit var connectivityObserver: ConnectivityObserver

    @Inject
    lateinit var settingsStore: SettingsStore

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // WorkManager با مقداردهی on-demand و WorkerFactory مربوط به Hilt
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(workerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        // همگام‌سازی دوره‌ای هر ۱۵ دقیقه در صورت اتصال شبکه
        SyncWorker.schedulePeriodic(this)
        observeConnectivity()
    }

    /** برقراری اتصال → تریگر خودکار اجرای sync (در صورت فعال بودن همگام‌سازی خودکار) */
    private fun observeConnectivity() {
        appScope.launch {
            combine(
                connectivityObserver.isOnline,
                settingsStore.autoSyncEnabled,
            ) { online, autoSyncEnabled -> online && autoSyncEnabled }
                .distinctUntilChanged()
                .collect { shouldSync ->
                    if (shouldSync) SyncWorker.enqueueNow(this@NimsApp)
                }
        }
    }
}
