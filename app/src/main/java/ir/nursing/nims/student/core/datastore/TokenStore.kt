package ir.nursing.nims.student.core.datastore

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.locks.ReentrantLock
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.concurrent.withLock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ذخیره‌سازی توکن‌های دسترسی/تمدید در EncryptedSharedPreferences.
 * اگر KeyStore دستگاه در دسترس نباشد، با SharedPreferences معمولی ادامه می‌دهیم
 * (بکاپِ این فایل‌ها در backup_rules.xml مستثنی شده است).
 */
@Singleton
class TokenStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val prefsLock = ReentrantLock()
    private val prefs by lazy { prefsLock.withLock { createPrefs() } }

    private val _sessionExpired = MutableStateFlow(false)
    val sessionExpired: StateFlow<Boolean> = _sessionExpired.asStateFlow()

    private fun createPrefs(): SharedPreferences = try {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    } catch (e: Exception) {
        context.getSharedPreferences(FALLBACK_NAME, Context.MODE_PRIVATE)
    }

    fun peekAccessToken(): String? = prefs.getString(KEY_ACCESS, null)

    fun peekRefreshToken(): String? = prefs.getString(KEY_REFRESH, null)

    val hasSession: Boolean
        get() = peekAccessToken() != null || peekRefreshToken() != null

    fun saveTokens(accessToken: String, refreshToken: String) {
        prefs.edit()
            .putString(KEY_ACCESS, accessToken)
            .putString(KEY_REFRESH, refreshToken)
            .apply()
    }

    /** پاک‌سازی توکن‌ها؛ در پایان نشست ناشی از انقضا، رویداد sessionExpired صادر می‌شود */
    fun clear(markSessionExpired: Boolean = false) {
        prefs.edit().clear().apply()
        if (markSessionExpired) _sessionExpired.value = true
    }

    fun consumeSessionExpired() {
        _sessionExpired.value = false
    }

    companion object {
        const val PREFS_NAME = "nims_secure_prefs"
        const val FALLBACK_NAME = "nims_fallback_prefs"
        private const val KEY_ACCESS = "access_token"
        private const val KEY_REFRESH = "refresh_token"
    }
}
