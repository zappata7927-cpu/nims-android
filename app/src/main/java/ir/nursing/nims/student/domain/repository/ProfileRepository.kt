package ir.nursing.nims.student.domain.repository

import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.StudentProfile
import ir.nursing.nims.student.domain.model.TelegramLinkStatus
import ir.nursing.nims.student.domain.model.TelegramOtp
import kotlinx.coroutines.flow.Flow

/** پروفایل دانشجو (GET /students/me) + اتصال تلگرام */
interface ProfileRepository {
    val profile: Flow<StudentProfile?>
    suspend fun currentProfile(): StudentProfile?
    suspend fun refresh(): AppResult<Unit>

    suspend fun requestTelegramOtp(): AppResult<TelegramOtp>
    suspend fun telegramStatus(): AppResult<TelegramLinkStatus>
    suspend fun telegramUnlink(): AppResult<Unit>
}
