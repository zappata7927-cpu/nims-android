package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.Serializable

/** یک تغییر برای POST /sync/push */
@Serializable
data class SyncChangeDto(
    val entity: String,
    val local_id: String,
    val data: JsonElement,
    val client_updated_at: String,
    val base_version: Int = 0,
)

@Serializable
data class SyncPushRequest(
    val changes: List<SyncChangeDto>,
)

@Serializable
data class SyncResultDto(
    val local_id: String = "",
    val status: String = "applied",   // applied|duplicate|conflict|rejected
    val server_record: JsonElement? = null,
    val reason: String? = null,
)

@Serializable
data class SyncPushResponse(
    val results: List<SyncResultDto> = emptyList(),
)

/** یک تغییر برای GET /sync/pull */
@Serializable
data class SyncPullChange(
    val entity: String,               // session|logbook_status|message|announcement|notification|skill
    val action: String,               // upsert|delete
    val data: JsonElement,
)

@Serializable
data class SyncPullResponse(
    val server_time: String = "",
    val changes: List<SyncPullChange> = emptyList(),
)
