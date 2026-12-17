package ir.nursing.nims.student.domain.repository

import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.domain.model.Skill
import kotlinx.coroutines.flow.Flow

interface SkillRepository {
    val skills: Flow<List<Skill>>
    val categories: Flow<List<String>>
    suspend fun getSkill(id: String): Skill?
    suspend fun refreshFromServer(): AppResult<Unit>
}
