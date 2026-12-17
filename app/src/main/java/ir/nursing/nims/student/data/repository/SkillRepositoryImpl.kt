package ir.nursing.nims.student.data.repository

import ir.nursing.nims.student.core.network.ApiCaller
import ir.nursing.nims.student.core.network.NimsApi
import ir.nursing.nims.student.core.util.AppResult
import ir.nursing.nims.student.data.local.daos.SkillDao
import ir.nursing.nims.student.data.mapper.toDomain
import ir.nursing.nims.student.data.mapper.toEntity
import ir.nursing.nims.student.domain.model.Skill
import ir.nursing.nims.student.domain.repository.SkillRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

@Singleton
class SkillRepositoryImpl @Inject constructor(
    private val api: NimsApi,
    private val skillDao: SkillDao,
) : SkillRepository {

    /** بانک مهارت از کش محلی؛ فقط مهارت‌های فعال برای فرم نمایش داده می‌شود */
    override val skills: Flow<List<Skill>> =
        skillDao.observeActive().map { list -> list.map { it.toDomain() } }

    /** دسته‌ها = نام بخش‌ها؛ از رکوردهای کش استخراج می‌شود */
    override val categories: Flow<List<String>> = skillDao.observeCategories()

    override suspend fun getSkill(id: String): Skill? =
        skillDao.getById(id)?.toDomain()

    override suspend fun refreshFromServer(): AppResult<Unit> =
        ApiCaller.call { api.skills() }.mapResult { page ->
            skillDao.upsertAll(page.items.map { it.toEntity() })
        }
}
