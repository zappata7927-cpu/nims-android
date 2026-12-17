package ir.nursing.nims.student.ui.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import ir.nursing.nims.student.BuildConfig
import ir.nursing.nims.student.R
import ir.nursing.nims.student.core.datastore.SettingsStore
import ir.nursing.nims.student.core.network.HostSelectionInterceptor
import ir.nursing.nims.student.core.util.AppError
import ir.nursing.nims.student.core.util.ConnectivityObserver
import ir.nursing.nims.student.core.util.onError
import ir.nursing.nims.student.core.util.onSuccess
import ir.nursing.nims.student.domain.repository.AuthRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/**
 * وضعیت صفحه ورود؛ خطاهای اعتبارسنجی با شناسه رشته فارسی و
 * خطای سرور با [AppError] نگهداری می‌شود تا در UI به متن فارسی تبدیل شود.
 */
data class LoginUiState(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val isSubmitting: Boolean = false,
    @StringRes val usernameError: Int? = null,
    @StringRes val passwordError: Int? = null,
    @StringRes val serverUrlError: Int? = null,
    val error: AppError? = null,
    val isSuccess: Boolean = false,
)

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val settingsStore: SettingsStore,
    private val hostSelectionInterceptor: HostSelectionInterceptor,
    connectivityObserver: ConnectivityObserver,
) : ViewModel() {

    private val _state = MutableStateFlow(LoginUiState())
    val state: StateFlow<LoginUiState> = _state.asStateFlow()

    init {
        // نمایش آدرس فعلی سرور (ذخیره‌شده یا پیش‌فرض BuildConfig) در فیلد صفحه ورود
        viewModelScope.launch {
            val saved = settingsStore.serverBaseUrl.first()
            _state.update {
                it.copy(serverUrl = saved ?: BuildConfig.BASE_URL)
            }
        }
    }

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = connectivityObserver.isCurrentlyOnline(),
        )

    fun onServerUrlChange(value: String) {
        _state.update { it.copy(serverUrl = value, serverUrlError = null) }
    }

    fun onUsernameChange(value: String) {
        _state.update { it.copy(username = value, usernameError = null) }
    }

    fun onPasswordChange(value: String) {
        _state.update { it.copy(password = value, passwordError = null) }
    }

    fun togglePasswordVisibility() {
        _state.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    /** اعتبارسنجی فارسی و سپس ورود امن با [AuthRepository.login] */
    fun submit() {
        val current = _state.value
        if (current.isSubmitting) return
        val normalizedServer = normalizeServerUrl(current.serverUrl)
        if (normalizedServer == null) {
            _state.update {
                it.copy(serverUrlError = R.string.login_error_server_invalid)
            }
            return
        }
        val usernameError = validateUsername(current.username)
        val passwordError = validatePassword(current.password)
        if (usernameError != null || passwordError != null) {
            _state.update {
                it.copy(usernameError = usernameError, passwordError = passwordError)
            }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(isSubmitting = true, error = null) }
            // ذخیره آدرس سرور پیش از لاگین تا همهٔ درخواست‌ها به مقصد درست بروند
            settingsStore.setServerBaseUrl(normalizedServer.ifBlank { null })
            hostSelectionInterceptor.invalidate()
            authRepository.login(
                // حروف کوچک: نام‌های کاربری سمت سرور مثل st4021 همیشه با حروف کوچک‌اند
                username = normalizeDigits(current.username).trim().lowercase(java.util.Locale.ROOT),
                password = current.password,
            )
                .onSuccess {
                    _state.update { it.copy(isSubmitting = false, isSuccess = true) }
                }
                .onError { appError ->
                    _state.update { it.copy(isSubmitting = false, error = appError) }
                }
        }
    }

    @StringRes
    private fun validateUsername(username: String): Int? {
        val normalized = normalizeDigits(username).trim()
        return when {
            normalized.isBlank() -> R.string.login_error_username_required
            normalized.length < MIN_USERNAME_LENGTH -> R.string.login_error_username_invalid
            normalized.any { !it.isDigit() && it !in 'a'..'z' && it !in 'A'..'Z' } -> R.string.login_error_username_invalid
            else -> null
        }
    }

    @StringRes
    private fun validatePassword(password: String): Int? = when {
        password.isBlank() -> R.string.login_error_password_required
        password.length < MIN_PASSWORD_LENGTH -> R.string.login_error_password_short
        else -> null
    }

    companion object {
        private const val MIN_PASSWORD_LENGTH = 4
        private const val MIN_USERNAME_LENGTH = 3

        /**
         * نرمال‌سازی آدرس سرور؛ خروجی خالی یعنی «پیش‌فرض BuildConfig» و null یعنی نامعتبر:
         * - افزودن خودکار https:// اگر scheme نوشته نشده باشد
         * - افزودن خودکار اسلش پایانی و مسیر api/v1/ اگر در آدرس نباشد
         */
        fun normalizeServerUrl(raw: String): String? {
            var value = raw.trim()
            if (value.isBlank()) return ""
            if (!value.startsWith("http://") && !value.startsWith("https://")) {
                value = "https://$value"
            }
            val url = value.toHttpUrlOrNull() ?: return null
            if (url.scheme !in setOf("http", "https")) return null
            var normalized = url.toString()
            if (!normalized.endsWith("/")) normalized += "/"
            if (!url.encodedPath.contains("/api/")) normalized += "api/v1/"
            return normalized
        }

        /** تبدیل ارقام فارسی/عربی به لاتین برای ارسال صحیح به سرور */
        fun normalizeDigits(value: String): String = buildString {
            value.forEach { ch ->
                append(
                    when (ch) {
                        in '۰'..'۹' -> ('0' + (ch - '۰'))
                        in '٠'..'٩' -> ('0' + (ch - '٠'))
                        else -> ch
                    },
                )
            }
        }
    }
}
