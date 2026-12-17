package ir.nursing.nims.student.domain.repository

import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.ClinicalSession
import kotlinx.coroutines.flow.Flow

interface SessionRepository {
    val sessions: Flow<List<ClinicalSession>>
    fun observeSession(id: String): Flow<ClinicalSession?>
    suspend fun getSession(id: String): ClinicalSession?
    suspend fun refreshFromServer(): AppResult<Unit>
}
