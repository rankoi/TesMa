package jp.rankoi.tesma

import jp.rankoi.tesma.data.seed.SeedImporter
import jp.rankoi.tesma.data.seed.SeedJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

/**
 * tesma_seed.json（公開用合成サンプル）の構造テスト。件数・種別・完了・alertDays 分布・期限・
 * メモ/リンク数・ID 一意を検証する（構造的に §4.3 と同形）。
 */
class SeedTest {

    @Test
    fun seedMatchesSnapshot() {
        val file = File("src/main/assets/tesma_seed.json")
        assertTrue("seed asset が存在する", file.exists())
        val seed = SeedImporter.parseSeed(file.readText())

        // 教科 13 件
        assertEquals(13, seed.subjects.size)
        assertTrue(seed.subjects.any { it.name == "その他" && it.color == "#007bff" })
        assertTrue(seed.subjects.any { it.name == "国語" && it.color == "#FF0000" })
        assertTrue(seed.subjects.any { it.name == "音楽" && it.color == "#FF00A6" })

        // タスク 31 件（課題 28 / テスト 3、完了 27 / 未完了 4）
        assertEquals(31, seed.tasks.size)
        assertEquals(28, seed.tasks.count { it.type == "課題" })
        assertEquals(3, seed.tasks.count { it.type == "テスト" })
        assertEquals(27, seed.tasks.count { it.status == "完了" })
        assertEquals(4, seed.tasks.count { it.status == "未完了" })

        // alertDays 分布: 2日:3 / 3日:18 / 4日:2 / 7日:6 / 10日:2
        assertEquals(3, seed.tasks.count { it.alertDays == 2 })
        assertEquals(18, seed.tasks.count { it.alertDays == 3 })
        assertEquals(2, seed.tasks.count { it.alertDays == 4 })
        assertEquals(6, seed.tasks.count { it.alertDays == 7 })
        assertEquals(2, seed.tasks.count { it.alertDays == 10 })

        // 期限 2026-04-07 〜 2026-10-19
        val deadlines = seed.tasks.map { it.deadline }
        assertEquals(LocalDate.of(2026, 4, 7), deadlines.min())
        assertEquals(LocalDate.of(2026, 10, 19), deadlines.max())

        // メモあり 5 件、リンク 0 件
        assertEquals(5, seed.tasks.count { it.memo.isNotEmpty() })
        assertEquals(0, seed.tasks.count { it.link.isNotEmpty() })

        // ID は一意・空なし
        assertEquals(31, seed.tasks.map { it.id }.toSet().size)
        assertTrue(seed.tasks.all { it.id.isNotEmpty() })
    }

    @Test
    fun seedJsonParserBasics() {
        val parsed = SeedJson.parse(
            """{"a": 1, "b": "x\ny", "c": [1, 2.5, true, null], "d": {"e": "f"}}"""
        )
        val map = SeedJson.asMap(parsed)
        assertEquals(1L, SeedJson.asLong(map["a"]))
        assertEquals("x\ny", SeedJson.asString(map["b"]))
        val list = SeedJson.asList(map["c"])
        assertEquals(4, list.size)
        assertEquals("f", SeedJson.asString(SeedJson.asMap(map["d"])["e"]))
    }

    @Test
    fun emptyIdRowsAreIgnored() {
        val text =
            """{"subjects": [], "tasks": [{"id": "", "subject": "x", "type": "課題", "deadline": "2026-04-07", "alertDays": 3, "link": "", "memo": "", "status": "", "createdAt": "", "content": "y"}]}"""
        val seed = SeedImporter.parseSeed(text)
        assertEquals(0, seed.tasks.size)
    }

    @Test
    fun emptyTypeAndStatusGetDefaults() {
        val text =
            """{"subjects": [], "tasks": [{"id": "x", "subject": "数学", "type": "", "deadline": "2026-04-07", "alertDays": 3, "link": "", "memo": "", "status": "", "createdAt": "", "content": "y"}]}"""
        val seed = SeedImporter.parseSeed(text)
        assertEquals(1, seed.tasks.size)
        assertEquals("課題", seed.tasks[0].type)
        assertEquals("未完了", seed.tasks[0].status)
    }
}