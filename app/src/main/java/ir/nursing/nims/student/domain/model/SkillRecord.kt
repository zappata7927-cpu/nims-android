package ir.nursing.nims.student.domain.model

import androidx.annotation.StringRes
import ir.nursing.nims.student.R

/**
 * رکورد مهارت انجام‌شده در جلسه.
 * سطوح مشارکت قرارداد: 1 مشاهده، 2 با راهنمایی، 3 با نظارت مستقیم، 4 مستقل در محدوده صلاحیت.
 */
data class SkillRecord(
    val localId: String,
    val skillId: String?,
    val customName: String?,
    val count: Int,
    val participationLevel: Int,
    val mastery: Int,
    val needsRetraining: Boolean,
    val notes: String,
    val skillName: String? = null, // برای نمایش؛ از بانک مهارت حل می‌شود
) {
    val displayName: String
        get() = customName?.takeIf { it.isNotBlank() } ?: skillName ?: ""
}

object ParticipationLevels {

    @StringRes
    fun labelRes(level: Int): Int = when (level) {
        1 -> R.string.participation_1
        2 -> R.string.participation_2
        3 -> R.string.participation_3
        else -> R.string.participation_4
    }
}
