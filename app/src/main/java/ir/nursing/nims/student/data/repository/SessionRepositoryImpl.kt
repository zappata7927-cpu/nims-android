package ir.nursing.nims.student.data.repository

import ir.nursing.nims.student.core.network.ApiCaller
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.data.local.daos.SessionDao
import ir.nursing.nims.student.data.mapper.toDomain
import ir.nursing.nims.student.data.mapper.toEntity
import ir.nursing.nims.student.domain.model.ClinicalSession
import ir.nursing.nims.student.domain.repository.SessionRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val api: NimsApi,
    private val sessionDao: SessionDao,
) : SessionRepository {

    /** خواندن آفلاین از کش Room */
    override val sessions: Flow<List<ClinicalSession>> =
        sessionDao.observeAll().map { list -> list.map { it.toDomain() } }

    override fun observeSession(id: String): Flow<ClinicalSession?> =
        sessionDao.observeById(id).map { it?.toDomain() }

    override suspend fun getSession(id: String): ClinicalSession? =
        sessionDao.getById(id)?.toDomain()

    override suspend fun refreshFromServer(): AppResult<Unit> =
        ApiCaller.call { api.sessions() }.mapResult { page ->
            sessionDao.upsertAll(page.items.map { it.toEntity() })
        }
}
