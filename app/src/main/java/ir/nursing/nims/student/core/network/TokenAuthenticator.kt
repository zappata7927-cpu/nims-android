package ir.nursing.nims.student.core.network

import ir.nursing.nims.student.core.datastore.TokenStore
import ir.nursing.nims.student.data.remote.dto.RefreshRequest
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.runBlocking
import okhttp3.Authenticator
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route

/**
 * تمدید خودکار توکن روی پاسخ 401:
 * یک بار refresh با refresh_token انجام و درخواست با توکن جدید تکرار می‌شود؛
 * در صورت شکست refresh، نشست باطل و کاربر به صفحه ورود هدایت می‌شود.
 */
@Singleton
class TokenAuthenticator @Inject constructor(
    private val tokenStore: TokenStore,
    private val authApi: AuthApi,
) : Authenticator {

    override fun authenticate(route: Route?, response: Response): Request? {
        // حداکثر یک تلاش تکرار برای هر درخواست
        if (responseCount(response) >= 2) return null

        synchronized(this) {
            val currentToken = tokenStore.peekAccessToken()
                ?: return null // اصلاً توکن نداریم؛ کاربر وارد نشده

            val tokenInRequest = response.request.header("Authorization")
                ?.removePrefix("Bearer ")
                ?.takeIf { it.isNotBlank() }

            // اگر درخواست با توکن تازه‌ترِ (refresh شده توسط نخ دیگر) رفته باشد، فقط تکرار کن
            if (tokenInRequest != null && tokenInRequest != currentToken) {
                return response.request.newBuilder()
                    .header("Authorization", "Bearer $currentToken")
                    .build()
            }

            val refreshed = runBlocking { refreshTokenOnce() }
            return if (refreshed) {
                val newToken = tokenStore.peekAccessToken() ?: return null
                response.request.newBuilder()
                    .header("Authorization", "Bearer $newToken")
                    .build()
            } else {
                // refresh ناموفق — نشست منقضی است
                tokenStore.clear(markSessionExpired = true)
                null
            }
        }
    }

    private suspend fun refreshTokenOnce(): Boolean {
        val refreshToken = tokenStore.peekRefreshToken() ?: return false
        return try {
            val response = authApi.refresh(RefreshRequest(refresh_token = refreshToken))
            if (response.access_token.isNotBlank()) {
                tokenStore.saveTokens(response.access_token, response.refresh_token)
                true
            } else {
                false
            }
        } catch (e: Exception) {
            false
        }
    }

    private fun responseCount(response: Response): Int {
        var count = 1
        var prior = response.priorResponse
        while (prior != null) {
            count++
            prior = prior.priorResponse
        }
        return count
    }
}
