package ir.nursing.nims.student.core.datastore

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.userSessionDataStore by preferencesDataStore(name = "nims_user_session")

/**
 * اطلاعات نشست کاربر (شناسه، نام، نقش) در DataStore؛ مبنای «ورود موفق» کلاینت.
 */
@Singleton
class UserSessionStore @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    data class UserSession(
        val userId: String,
        val fullName: String,
        val role: String,
    )

    private object Keys {
        val USER_ID = stringPreferencesKey("user_id")
        val FULL_NAME = stringPreferencesKey("full_name")
        val ROLE = stringPreferencesKey("role")
    }

    val sessionFlow: Flow<UserSession?> = context.userSessionDataStore.data.map { prefs ->
        val userId = prefs[Keys.USER_ID]
        if (userId.isNullOrBlank()) {
            null
        } else {
            UserSession(
                userId = userId,
                fullName = prefs[Keys.FULL_NAME] ?: "",
                role = prefs[Keys.ROLE] ?: "",
            )
        }
    }

    val isLoggedIn: Flow<Boolean> = sessionFlow
        .map { it != null }
        .distinctUntilChanged()

    suspend fun save(userId: String, fullName: String, role: String) {
        context.userSessionDataStore.edit { prefs ->
            prefs[Keys.USER_ID] = userId
            prefs[Keys.FULL_NAME] = fullName
            prefs[Keys.ROLE] = role
        }
    }

    suspend fun clear() {
        context.userSessionDataStore.edit { prefs ->
            prefs.remove(Keys.USER_ID)
            prefs.remove(Keys.FULL_NAME)
            prefs.remove(Keys.ROLE)
        }
    }
}
