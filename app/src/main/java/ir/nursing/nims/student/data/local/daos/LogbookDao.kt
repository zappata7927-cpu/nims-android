package ir.nursing.nims.student.data.local.daos

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import ir.nursing.nims.student.data.local.entities.LogbookEntity
import ir.nursing.nims.student.data.local.entities.StatusHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface LogbookDao {

    @Upsert
    suspend fun upsert(entity: LogbookEntity)

    @Upsert
    suspend fun upsertAll(entities: List<LogbookEntity>)

    @Query("SELECT * FROM logbooks ORDER BY date DESC, sessionNumber ASC")
    fun observeAll(): Flow<List<LogbookEntity>>

    @Query("SELECT * FROM logbooks WHERE status = :status ORDER BY date DESC, sessionNumber ASC")
    fun observeByStatus(status: String): Flow<List<LogbookEntity>>

    @Query("SELECT * FROM logbooks WHERE id = :id")
    fun observeById(id: String): Flow<LogbookEntity?>

    @Query("SELECT * FROM logbooks WHERE id = :id")
    suspend fun getById(id: String): LogbookEntity?

    @Query("SELECT * FROM logbooks WHERE sessionId = :sessionId LIMIT 1")
    suspend fun getBySessionId(sessionId: String): LogbookEntity?

    @Query("SELECT * FROM logbooks WHERE pendingSync = 1")
    suspend fun getPendingSync(): List<LogbookEntity>

    @Query("SELECT COUNT(*) FROM logbooks WHERE status = :status")
    suspend fun countByStatus(status: String): Int

    @Query(
        "UPDATE logbooks SET status = :status, version = :version, baseVersion = :version, " +
            "serverUpdatedAt = :serverUpdatedAt, pendingSync = 0, syncError = NULL WHERE id = :id"
    )
    suspend fun applyServerState(id: String, status: String, version: Int, serverUpdatedAt: String?)

    @Query("UPDATE logbooks SET syncError = :error WHERE id = :id")
    suspend fun setSyncError(id: String, error: String?)

    @Query("DELETE FROM logbooks WHERE id = :id")
    suspend fun delete(id: String)

    @Query("DELETE FROM logbooks")
    suspend fun clearAll()

    // ----- تاریخچه وضعیت -----

    @Query("SELECT * FROM status_history WHERE logbookId = :logbookId ORDER BY at ASC")
    fun observeHistory(logbookId: String): Flow<List<StatusHistoryEntity>>

    @Query("SELECT * FROM status_history WHERE logbookId = :logbookId ORDER BY at ASC")
    suspend fun getHistory(logbookId: String): List<StatusHistoryEntity>

    @Query("SELECT * FROM status_history WHERE logbookId = :logbookId ORDER BY at DESC LIMIT 1")
    suspend fun latestHistory(logbookId: String): StatusHistoryEntity?

    @Insert
    suspend fun insertHistory(entries: List<StatusHistoryEntity>)

    @Query("DELETE FROM status_history WHERE logbookId = :logbookId")
    suspend fun deleteHistory(logbookId: String)

    @Query("DELETE FROM status_history")
    suspend fun clearHistory()
}
