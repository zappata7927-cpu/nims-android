package ir.nursing.nims.student.core.offline

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * آرشیو تعارض — سیاست server_wins_with_backup:
 * نسخه سرور حفظ می‌شود و نسخه محلی اینجا بایگانی می‌گردد؛ هیچ داده‌ای حذف نمی‌شود.
 */
@Entity(tableName = "conflict_backup")
data class ConflictBackupEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entityId: String,
    val entity: String,
    val localPayloadJson: String,
    val serverRecordJson: String?,
    val reason: String?,
    val conflictAt: Long,
    val acknowledged: Boolean = false,
)

@Dao
interface ConflictBackupDao {

    @Insert
    suspend fun insert(item: ConflictBackupEntity): Long

    @Query("SELECT * FROM conflict_backup WHERE acknowledged = 0 ORDER BY conflictAt DESC")
    fun unacknowledged(): Flow<List<ConflictBackupEntity>>

    @Query("SELECT COUNT(*) FROM conflict_backup WHERE acknowledged = 0")
    fun unacknowledgedCount(): Flow<Int>

    @Query("UPDATE conflict_backup SET acknowledged = 1 WHERE id = :id")
    suspend fun acknowledge(id: Long)

    @Query("DELETE FROM conflict_backup")
    suspend fun clearAll()
}
