package ir.nursing.nims.student.data.local.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import ir.nursing.nims.student.data.local.entities.SkillRecordEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SkillRecordDao {

    @Query("SELECT * FROM skill_records WHERE logbookId = :logbookId ORDER BY sortOrder ASC")
    fun observeForLogbook(logbookId: String): Flow<List<SkillRecordEntity>>

    @Query("SELECT * FROM skill_records WHERE logbookId = :logbookId ORDER BY sortOrder ASC")
    suspend fun getForLogbook(logbookId: String): List<SkillRecordEntity>

    @Upsert
    suspend fun upsertAll(records: List<SkillRecordEntity>)

    @Query("DELETE FROM skill_records WHERE logbookId = :logbookId")
    suspend fun deleteForLogbook(logbookId: String)

    @Query("DELETE FROM skill_records")
    suspend fun clearAll()
}
