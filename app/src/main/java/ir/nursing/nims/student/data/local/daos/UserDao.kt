package ir.nursing.nims.student.data.local.daos

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import ir.nursing.nims.student.data.local.entities.UserEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserDao {

    @Query("SELECT * FROM user_profile WHERE id = 'me'")
    fun observeProfile(): Flow<UserEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 'me'")
    suspend fun getProfile(): UserEntity?

    @Upsert
    suspend fun upsert(profile: UserEntity)

    @Query("DELETE FROM user_profile")
    suspend fun clear()
}
