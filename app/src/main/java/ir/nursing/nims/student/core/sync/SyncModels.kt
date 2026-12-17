package ir.nursing.nims.student.core.sync

/**
 * مدل‌های همگام‌سازی: نوع عملیات صف، نتیجه push سرور و خلاصه اجرای sync.
 */

enum class OutboxOp(val wire: String) {
    UPSERT("upsert"),
    SUBMIT("submit");

    companion object {
        fun fromWire(wire: String): OutboxOp =
            entries.firstOrNull { it.wire == wire } ?: UPSERT
    }
}

enum class PushResultStatus(val wire: String) {
    APPLIED("applied"),
    DUPLICATE("duplicate"),
    CONFLICT("conflict"),
    REJECTED("rejected");

    companion object {
        fun fromWire(wire: String): PushResultStatus =
            entries.firstOrNull { it.wire == wire } ?: REJECTED
    }
}

/** خلاصه یک اجرای کامل sync (push + pull) */
data class SyncOutcome(
    val pushed: Int = 0,
    val duplicates: Int = 0,
    val conflicts: Int = 0,
    val rejected: Int = 0,
    val submitted: Int = 0,
    val pulled: Int = 0,
    val errors: List<String> = emptyList(),
) {
    fun mergeError(message: String): SyncOutcome = copy(errors = errors + message)
}
