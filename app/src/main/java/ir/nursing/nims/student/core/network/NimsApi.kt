package ir.nursing.nims.student.core.network

import ir.nursing.nims.student.data.remote.dto.AutoEvaluationDto
import ir.nursing.nims.student.data.remote.dto.EvaluationDto
import ir.nursing.nims.student.data.remote.dto.LogbookDto
import ir.nursing.nims.student.data.remote.dto.LogbookMutationResponse
import ir.nursing.nims.student.data.remote.dto.MessageDto
import ir.nursing.nims.student.data.remote.dto.OkResponse
import ir.nursing.nims.student.data.remote.dto.PagedResponse
import ir.nursing.nims.student.data.remote.dto.SessionDto
import ir.nursing.nims.student.data.remote.dto.SkillCategoriesDto
import ir.nursing.nims.student.data.remote.dto.SkillDto
import ir.nursing.nims.student.data.remote.dto.StudentMeDto
import ir.nursing.nims.student.data.remote.dto.SyncPullResponse
import ir.nursing.nims.student.data.remote.dto.SyncPushRequest
import ir.nursing.nims.student.data.remote.dto.SyncPushResponse
import ir.nursing.nims.student.data.remote.dto.TelegramLinkDto
import ir.nursing.nims.student.data.remote.dto.TelegramStatusDto
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * API اصلی اپ دانشجو — مطابق قرارداد /api/v1
 */
interface NimsApi {

    // ---------- دانشجو ----------
    @GET("students/me")
    suspend fun studentMe(): StudentMeDto

    // ---------- جلسات ----------
    @GET("sessions")
    suspend fun sessions(
        @Query("group_id") groupId: String? = null,
        @Query("from") from: String? = null,
        @Query("to") to: String? = null,
    ): PagedResponse<SessionDto>

    // ---------- لاگ‌بوک ----------
    @GET("logbooks")
    suspend fun logbooks(
        @Query("group_id") groupId: String? = null,
        @Query("student_id") studentId: String? = null,
        @Query("status") status: String? = null,
        @Query("page") page: Int = 1,
    ): PagedResponse<LogbookDto>

    @GET("logbooks/{id}")
    suspend fun logbook(@Path("id") id: String): LogbookDto

    @POST("logbooks")
    suspend fun createLogbook(
        @Body body: LogbookDto,
        @Header("Idempotency-Key") idempotencyKey: String? = null,
    ): LogbookMutationResponse

    @PUT("logbooks/{id}")
    suspend fun updateLogbook(
        @Path("id") id: String,
        @Body body: LogbookDto,
    ): LogbookMutationResponse

    @POST("logbooks/{id}/submit")
    suspend fun submitLogbook(
        @Path("id") id: String,
        @Header("Idempotency-Key") idempotencyKey: String,
    ): LogbookMutationResponse

    // ---------- بانک مهارت ----------
    @GET("skills")
    suspend fun skills(
        @Query("category") category: String? = null,
        @Query("q") q: String? = null,
        @Query("active") active: Boolean? = null,
    ): PagedResponse<SkillDto>

    @GET("skills/categories")
    suspend fun skillCategories(): SkillCategoriesDto

    // ---------- پیام و اطلاعیه ----------
    @GET("messages")
    suspend fun messages(
        @Query("box") box: String = "inbox",
        @Query("page") page: Int = 1,
    ): PagedResponse<MessageDto>

    @GET("messages/{id}")
    suspend fun message(@Path("id") id: String): MessageDto

    @POST("messages/{id}/read")
    suspend fun markMessageRead(@Path("id") id: String): OkResponse

    @GET("announcements")
    suspend fun announcements(@Query("page") page: Int = 1): PagedResponse<MessageDto>

    // ---------- ارزیابی ----------
    @GET("evaluations/auto/{studentId}")
    suspend fun autoEvaluation(@Path("studentId") studentId: String): AutoEvaluationDto

    @GET("evaluations")
    suspend fun evaluations(
        @Query("student_id") studentId: String,
        @Query("type") type: String? = null,
    ): PagedResponse<EvaluationDto>

    // ---------- تلگرام ----------
    @POST("telegram/link")
    suspend fun telegramLink(): TelegramLinkDto

    @GET("telegram/status")
    suspend fun telegramStatus(): TelegramStatusDto

    @DELETE("telegram/unlink")
    suspend fun telegramUnlink(): OkResponse

    // ---------- همگام‌سازی ----------
    @POST("sync/push")
    suspend fun syncPush(
        @Body body: SyncPushRequest,
        @Header("Idempotency-Key") idempotencyKey: String? = null,
    ): SyncPushResponse

    @GET("sync/pull")
    suspend fun syncPull(
        @Query("since") since: String? = null,
    ): SyncPullResponse
}
