package jp.rankoi.tesma.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks")
    suspend fun getAll(): List<TaskEntity>

    @Query("SELECT COUNT(*) FROM tasks")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET status = :status WHERE id = :id")
    suspend fun updateStatus(id: String, status: String)

    /** issue #5: 提出フラグを更新（status と独立）。 */
    @Query("UPDATE tasks SET submitted = :submitted WHERE id = :id")
    suspend fun updateSubmitted(id: String, submitted: Boolean)

    @Query("UPDATE tasks SET deadline = :deadline, content = :content WHERE id = :id")
    suspend fun updateDeadlineAndContent(id: String, deadline: String, content: String)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteById(id: String)
}
