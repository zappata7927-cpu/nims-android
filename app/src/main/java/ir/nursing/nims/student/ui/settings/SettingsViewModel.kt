package ir.nursing.nims.student.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.core.datastore.SettingsStore
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.StudentProfile
import ir.nursing.nims.student.domain.model.SyncState
import ir.nursing.nims.student.domain.repository.AuthRepository
import ir.nursing.nims.student.domain.repository.ProfileRepository
import ir.nursing.nims.student.domain.repository.SyncRepository
import ir.nursing.nims.student.ui.logbook.persianErrorMessage
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * تنظیمات: اتصال تلگرام (دریافت OTP و شمارش معکوس)، وضعیت همگام‌سازی و همگام‌سازی دستی،
 * فعال/غیرفعال‌کردن همگام‌سازی خودکار و خروج از حساب.
 */
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val syncRepository: SyncRepository,
    private val authRepository: AuthRepository,
    private val settingsStore: SettingsStore,
) : ViewModel() {

    data class UiState(
        val profile: StudentProfile? = null,
        // تلگرام
        val telegramLinked: Boolean = false,
        val telegramUsername: String? = null,
        val telegramStatusKnown: Boolean = false,
        val otp: String? = null,
        val otpRemainingSeconds: Int = 0,
        val requestingOtp: Boolean = false,
        val unlinking: Boolean = false,
        val telegramError: String? = null,
        // همگام‌سازی
        val syncState: SyncState = SyncState(),
        val syncing: Boolean = false,
        val syncMessage: String? = null,
        val autoSyncEnabled: Boolean = true,
        // خروج
        val loggingOut: Boolean = false,
        val logoutDone: Boolean = false,
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        viewModelScope.launch {
            profileRepository.profile
                .catch { emit(null) }
                .collect { profile -> _uiState.update { it.copy(profile = profile) } }
        }
        viewModelScope.launch {
            syncRepository.syncState
                .catch { emit(SyncState()) }
                .collect { state -> _uiState.update { it.copy(syncState = state) } }
        }
        viewModelScope.launch {
            settingsStore.telegramState
                .catch { emit(SettingsStore.TelegramState(linked = false, username = null)) }
                .collect { telegram ->
                    _uiState.update {
                        it.copy(
                            telegramLinked = telegram.linked,
                            telegramUsername = telegram.username,
                            telegramStatusKnown = true,
                        )
                    }
                }
        }
        viewModelScope.launch {
            settingsStore.autoSyncEnabled
                .catch { emit(true) }
                .collect { enabled -> _uiState.update { it.copy(autoSyncEnabled = enabled) } }
        }
        viewModelScope.launch {
            if (profileRepository.currentProfile() == null) {
                profileRepository.refresh()
            }
            refreshTelegramStatus()
        }
    }

    /** استعلام وضعیت اتصال تلگرام از سرور */
    fun refreshTelegramStatus() {
        viewModelScope.launch {
            when (val result = profileRepository.telegramStatus()) {
                is AppResult.Success -> {
                    settingsStore.setTelegram(result.data.linked, result.data.username)
                    _uiState.update {
                        it.copy(
                            telegramLinked = result.data.linked,
                            telegramUsername = result.data.username,
                            telegramStatusKnown = true,
                            telegramError = null,
                        )
                    }
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(telegramError = persianErrorMessage(result.error))
                }
            }
        }
    }

    /** دریافت کد ۶ رقمی اتصال تلگرام */
    fun requestTelegramOtp() {
        if (_uiState.value.requestingOtp) return
        viewModelScope.launch {
            _uiState.update { it.copy(requestingOtp = true, telegramError = null) }
            when (val result = profileRepository.requestTelegramOtp()) {
                is AppResult.Success -> {
                    _uiState.update {
                        it.copy(requestingOtp = false, otp = result.data.code, otpRemainingSeconds = 0)
                    }
                    startCountdown(result.data.expiresIn)
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(requestingOtp = false, telegramError = persianErrorMessage(result.error))
                }
            }
        }
    }

    private fun startCountdown(expiresIn: Int) {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            var remaining = expiresIn.coerceAtLeast(1)
            while (remaining > 0 && isActive) {
                _uiState.update { it.copy(otpRemainingSeconds = remaining) }
                delay(1_000)
                remaining--
            }
            _uiState.update { it.copy(otpRemainingSeconds = 0, otp = null) }
        }
    }

    /** قطع اتصال تلگرام */
    fun unlinkTelegram() {
        viewModelScope.launch {
            _uiState.update { it.copy(unlinking = true) }
            when (val result = profileRepository.telegramUnlink()) {
                is AppResult.Success -> {
                    settingsStore.clearTelegram()
                    _uiState.update {
                        it.copy(
                            unlinking = false,
                            telegramLinked = false,
                            telegramUsername = null,
                            telegramError = null,
                            otp = null,
                        )
                    }
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(unlinking = false, telegramError = persianErrorMessage(result.error))
                }
            }
        }
    }

    /** همگام‌سازی اکنون: زمان‌بندی SyncWorker + اجرای فوری push/pull برای بازخورد سریع */
    fun syncNow() {
        if (_uiState.value.syncing) return
        viewModelScope.launch {
            _uiState.update { it.copy(syncing = true, syncMessage = null) }
            syncRepository.scheduleSync()
            when (val result = syncRepository.syncNow()) {
                is AppResult.Success -> {
                    val outcome = result.data
                    val message = buildString {
                        append("همگام‌سازی انجام شد")
                        if (outcome.errors.isEmpty()) {
                            append("؛ ${outcome.pushed} مورد ارسال و ${outcome.pulled} مورد دریافت شد")
                        } else {
                            append(" با خطا: ${outcome.errors.firstOrNull() ?: ""}")
                        }
                    }
                    _uiState.update { it.copy(syncing = false, syncMessage = message) }
                }
                is AppResult.Error -> _uiState.update {
                    it.copy(
                        syncing = false,
                        syncMessage = "همگام‌سازی ناموفق بود: ${persianErrorMessage(result.error)}",
                    )
                }
            }
        }
    }

    /** تلاش مجدد برای تغییرات مسدودشده در صف */
    fun retryBlocked() {
        viewModelScope.launch {
            syncRepository.retryBlocked()
            syncNow()
        }
    }

    fun setAutoSync(enabled: Boolean) {
        viewModelScope.launch {
            settingsStore.setAutoSync(enabled)
            _uiState.update { it.copy(autoSyncEnabled = enabled) }
        }
    }

    /** خروج از حساب: ابطال نشست سرور + پاک‌سازی کامل داده‌های محلی */
    fun logout() {
        if (_uiState.value.loggingOut) return
        viewModelScope.launch {
            _uiState.update { it.copy(loggingOut = true) }
            authRepository.logout()
            _uiState.update { it.copy(loggingOut = false, logoutDone = true) }
        }
    }
}
