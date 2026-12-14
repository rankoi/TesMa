package jp.rankoi.tesma.data.seed

import android.content.Context
import jp.rankoi.tesma.data.model.Subject
import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.data.repository.SubjectRepository
import jp.rankoi.tesma.data.repository.TaskRepository
import jp.rankoi.tesma.domain.DateFormats
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 初回インポート（§8）。pre/TesMa.xlsx のスナップショットをアセット
 * （tesma_seed.json）として同梱し、初回起動時（DB 空時）に取り込む。
 *
 * 列マッピングは §4 に従う。本家準拠のルール:
 *  - ID 空の行は忽略（§4.1 / §9.4）
 *  - type 空 → 「課題」、status 空 → 「未完了」
 *  - color 空 → #007bff（抽出時適用済み・ここでも防御的に既定値）
 *  - alertDays は生値を保存（空 → 0。UI は 3 として扱い、通知は生値を使う）
 */
object SeedImporter {

    const val ASSET_NAME = "tesma_seed.json"
    const val DEFAULT_COLOR = "#007bff"

    data class SeedData(val subjects: List<Subject>, val tasks: List<Task>)

    private val createdAtFormatter: DateTimeFormatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun parseSeed(text: String): SeedData {
        val root = SeedJson.asMap(SeedJson.parse(text))

        val subjects = SeedJson.asList(root["subjects"]).map { obj ->
            val map = SeedJson.asMap(obj)
            Subject(
                name = SeedJson.asString(map["name"]).trim(),
                color = SeedJson.asString(map["color"]).ifBlank { DEFAULT_COLOR }
            )
        }.filter { it.name.isNotEmpty() }

        val tasks = SeedJson.asList(root["tasks"]).mapNotNull { obj ->
            val map = SeedJson.asMap(obj)
            val id = SeedJson.asString(map["id"])
            if (id.isEmpty()) return@mapNotNull null // ID 空行を無視
            val deadline = DateFormats.parseIso(SeedJson.asString(map["deadline"]))
                ?: return@mapNotNull null // 日付不正行を無視
            Task(
                id = id,
                subject = SeedJson.asString(map["subject"]),
                type = SeedJson.asString(map["type"]).ifBlank { Task.TYPE_ASSIGNMENT },
                deadline = deadline,
                alertDays = SeedJson.asLong(map["alertDays"])?.toInt() ?: 0,
                link = SeedJson.asString(map["link"]),
                memo = SeedJson.asString(map["memo"]),
                status = SeedJson.asString(map["status"]).ifBlank { Task.STATUS_PENDING },
                createdAt = parseCreatedAt(SeedJson.asString(map["createdAt"])),
                content = SeedJson.asString(map["content"]),
                customColor = DEFAULT_COLOR // 表示時の教科色は JOIN で付与
            )
        }
        return SeedData(subjects, tasks)
    }

    private fun parseCreatedAt(value: String): Long {
        if (value.isBlank()) return System.currentTimeMillis()
        return runCatching {
            LocalDateTime.parse(value, createdAtFormatter)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrDefault(System.currentTimeMillis())
    }

    /** DB が空のときだけインポートする。実行したなら true。 */
    suspend fun importIfEmpty(
        context: Context,
        taskRepository: TaskRepository,
        subjectRepository: SubjectRepository
    ): Boolean {
        if (taskRepository.count() > 0 || subjectRepository.count() > 0) return false
        val text = context.assets.open(ASSET_NAME).bufferedReader().use { it.readText() }
        val seed = parseSeed(text)
        subjectRepository.insertAll(seed.subjects)
        taskRepository.insertAll(seed.tasks)
        return true
    }
}