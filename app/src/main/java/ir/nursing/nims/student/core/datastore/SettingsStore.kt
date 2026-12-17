package ir.nursing.nims.student.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "nims_settings")

/**
 * تنظیمات کاربر در DataStore Preferences.
 */
@Singleton
class SettingsStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    data class TelegramState(
        val linked: Boolean,
        val username: String?,
    )

    private object Keys {
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_enabled")
        val TELEGRAM_LINKED = booleanPreferencesKey("telegram_linked")
        val TELEGRAM_USERNAME = stringPreferencesKey("telegram_username")
        val SERVER_BASE_URL = stringPreferencesKey("server_base_url")
    }

    val autoSyncEnabled: Flow<Boolean> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.AUTO_SYNC] ?: true
    }

    val telegramState: Flow<TelegramState> = context.settingsDataStore.data.map { prefs ->
        TelegramState(
            linked = prefs[Keys.TELEGRAM_LINKED] ?: false,
            username = prefs[Keys.TELEGRAM_USERNAME],
        )
    }

    /**
     * آدرس سرور انتخابی کاربر؛ اگر null باشد از [BuildConfig.BASE_URL] استفاده می‌شود.
     * در صفحه ورود قابل ویرایش است تا یک APK برای همهٔ سرورها کار کند.
     */
    val serverBaseUrl: Flow<String?> = context.settingsDataStore.data.map { prefs ->
        prefs[Keys.SERVER_BASE_URL]
    }

    /** ذخیره آدرس سرور؛ مقدار null یعنی بازگشت به پیش‌فرض BuildConfig */
    suspend fun setServerBaseUrl(value: String?) {
        context.settingsDataStore.edit { prefs ->
            if (value.isNullOrBlank()) prefs.remove(Keys.SERVER_BASE_URL) else prefs[Keys.SERVER_BASE_URL] = value
        }
    }

    suspend fun setAutoSync(enabled: Boolean) {
        context.settingsDataStore.edit { it[Keys.AUTO_SYNC] = enabled }
    }

    suspend fun setTelegram(linked: Boolean, username: String?) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.TELEGRAM_LINKED] = linked
            if (username != null) prefs[Keys.TELEGRAM_USERNAME] = username else prefs.remove(Keys.TELEGRAM_USERNAME)
        }
    }

    suspend fun clearTelegram() {
        context.settingsDataStore.edit { prefs ->
            prefs.remove(Keys.TELEGRAM_LINKED)
            prefs.remove(Keys.TELEGRAM_USERNAME)
        }
    }
}
