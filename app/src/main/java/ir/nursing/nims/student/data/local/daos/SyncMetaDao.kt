package ir.nursing.nims.student.data.local.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import ir.nursing.nims.student.data.local.entities.SyncMetaEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SyncMetaDao {

    @Query("SELECT value FROM sync_meta WHERE `key` = :key")
    suspend fun get(key: String): String?

    @Query("SELECT value FROM sync_meta WHERE `key` = :key")
    fun observe(key: String): Flow<String?>

    @Upsert
    suspend fun put(entity: SyncMetaEntity)

    suspend fun putKeyValue(key: String, value: String) {
        put(SyncMetaEntity(key = key, value = value))
    }

    @Query("DELETE FROM sync_meta")
    suspend fun clear()
}
