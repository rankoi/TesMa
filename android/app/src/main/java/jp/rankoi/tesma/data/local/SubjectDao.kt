package jp.rankoi.tesma.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SubjectDao {
    @Query("SELECT * FROM subjects")
    fun observeAll(): Flow<List<SubjectEntity>>

    @Query("SELECT * FROM subjects")
    suspend fun getAll(): List<SubjectEntity>

    @Query("SELECT COUNT(*) FROM subjects")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(subjects: List<SubjectEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(subject: SubjectEntity)

    @Query("SELECT COUNT(*) FROM subjects WHERE name = :name")
    suspend fun countByName(name: String): Int

    @Query("UPDATE subjects SET color = :color WHERE name = :name")
    suspend fun updateColor(name: String, color: String)

    @Query("UPDATE subjects SET name = :newName, color = :color WHERE name = :oldName")
    suspend fun rename(oldName: String, newName: String, color: String)

    @Query("DELETE FROM subjects WHERE name = :name")
    suspend fun deleteByName(name: String)
}