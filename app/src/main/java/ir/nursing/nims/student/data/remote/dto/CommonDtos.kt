package ir.nursing.nims.student.data.remote.dto

import kotlinx.serialization.Serializable

/** پاسخ عمومی لیست‌شده قرارداد API: {"items":[...], "total", "page"} */
@Serializable
data class PagedResponse<T>(
    val items: List<T> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
)

@Serializable
data class OkResponse(
    val ok: Boolean = true,
)

/** قالب خطای قرارداد: {"detail": "پیام فارسی", "code": "MACHINE_CODE"} */
@Serializable
data class ErrorResponse(
    val detail: String? = null,
    val code: String? = null,
)
