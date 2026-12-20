package jp.rankoi.tesma

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import jp.rankoi.tesma.data.local.TesMaDatabase
import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.data.repository.TaskRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate
import java.util.UUID

/**
 * issue #5 レビュー指摘（完了と提出の独立フラグ化）の DB 層検証:
 * - v1 → v2 マイグレーション: §8 のデータ保全（アップデートしても登録データが消えてはいけない）
 *   を実 DB で実証する。v1 スキーマのファイル DB を手動作成し、Room（v2 + MIGRATION_1_2）
 *   で開き直して、既存行が保持され submitted 列が DEFAULT 0（未提出）で追加されることを確認する。
 * - submitted フラグの往復: status（完了）と独立して立つ・下がる。
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class DatabaseMigrationTest {

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    /** v1 → v2 マイグレーション: 既存行の保全 + submitted 列の追加（DEFAULT 0）。 */
    @Test
    fun migrationPreservesExistingRowsAndAddsSubmittedColumn() = runBlocking {
        // 1. v1 スキーマ（submitted 列なし）のファイル DB を手動作成する
        val dbName = "migration-test-${UUID.randomUUID()}.db"
        val rawDb = context().openOrCreateDatabase(dbName, Context.MODE_PRIVATE, null)
        try {
            rawDb.execSQL(
                "CREATE TABLE `tasks` (`id` TEXT NOT NULL, `subject` TEXT NOT NULL, " +
                    "`type` TEXT NOT NULL, `deadline` TEXT NOT NULL, `alertDays` INTEGER NOT NULL, " +
                    "`link` TEXT NOT NULL, `memo` TEXT NOT NULL, `status` TEXT NOT NULL, " +
                    "`createdAt` INTEGER NOT NULL, `content` TEXT NOT NULL, PRIMARY KEY(`id`))"
            )
            rawDb.execSQL(
                "CREATE TABLE `subjects` (`name` TEXT NOT NULL, `color` TEXT NOT NULL, PRIMARY KEY(`name`))"
            )
            rawDb.execSQL(
                "INSERT INTO tasks (id, subject, type, deadline, alertDays, link, memo, status, createdAt, content) " +
                    "VALUES ('t-legacy', '数学III', '課題', '2026-12-20', 3, '', '', '未完了', 0, 'x')"
            )
            rawDb.setVersion(1) // Room に旧バージョン（v1）として認識させる
        } finally {
            rawDb.close()
        }

        // 2. Room（v2 + MIGRATION_1_2）で開き直す
        val db = Room.databaseBuilder(context(), TesMaDatabase::class.java, dbName)
            .addMigrations(TesMaDatabase.MIGRATION_1_2)
            .build()
        try {
            val repo = TaskRepository(db.taskDao(), db.subjectDao())
            val legacy = repo.getAll().first { it.id == "t-legacy" }
            // §8: 既存行は消えない
            assertEquals("数学III", legacy.subject)
            assertEquals("未完了", legacy.status)
            // 新列は DEFAULT 0（未提出）
            assertFalse("既存行は未提出", legacy.isSubmitted)

            // 3. submitted 列が書き込み可能（マイグレーション後に正常使える）
            repo.updateSubmitted("t-legacy", true)
            assertTrue(repo.getAll().first { it.id == "t-legacy" }.isSubmitted)
        } finally {
            db.close()
        }
    }

    /** submitted フラグの往復。status（完了）と独立していること。 */
    @Test
    fun submittedFlagRoundTripIsIndependentFromStatus() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context(), TesMaDatabase::class.java).build()
        try {
            val repo = TaskRepository(db.taskDao(), db.subjectDao())
            val task = Task(
                id = "t-submit",
                subject = "数学III",
                type = Task.TYPE_ASSIGNMENT,
                deadline = LocalDate.of(2026, 12, 20),
                alertDays = 3,
                link = "",
                memo = "",
                status = Task.STATUS_COMPLETED,
                submitted = false,
                createdAt = System.currentTimeMillis(),
                content = "x",
                customColor = "#007bff"
            )
            repo.insert(task)

            // 提出: status は「完了」のまま、submitted のみ立つ（独立フラグ）
            repo.updateSubmitted("t-submit", true)
            val submitted = repo.getAll().first { it.id == "t-submit" }
            assertTrue("submitted は立つ", submitted.isSubmitted)
            assertTrue("status と独立（完了のまま）", submitted.isCompleted)

            // 取り消し: submitted のみ下がる
            repo.updateSubmitted("t-submit", false)
            val unsubmitted = repo.getAll().first { it.id == "t-submit" }
            assertFalse("submitted は下がる", unsubmitted.isSubmitted)
            assertTrue("status は変わらない", unsubmitted.isCompleted)
        } finally {
            db.close()
        }
    }
}