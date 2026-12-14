package jp.rankoi.tesma.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [TaskEntity::class, SubjectEntity::class], version = 1, exportSchema = false)
abstract class TesMaDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun subjectDao(): SubjectDao

    companion object {
        @Volatile
        private var instance: TesMaDatabase? = null

        fun get(context: Context): TesMaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TesMaDatabase::class.java,
                    "tesma.db"
                ).build().also { instance = it }
            }
    }
}