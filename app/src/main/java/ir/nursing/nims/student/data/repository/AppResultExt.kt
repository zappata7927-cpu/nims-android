package ir.nursing.nims.student.data.repository

import ir.nursing.nims.student.core.util.AppResult

/**
 * تبدیل مقدار AppResult با حفظ خطا.
 * نام map با Flow.map تداخل import دارد؛ در مخزن‌ها از این helper استفاده می‌شود.
 */
internal inline fun <T, R> AppResult<T>.mapResult(transform: (T) -> R): AppResult<R> = when (this) {
    is AppResult.Success -> AppResult.Success(transform(data))
    is AppResult.Error -> this
}
