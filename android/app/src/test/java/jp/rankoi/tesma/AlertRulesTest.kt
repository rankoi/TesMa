package jp.rankoi.tesma

import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.domain.AlertRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * §7.1 の通知判定ルールが本家 checkAndSendAlerts() と一致するかのテスト。
 */
class AlertRulesTest {

    private val today = LocalDate.of(2026, 12, 13)

    private fun task(
        type: String = "課題",
        deadline: LocalDate,
        alertDays: Int,
        status: String = "未完了",
        submitted: Boolean = false,
        subject: String = "数学III",
        content: String = "問題集 P20〜25"
    ) = Task(
        id = "test-id",
        subject = subject,
        type = type,
        deadline = deadline,
        alertDays = alertDays,
        link = "",
        memo = "",
        status = status,
        submitted = submitted,
        createdAt = 0L,
        content = content,
        customColor = "#007bff"
    )

    @Test
    fun sameDayAndPastAreNotNotified() {
        assertNull(AlertRules.itemFor(task(deadline = today, alertDays = 3), today))
        assertNull(AlertRules.itemFor(task(deadline = today.minusDays(1), alertDays = 3), today))
        assertNull(AlertRules.itemFor(task(deadline = today.minusDays(5), alertDays = 3), today))
    }

    /** issue #5: 提出済み（submitted フラグ）タスクはどの判定にも抵触せず、通知しない。 */
    @Test
    fun submittedTaskIsNotNotified() {
        assertNull(
            AlertRules.itemFor(task(deadline = today.plusDays(1), alertDays = 3, submitted = true), today)
        )
        assertNull(
            AlertRules.itemFor(task(deadline = today.plusDays(3), alertDays = 3, submitted = true), today)
        )
        assertNull(
            AlertRules.itemFor(
                task(type = "テスト", deadline = today.plusDays(2), alertDays = 3, submitted = true), today
            )
        )
        assertNull(
            AlertRules.itemFor(task(deadline = today.plusDays(2), alertDays = 0, submitted = true), today)
        )
        // status「完了」と独立: 完了済みかつ提出済みでも通知しない
        assertNull(
            AlertRules.itemFor(
                task(deadline = today.plusDays(1), alertDays = 3, status = "完了", submitted = true), today
            )
        )
    }

    @Test
    fun assignmentDayBeforeIsNotified() {
        val item = AlertRules.itemFor(task(deadline = today.plusDays(1), alertDays = 3), today)
        assertNotNull(item)
        assertEquals("🚨 【提出前日】", item!!.alertType)
    }

    @Test
    fun assignmentAlertDaysIsNotified() {
        val item = AlertRules.itemFor(task(deadline = today.plusDays(3), alertDays = 3), today)
        assertNotNull(item)
        assertEquals("🔔 【期限まであと3日】", item!!.alertType)
    }

    @Test
    fun assignmentOtherDaysAreNotNotified() {
        assertNull(AlertRules.itemFor(task(deadline = today.plusDays(2), alertDays = 3), today))
        assertNull(AlertRules.itemFor(task(deadline = today.plusDays(10), alertDays = 3), today))
    }

    @Test
    fun quizDay1Day2AndAlertDays() {
        assertEquals(
            "🚨 【テスト前日】",
            AlertRules.itemFor(task(type = "テスト", deadline = today.plusDays(1), alertDays = 3), today)!!.alertType
        )
        assertEquals(
            "⚠️ 【テスト2日前】",
            AlertRules.itemFor(task(type = "テスト", deadline = today.plusDays(2), alertDays = 3), today)!!.alertType
        )
        assertEquals(
            "🔔 【テストまであと3日】",
            AlertRules.itemFor(task(type = "テスト", deadline = today.plusDays(3), alertDays = 3), today)!!.alertType
        )
    }

    @Test
    fun quizDay2TakesPriorityOverAlertDays2() {
        // 本家の判定順（===1 → ===2 → ===alertDays）により「テスト2日前」が優先
        val item = AlertRules.itemFor(task(type = "テスト", deadline = today.plusDays(2), alertDays = 2), today)
        assertEquals("⚠️ 【テスト2日前】", item!!.alertType)
    }

    @Test
    fun alertDaysZeroNeverMatchesAsNDays() {
        // §9.1/§7.1: 通知は生値を使う。alertDays=0 は「あとN日」判定に一致しない
        assertNull(AlertRules.itemFor(task(deadline = today.plusDays(2), alertDays = 0), today))
        // days==1 は「提出前日」ルールで通知される（alertDays に依存しない）
        assertEquals(
            "🚨 【提出前日】",
            AlertRules.itemFor(task(deadline = today.plusDays(1), alertDays = 0), today)!!.alertType
        )
    }

    @Test
    fun completedTaskIsDecorated() {
        val item = AlertRules.itemFor(
            task(deadline = today.plusDays(3), alertDays = 3, status = "完了"),
            today
        )
        assertNotNull(item)
        assertTrue(item!!.completed)
        val msg = AlertRules.itemMessage(item)
        assertTrue(msg.startsWith("✅ [完了済] "))
        assertTrue(msg.endsWith("💡 バッチリ終わっていますね！当日に忘れないよう、早めにカバンに入れて準備しておきましょう！"))
        assertTrue(msg.contains("\n💡 バッチリ"))
    }

    @Test
    fun itemMessageFormatAndDateWithoutZeroPadding() {
        val t = LocalDate.of(2026, 4, 4)
        val item = AlertRules.itemFor(
            task(deadline = LocalDate.of(2026, 4, 7), alertDays = 3, content = "問題集"),
            t
        )
        assertEquals(
            "🔔 【期限まであと3日】\n数学III (課題)\n内容: 問題集\n期限: 2026/4/7",
            AlertRules.itemMessage(item!!)
        )
    }

    @Test
    fun batchFormat() {
        val t = LocalDate.of(2026, 4, 4)
        val item1 = AlertRules.itemFor(task(deadline = LocalDate.of(2026, 4, 7), alertDays = 3), t)!!
        val item2 = AlertRules.itemFor(
            task(subject = "化学", type = "テスト", deadline = LocalDate.of(2026, 4, 5), alertDays = 2),
            t
        )!!
        val body = AlertRules.batchBody(listOf(item1, item2))
        assertTrue(body.contains(AlertRules.BATCH_SEPARATOR))
        assertTrue(body.endsWith("\n\n今日も頑張りましょう！"))
        // 本家のセパレータ（ダッシュ17個）と一致
        assertEquals("\n\n" + "-".repeat(17) + "\n\n", AlertRules.BATCH_SEPARATOR)
        assertEquals("📢 本日のTesMaリマインド", AlertRules.BATCH_TITLE)
    }
}