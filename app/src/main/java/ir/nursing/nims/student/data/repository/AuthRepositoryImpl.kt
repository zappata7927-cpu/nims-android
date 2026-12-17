package ir.nursing.nims.student.data.repository

import ir.nursing.nims.student.core.datastore.TokenStore
import ir.nursing.nims.student.core.datastore.UserSessionStore
import ir.nursing.nims.student.core.di.IoDispatcher
import ir.nursing.nims.student.core.network.ApiCaller
import ir.nursing.nims.student.core.network.AuthApi
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.data.local.NimsDatabase
import ir.nursing.nims.student.data.mapper.toEntity
import ir.nursing.nims.student.data.remote.dto.LoginRequest
import ir.nursing.nims.student.domain.repository.AuthRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val authApi: AuthApi,
    private val nimsApi: NimsApi,
    private val tokenStore: TokenStore,
    private val userSessionStore: UserSessionStore,
    private val database: NimsDatabase,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : AuthRepository {

    override val isLoggedIn: Flow<Boolean> = userSessionStore.isLoggedIn

    override suspend fun login(username: String, password: String): AppResult<Unit> =
        ApiCaller.call {
            authApi.login(LoginRequest(username = username, password = password))
        }.mapResult { token ->
            // توکن‌ها فقط در EncryptedSharedPreferences نگهداری می‌شوند
            tokenStore.saveTokens(token.access_token, token.refresh_token)
            userSessionStore.save(
                userId = token.user?.id ?: username,
                fullName = token.user?.full_name ?: username,
                role = token.user?.role ?: "student",
            )
            warmUpProfileCache()
        }

    override suspend fun logout(): Unit = withContext(ioDispatcher) {
        try {
            authApi.logout()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // خطای سرور مانع پاک‌سازی محلی و خروج نمی‌شود
        }
        tokenStore.clear()
        userSessionStore.clear()
        // پاک‌سازی کامل کش آفلاین (لاگ‌بوک، جلسات، پیام‌ها، مهارت‌ها، صف Outbox و تعارض‌ها)
        database.clearAllTables()
    }

    /** کش اولیهٔ پروفایل دانشجو پس از ورود؛ خطا غیرحیاتی است و نادیده گرفته می‌شود */
    private suspend fun warmUpProfileCache() {
        val dto = try {
            nimsApi.studentMe()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } ?: return
        database.userDao().upsert(dto.toEntity(System.currentTimeMillis()))
    }
}
