package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class TelegramLinkDto(
    val otp_code: String = "",
    val expires_in: Int = 300,
)

@Serializable
data class TelegramStatusDto(
    val linked: Boolean = false,
    val telegram_username: String? = null,
)
