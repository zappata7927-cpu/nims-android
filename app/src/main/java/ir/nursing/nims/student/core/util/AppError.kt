package ir.nursing.nims.student.core.util

import androidx.annotation.StringRes
import ir.nursing.nims.student.R

/**
 * کدهای خطای ماشین‌خوان قرارداد API + خطاهای شبکه.
 */
enum class ApiErrorCode {
    INVALID_CREDENTIALS,
    FORBIDDEN,
    NOT_FOUND,
    VALIDATION_ERROR,
    CONFLICT_VERSION,
    LOCKED_APPROVED,
    DUPLICATE,
    IDEMPOTENT_REPLAY,
    NETWORK,
    SESSION_EXPIRED,
    UNKNOWN;

    companion object {
        /** نگاشت کد خطای سرور به enum؛ مقدار ناشناخته null برمی‌گردد تا از روی کد HTTP حدس زده شود */
        fun fromWire(wire: String?): ApiErrorCode? = when (wire) {
            "INVALID_CREDENTIALS" -> INVALID_CREDENTIALS
            "FORBIDDEN" -> FORBIDDEN
            "NOT_FOUND" -> NOT_FOUND
            "VALIDATION_ERROR" -> VALIDATION_ERROR
            "CONFLICT_VERSION" -> CONFLICT_VERSION
            "LOCKED_APPROVED" -> LOCKED_APPROVED
            "DUPLICATE" -> DUPLICATE
            "IDEMPOTENT_REPLAY" -> IDEMPOTENT_REPLAY
            else -> null
        }
    }
}

data class AppError(
    val code: ApiErrorCode,
    val serverMessage: String? = null,
)

/**
 * نگاشت کدهای خطا به متن فارسی منبع (strings.xml).
 * پیام فارسی سرور (detail) در اولویت نمایش است.
 */
object ErrorMessages {

    @StringRes
    fun resFor(code: ApiErrorCode): Int = when (code) {
        ApiErrorCode.INVALID_CREDENTIALS -> R.string.error_invalid_credentials
        ApiErrorCode.FORBIDDEN -> R.string.error_forbidden
        ApiErrorCode.NOT_FOUND -> R.string.error_not_found
        ApiErrorCode.VALIDATION_ERROR -> R.string.error_validation
        ApiErrorCode.CONFLICT_VERSION -> R.string.error_conflict_version
        ApiErrorCode.LOCKED_APPROVED -> R.string.error_locked_approved
        ApiErrorCode.DUPLICATE -> R.string.error_duplicate
        ApiErrorCode.IDEMPOTENT_REPLAY -> R.string.error_idempotent_replay
        ApiErrorCode.NETWORK -> R.string.error_network
        ApiErrorCode.SESSION_EXPIRED -> R.string.error_session_expired
        ApiErrorCode.UNKNOWN -> R.string.error_unknown
    }
}
