package ir.nursing.nims.student.domain.repository

import ir.nursing.nims.student.core.util.AppResult
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    val isLoggedIn: Flow<Boolean>

    suspend fun login(username: String, password: String): AppResult<Unit>

    /** خروج: ابطال نشست سرور + پاک‌سازی کامل داده‌های محلی */
    suspend fun logout()
}
