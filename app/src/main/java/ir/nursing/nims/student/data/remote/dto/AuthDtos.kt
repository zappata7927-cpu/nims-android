package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val username: String,
    val password: String,
)

@Serializable
data class RefreshRequest(
    val refresh_token: String,
)

@Serializable
data class UserDto(
    val id: String = "",
    val username: String = "",
    val full_name: String = "",
    val role: String = "",
)

@Serializable
data class TokenResponse(
    val access_token: String = "",
    val refresh_token: String = "",
    val token_type: String = "bearer",
    val user: UserDto? = null,
)
