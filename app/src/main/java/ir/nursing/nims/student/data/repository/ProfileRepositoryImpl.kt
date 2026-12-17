package ir.nursing.nims.student.data.repository

import ir.nursing.nims.student.core.network.ApiCaller
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.core.datastore.SettingsStore
import ir.nursing.nims.student.data.local.daos.UserDao
import ir.nursing.nims.student.data.mapper.toDomain
import ir.nursing.nims.student.data.mapper.toEntity
import ir.nursing.nims.student.domain.model.StudentProfile
import ir.nursing.nims.student.domain.model.TelegramLinkStatus
import ir.nursing.nims.student.domain.model.TelegramOtp
import ir.nursing.nims.student.domain.repository.ProfileRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val api: NimsApi,
    private val userDao: UserDao,
    private val settingsStore: SettingsStore,
) : ProfileRepository {

    /** خواندن آفلاین از کش Room (GET /students/me) */
    override val profile: Flow<StudentProfile?> =
        userDao.observeProfile().map { entity -> entity?.toDomain() }

    override suspend fun currentProfile(): StudentProfile? =
        userDao.getProfile()?.toDomain()

    override suspend fun refresh(): AppResult<Unit> =
        ApiCaller.call { api.studentMe() }.mapResult { dto ->
            userDao.upsert(dto.toEntity(System.currentTimeMillis()))
        }

    override suspend fun requestTelegramOtp(): AppResult<TelegramOtp> =
        ApiCaller.call { api.telegramLink() }.mapResult { dto ->
            TelegramOtp(code = dto.otp_code, expiresIn = dto.expires_in)
        }

    override suspend fun telegramStatus(): AppResult<TelegramLinkStatus> =
        ApiCaller.call { api.telegramStatus() }.mapResult { dto ->
            settingsStore.setTelegram(dto.linked, dto.telegram_username)
            TelegramLinkStatus(linked = dto.linked, username = dto.telegram_username)
        }

    override suspend fun telegramUnlink(): AppResult<Unit> =
        ApiCaller.call { api.telegramUnlink() }.mapResult {
            settingsStore.clearTelegram()
        }
}
