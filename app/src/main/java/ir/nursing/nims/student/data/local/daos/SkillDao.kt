package ir.nursing.nims.student.data.local.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import ir.nursing.nims.student.data.local.entities.SkillEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SkillDao {

    @Upsert
    suspend fun upsertAll(skills: List<SkillEntity>)

    @Query("SELECT * FROM skills WHERE isActive = 1 ORDER BY category ASC, name ASC")
    fun observeActive(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills ORDER BY category ASC, name ASC")
    fun observeAll(): Flow<List<SkillEntity>>

    @Query("SELECT * FROM skills WHERE id = :id")
    suspend fun getById(id: String): SkillEntity?

    @Query("SELECT DISTINCT category FROM skills ORDER BY category ASC")
    fun observeCategories(): Flow<List<String>>

    @Query("DELETE FROM skills WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM skills")
    suspend fun clearAll()
}
