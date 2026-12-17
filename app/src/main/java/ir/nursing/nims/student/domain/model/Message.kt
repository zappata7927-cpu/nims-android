package ir.nursing.nims.student.domain.model

import androidx.annotation.StringRes
import ir.nursing.nims.student.R

enum class MessageType(
    val wire: String,
    @StringRes val labelRes: Int,
) {
    PERSONAL("personal", R.string.message_type_personal),
    REMINDER("reminder", R.string.message_type_reminder),
    REVISION_REQUEST("revision_request", R.string.message_type_revision_request),
    APPROVAL("approval", R.string.message_type_approval),
    ANNOUNCEMENT("announcement", R.string.message_type_announcement),
    NOTIFICATION("notification", R.string.message_type_notification);

    companion object {
        fun fromWire(wire: String?): MessageType =
            entries.firstOrNull { it.wire == wire } ?: NOTIFICATION
    }
}

data class Message(
    val id: String,
    val senderId: String?,
    val senderName: String?,
    val title: String?,
    val body: String,
    val type: MessageType,
    val attachmentUrl: String?,
    val isRead: Boolean,
    val createdAt: String,
)
