package ir.nursing.nims.student.domain.model

/** کد OTP اتصال تلگرام از POST /telegram/link */
data class TelegramOtp(
    val code: String,
    val expiresIn: Int,
)

data class TelegramLinkStatus(
    val linked: Boolean,
    val username: String?,
)
