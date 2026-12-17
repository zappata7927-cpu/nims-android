package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class MessageDto(
    val id: String = "",
    val sender_id: String? = null,
    val sender_name: String? = null,
    val recipient_id: String? = null,
    val title: String? = null,
    val body: String = "",
    val type: String = "personal",
    val attachment_url: String? = null,
    val is_read: Boolean = false,
    val created_at: String = "",
)
