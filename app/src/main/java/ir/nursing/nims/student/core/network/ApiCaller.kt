package ir.nursing.nims.student.core.network

import ir.nursing.nims.student.core.util.ApiErrorCode
import ir.nursing.nims.student.core.util.AppError
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.data.remote.dto.ErrorResponse
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

/**
 * تبدیل فراخوانی‌های Retrofit به AppResult با نگاشت خطاها.
 * CancellationException دوباره پرتاب می‌شود تا لغو coroutine درست کار کند.
 */
object ApiCaller {

    private val errorJson = Json { ignoreUnknownKeys = true }

    suspend fun <T> call(block: suspend () -> T): AppResult<T> = try {
        AppResult.Success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: HttpException) {
        AppResult.Error(fromHttpException(e))
    } catch (e: IOException) {
        AppResult.Error(AppError(ApiErrorCode.NETWORK))
    } catch (e: Exception) {
        AppResult.Error(AppError(ApiErrorCode.UNKNOWN, e.message))
    }

    fun fromHttpException(e: HttpException): AppError {
        val parsed = e.response()?.errorBody()?.string()?.let { body ->
            runCatching { errorJson.decodeFromString<ErrorResponse>(body) }.getOrNull()
        }
        val code = ApiErrorCode.fromWire(parsed?.code) ?: when (e.code()) {
            400, 422 -> ApiErrorCode.VALIDATION_ERROR
            401 -> ApiErrorCode.SESSION_EXPIRED
            403 -> ApiErrorCode.FORBIDDEN
            404 -> ApiErrorCode.NOT_FOUND
            409 -> ApiErrorCode.CONFLICT_VERSION
            else -> ApiErrorCode.UNKNOWN
        }
        return AppError(code = code, serverMessage = parsed?.detail)
    }

    /** کد خطا از بدنه پاسخ (برای مسیرهای sync که HttpException را دستی مدیریت می‌کنند) */
    fun parseErrorCode(e: HttpException): Pair<ApiErrorCode, String?> {
        val parsed = e.response()?.errorBody()?.string()?.let { body ->
            runCatching { errorJson.decodeFromString<ErrorResponse>(body) }.getOrNull()
        }
        val code = ApiErrorCode.fromWire(parsed?.code) ?: when (e.code()) {
            400, 422 -> ApiErrorCode.VALIDATION_ERROR
            401 -> ApiErrorCode.SESSION_EXPIRED
            403 -> ApiErrorCode.FORBIDDEN
            404 -> ApiErrorCode.NOT_FOUND
            409 -> ApiErrorCode.CONFLICT_VERSION
            else -> ApiErrorCode.UNKNOWN
        }
        return code to parsed?.detail
    }
}
