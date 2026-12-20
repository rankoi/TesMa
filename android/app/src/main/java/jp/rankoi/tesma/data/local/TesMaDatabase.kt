package jp.rankoi.tesma.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [TaskEntity::class, SubjectEntity::class], version = 2, exportSchema = false)
abstract class TesMaDatabase : RoomDatabase() {
    abstract fun taskDao(): TaskDao
    abstract fun subjectDao(): SubjectDao

    companion object {
        @Volatile
        private var instance: TesMaDatabase? = null

        /**
         * v1 → v2: tasks に submitted 列を追加（issue #5 レビュー指摘: 完了と提出を独立フラグに）。
         * §8 のデータ保全（アップデートしても登録データが消えてはいけない）のため、破壊的
         * マイグレーションではなく ALTER TABLE ADD COLUMN（既存行は DEFAULT 0）を使う。
         */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN submitted INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun get(context: Context): TesMaDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TesMaDatabase::class.java,
                    "tesma.db"
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
