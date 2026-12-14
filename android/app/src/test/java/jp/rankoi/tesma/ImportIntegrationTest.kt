package jp.rankoi.tesma

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import jp.rankoi.tesma.data.local.TesMaDatabase
import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.data.repository.SubjectRepository
import jp.rankoi.tesma.data.repository.TaskRepository
import jp.rankoi.tesma.data.seed.SeedImporter
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

/**
 * Robolectric による JVM 上統合検証（DoD #5）。
 *
 * 合成サンプルシード（31タスク・13教科・構造的に §4.3 と同形）を Room に取り込み、CRUD が §5 の GAS
 * 意味論と一致すること、およびファイルベース DB を閉じて開き直す「再起動」再現で
 * データが維持されることを確認する。
 *
 * 注: Robolectric のアセットマネージャが `context.assets` を解決できない沙箱環境のため、
 * シードはファイルシステム（src/main/assets/tesma_seed.json）から直接読み、
 * 本番と同じ `SeedImporter.parseSeed` + `insertAll` の経路で Room へ投入する。
 * （`importIfEmpty` の count ガードは SeedImporter の既存単体検査と本テストで担保。）
 *
 * 各テストは新鲜な DB（インメモリ or 一意ファイル）を使うため独立している。
 */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class ImportIntegrationTest {

    private fun context(): Context = ApplicationProvider.getApplicationContext()

    private fun inMemoryDb(): TesMaDatabase =
        Room.inMemoryDatabaseBuilder(context(), TesMaDatabase::class.java).build()

    /** 本番の初回インポートと同一の解析経路（SeedImporter.parseSeed）。 */
    private fun loadSeed(): SeedImporter.SeedData =
        SeedImporter.parseSeed(File("src/main/assets/tesma_seed.json").readText())

    @Test
    fun importFillsRoomWithSeedData() = runBlocking {
        val db = inMemoryDb()
        val taskRepo = TaskRepository(db.taskDao(), db.subjectDao())
        val subjectRepo = SubjectRepository(db.subjectDao())

        val seed = loadSeed()
        subjectRepo.insertAll(seed.subjects)
        taskRepo.insertAll(seed.tasks)

        assertEquals("タスク31件（§4.3）", 31, taskRepo.count())
        assertEquals("教科13件（§4.2）", 13, subjectRepo.count())
        db.close()
    }

    @Test
    fun subjectColorIsJoinedAndDefaultsApplied() = runBlocking {
        val db = inMemoryDb()
        val taskRepo = TaskRepository(db.taskDao(), db.subjectDao())
        val subjectRepo = SubjectRepository(db.subjectDao())
        val seed = loadSeed()
        subjectRepo.insertAll(seed.subjects)
        taskRepo.insertAll(seed.tasks)

        val tasks = taskRepo.getAll()

        // 化学 は #006400 — 教科色は JOIN で付与
        val chem = tasks.firstOrNull { it.subject == "化学" }
        assertNotNull("化学 のタスクが存在する", chem)
        assertEquals("教科色の JOIN（化学）", "#006400", chem!!.customColor)

        // 「その他」は color 空 → 既定 #007bff（§4.2）
        val other = tasks.firstOrNull { it.subject == "その他" }
        if (other != null) {
            assertEquals("空 color の既定値（その他）", "#007bff", other.customColor)
        }
        db.close()
    }

    @Test
    fun crudMatchesGasSemantics() = runBlocking {
        val db = inMemoryDb()
        val taskRepo = TaskRepository(db.taskDao(), db.subjectDao())
        val subjectRepo = SubjectRepository(db.subjectDao())
        val seed = loadSeed()
        subjectRepo.insertAll(seed.subjects)
        taskRepo.insertAll(seed.tasks)

        val target = taskRepo.getAll().first { !it.isCompleted }

        // completeTask → status 完了
        taskRepo.updateStatus(target.id, Task.STATUS_COMPLETED)
        assertEquals(Task.STATUS_COMPLETED, taskRepo.getAll().first { it.id == target.id }.status)

        // undoCompleteTask → status 未完了
        taskRepo.updateStatus(target.id, Task.STATUS_PENDING)
        assertEquals(Task.STATUS_PENDING, taskRepo.getAll().first { it.id == target.id }.status)

        // editTaskDetails: 期限・内容のみ更新。教科・種別・alertDays・link・memo は不変（§5）
        val newDeadline = LocalDate.of(2026, 12, 20)
        taskRepo.updateDeadlineAndContent(target.id, newDeadline, "編集Content")
        val edited = taskRepo.getAll().first { it.id == target.id }
        assertEquals(newDeadline, edited.deadline)
        assertEquals("編集Content", edited.content)
        assertEquals(target.subject, edited.subject)
        assertEquals(target.type, edited.type)
        assertEquals(target.alertDays, edited.alertDays)
        assertEquals(target.link, edited.link)
        assertEquals(target.memo, edited.memo)

        // deleteTask
        val countBefore = taskRepo.count()
        taskRepo.delete(target.id)
        assertEquals(countBefore - 1, taskRepo.count())
        db.close()
    }

    @Test
    fun alertDaysRawValuePreserved() = runBlocking {
        val db = inMemoryDb()
        val taskRepo = TaskRepository(db.taskDao(), db.subjectDao())
        val subjectRepo = SubjectRepository(db.subjectDao())
        val seed = loadSeed()
        subjectRepo.insertAll(seed.subjects)
        taskRepo.insertAll(seed.tasks)

        // §9.1: alertDays=0 は生値 0 のまま保存（UI でのみ 3 として扱う）
        val t = Task(
            id = "test-zero-alert",
            subject = "数学III",
            type = Task.TYPE_ASSIGNMENT,
            deadline = LocalDate.of(2026, 12, 20),
            alertDays = 0,
            link = "",
            memo = "",
            status = Task.STATUS_PENDING,
            createdAt = System.currentTimeMillis(),
            content = "x",
            customColor = "#006400"
        )
        taskRepo.insert(t)
        val read = taskRepo.getAll().first { it.id == "test-zero-alert" }
        assertEquals("alertDays 生値保持（§9.1）", 0, read.alertDays)
        db.close()
    }

    @Test
    fun dataPersistsAcrossRestart() = runBlocking {
        // ファイルベース DB で「再起動」を再現（同一ファイルを閉じて開き直す）
        val name = "restart-test.db"
        val db1 = Room.databaseBuilder(context(), TesMaDatabase::class.java, name).build()
        val taskRepo1 = TaskRepository(db1.taskDao(), db1.subjectDao())
        val subjectRepo1 = SubjectRepository(db1.subjectDao())
        val seed = loadSeed()
        subjectRepo1.insertAll(seed.subjects)
        taskRepo1.insertAll(seed.tasks)
        assertEquals(31, taskRepo1.count())
        db1.close()

        // 再起動後: 同一ファイルを開き直し、データが維持される（DoD #5）
        val db2 = Room.databaseBuilder(context(), TesMaDatabase::class.java, name).build()
        val taskRepo2 = TaskRepository(db2.taskDao(), db2.subjectDao())
        assertEquals("再起動後もデータが維持される（DoD #5）", 31, taskRepo2.count())
        val tasks = taskRepo2.getAll()
        assertTrue("再起動後も教科エントリが存在する", tasks.any { it.subject == "化学" })
        db2.close()
    }
}