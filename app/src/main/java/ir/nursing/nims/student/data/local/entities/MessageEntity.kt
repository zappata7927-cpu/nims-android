package ir.nursing.nims.student.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** پیام استاد / اطلاعیه / اعلان — انواع در جدول یکی می‌شوند */
@Entity(tableName = "messages", indices = [Index("isRead"), Index("createdAt")])
data class MessageEntity(
    @PrimaryKey val id: String,
    val senderId: String?,
    val senderName: String?,
    val title: String?,
    val body: String,
    val type: String,               // personal|reminder|revision_request|approval|announcement|notification
    val attachmentUrl: String?,
    val isRead: Boolean,
    val createdAt: String,          // ISO
)
