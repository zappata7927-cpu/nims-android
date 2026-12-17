package ir.nursing.nims.student.core.network

import ir.nursing.nims.student.data.remote.dto.LoginRequest
import ir.nursing.nims.student.data.remote.dto.OkResponse
import ir.nursing.nims.student.data.remote.dto.RefreshRequest
import ir.nursing.nims.student.data.remote.dto.TokenResponse
import ir.nursing.nims.student.data.remote.dto.UserDto
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

/**
 * API احراز هویت — روی کلاینت HTTP بدون interceptor/authenticator ساخته می‌شود
 * تا چرخه وابستگی با TokenAuthenticator ایجاد نشود.
 */
interface AuthApi {

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): TokenResponse

    @POST("auth/refresh")
    suspend fun refresh(@Body body: RefreshRequest): TokenResponse

    @POST("auth/logout")
    suspend fun logout(): OkResponse

    @GET("auth/me")
    suspend fun me(): UserDto
}
