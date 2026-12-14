package jp.rankoi.tesma

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import jp.rankoi.tesma.data.local.TesMaDatabase
import jp.rankoi.tesma.data.model.Subject
import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.data.repository.SubjectRepository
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

/**
 * Robolectric による教科 CRUD の JVM 上検証（移植側追加: 教科名管理）。
 *
 * 学年変更対応として教科の追加・名前変更・色更新・削除が Room で正しく動作すること、
 * および教科をリネームした際に関連タスクの教科名は変更されず・教科色が既定 #007bff
 * に戻ること（§4.2 / §5 の本家モデル忠実）を確認する。
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class SubjectCrudTest {

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun inMemoryDb(): TesMaDatabase =
        Room.inMemoryDatabaseBuilder(context(), TesMaDatabase::class.java).build()

    @Test
    fun insertSubject() = runBlocking {
        val db = inMemoryDb()
        val repo = SubjectRepository(db.subjectDao())
        repo.insert(Subject("新教科", "#FF0000"))
        assertTrue("追加した教科が存在する", repo.exists("新教科"))
        val all = repo.getAll()
        assertEquals(1, all.size)
        assertEquals("#FF0000", all.first().color)
        db.close()
    }

    @Test
    fun renameSubjectUpdatesNameAndColor() = runBlocking {
        val db = inMemoryDb()
        val repo = SubjectRepository(db.subjectDao())
        repo.insert(Subject("旧名称", "#FF0000"))
        repo.rename("旧名称", "新名称", "#00FF00")
        assertFalse("旧名は消えている", repo.exists("旧名称"))
        assertTrue("新名が存在する", repo.exists("新名称"))
        assertEquals("#00FF00", repo.getAll().first { it.name == "新名称" }.color)
        db.close()
    }

    @Test
    fun updateColorKeepsName() = runBlocking {
        val db = inMemoryDb()
        val repo = SubjectRepository(db.subjectDao())
        repo.insert(Subject("維持名", "#FF0000"))
        repo.updateColor("維持名", "#0000FF")
        assertTrue("名前は維持される", repo.exists("維持名"))
        assertEquals("#0000FF", repo.getAll().first { it.name == "維持名" }.color)
        db.close()
    }

    @Test
    fun deleteSubject() = runBlocking {
        val db = inMemoryDb()
        val repo = SubjectRepository(db.subjectDao())
        repo.insert(Subject("削除対象", "#FF0000"))
        repo.delete("削除対象")
        assertFalse("削除後は存在しない", repo.exists("削除対象"))
        assertEquals(0, repo.count())
        db.close()
    }

    @Test
    fun renameLeavesTaskColorAtDefault() = runBlocking {
        // 教科をリネームすると、旧名を参照するタスクは教科名管理に見当たらず既定色になる。
        // タスクの教科名自体は変更されない（本家 sheet モデル忠実: 教科は独立エンティティ）。
        val db = inMemoryDb()
        val subjectRepo = SubjectRepository(db.subjectDao())
        val taskRepo = TaskRepository(db.taskDao(), db.subjectDao())
        subjectRepo.insert(Subject("旧教科", "#FF0000"))
        taskRepo.insert(
            Task(
                id = "t-rename",
                subject = "旧教科",
                type = Task.TYPE_ASSIGNMENT,
                deadline = LocalDate.of(2026, 12, 20),
                alertDays = 3,
                link = "",
                memo = "",
                status = Task.STATUS_PENDING,
                createdAt = System.currentTimeMillis(),
                content = "x",
                customColor = "#FF0000"
            )
        )
        subjectRepo.rename("旧教科", "新教科", "#00FF00")

        val task = taskRepo.getAll().first { it.id == "t-rename" }
        assertEquals("タスクの教科名は変更されない", "旧教科", task.subject)
        assertEquals("教科色は既定 #007bff に戻る", "#007bff", task.customColor)
        db.close()
    }
}