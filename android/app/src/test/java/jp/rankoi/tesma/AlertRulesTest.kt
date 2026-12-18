package jp.rankoi.tesma

import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.domain.AlertRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * §7.1 の通知判定ルール + issue #6 の朝/夕スロット分割のテスト。
 *
 * issue #6: 「朝通知するのと夜通知するのでは少し意味が変わってくる。
 * 翌日提出の課題に前日にカバンに入れたかを聞くのはあまり意味がない」
 * → 前日リマインド（「カバンに入れて準備」の文脈）は夕方の通知に統合された。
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

    private fun morning(t: Task) = AlertRules.itemFor(t, today, AlertRules.Slot.MORNING)

    private fun evening(t: Task) = AlertRules.itemFor(t, today, AlertRules.Slot.EVENING)

    @Test
    fun morningNotifiesTodayItems() {
        // issue #6 で新設: 当日の項目を朝に通知する
        assertEquals("📌 【本日提出】", morning(task(deadline = today, alertDays = 3))!!.alertType)
        assertEquals("📌 【本日実施】", morning(task(type = "テスト", deadline = today, alertDays = 3))!!.alertType)
        // alertDays=0 でも「本日」は通知される（days==0 判定は alertDays に依存しない）
        assertEquals("📌 【本日提出】", morning(task(deadline = today, alertDays = 0))!!.alertType)
        // 夕方の担当（前日）とは二重通知にならない
        assertNull(evening(task(deadline = today, alertDays = 3)))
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
    fun pastIsNotNotifiedInAnySlot() {
        // 過去日は両スロットとも通知しない（当日は朝のみ）
        assertNull(morning(task(deadline = today.minusDays(1), alertDays = 3)))
        assertNull(morning(task(deadline = today.minusDays(5), alertDays = 3)))
        assertNull(evening(task(deadline = today.minusDays(1), alertDays = 3)))
        assertNull(evening(task(deadline = today.minusDays(5), alertDays = 3)))
    }

    @Test
    fun assignmentDayBeforeIsEveningOnly() {
        // issue #6: 「提出前日」は夕通知の担当（準備の時間に合わせて届く）
        assertEquals("🚨 【提出前日】", evening(task(deadline = today.plusDays(1), alertDays = 3))!!.alertType)
        assertNull(morning(task(deadline = today.plusDays(1), alertDays = 3)))
        // alertDays==1 の場合も前日ルールが優先（朝では重複通知しない）
        assertNull(morning(task(deadline = today.plusDays(1), alertDays = 1)))
    }

    @Test
    fun assignmentAlertDaysIsMorningNotified() {
        assertEquals(
            "🔔 【期限まであと3日】",
            morning(task(deadline = today.plusDays(3), alertDays = 3))!!.alertType
        )
        // その他の日数は通知しない（夕も担当外）
        assertNull(morning(task(deadline = today.plusDays(2), alertDays = 3)))
        assertNull(morning(task(deadline = today.plusDays(10), alertDays = 3)))
        assertNull(evening(task(deadline = today.plusDays(3), alertDays = 3)))
    }

    @Test
    fun quizSlots() {
        // 前日 → 夕
        assertEquals(
            "🚨 【テスト前日】",
            evening(task(type = "テスト", deadline = today.plusDays(1), alertDays = 3))!!.alertType
        )
        assertNull(morning(task(type = "テスト", deadline = today.plusDays(1), alertDays = 3)))
        // 2日前 → 朝（alertDays==2 より優先: 本家の判定順を維持）
        assertEquals(
            "⚠️ 【テスト2日前】",
            morning(task(type = "テスト", deadline = today.plusDays(2), alertDays = 3))!!.alertType
        )
        assertEquals(
            "⚠️ 【テスト2日前】",
            morning(task(type = "テスト", deadline = today.plusDays(2), alertDays = 2))!!.alertType
        )
        // alertDays → 朝
        assertEquals(
            "🔔 【テストまであと3日】",
            morning(task(type = "テスト", deadline = today.plusDays(3), alertDays = 3))!!.alertType
        )
    }

    @Test
    fun alertDaysZeroNeverMatchesAsNDays() {
        // §9.1/§7.1: 通知は生値を使う。alertDays=0 は「あとN日」判定に一致しない
        assertNull(morning(task(deadline = today.plusDays(2), alertDays = 0)))
        // days==1 は夕の「提出前日」ルールで通知される（alertDays に依存しない）
        assertEquals(
            "🚨 【提出前日】",
            evening(task(deadline = today.plusDays(1), alertDays = 0))!!.alertType
        )
    }

    @Test
    fun completedTaskIsDecorated() {
        val item = morning(task(deadline = today.plusDays(3), alertDays = 3, status = "完了"))
        assertNotNull(item)
        assertTrue(item!!.completed)
        val msg = AlertRules.itemMessage(item)
        assertTrue(msg.startsWith("✅ [完了済] "))
        assertTrue(msg.endsWith("💡 バッチリ終わっていますね！当日に忘れないよう、早めにカバンに入れて準備しておきましょう！"))
        assertTrue(msg.contains("\n💡 バッチリ"))
    }

    @Test
    fun eveningPrepLineAppendedToIncompleteItems() {
        // issue #6: 夕バッチは未完了項目に「今夜カバンに入れて準備」の文言を付ける
        val item = evening(task(deadline = today.plusDays(1), alertDays = 3))!!
        val body = AlertRules.batchBody(listOf(item), AlertRules.Slot.EVENING)
        assertTrue(body.contains(AlertRules.EVENING_PREP_LINE))
        assertTrue(body.endsWith(AlertRules.EVENING_TAIL))
        // 完了済みには prep 文言を付けない（💡 接尾辞にカバン文言が入っているため）
        val doneItem = evening(task(deadline = today.plusDays(1), alertDays = 3, status = "完了"))!!
        val doneBody = AlertRules.batchBody(listOf(doneItem), AlertRules.Slot.EVENING)
        assertFalse(doneBody.contains(AlertRules.EVENING_PREP_LINE))
        // 朝バッチには prep 文言はなく、元の末尾挨拶のまま
        val morningItem = morning(task(deadline = today.plusDays(3), alertDays = 3))!!
        val morningBody = AlertRules.batchBody(listOf(morningItem))
        assertFalse(morningBody.contains(AlertRules.EVENING_PREP_LINE))
        assertTrue(morningBody.endsWith("\n\n今日も頑張りましょう！"))
    }

    @Test
    fun itemMessageFormatAndDateWithoutZeroPadding() {
        val t = LocalDate.of(2026, 4, 4)
        val item = AlertRules.itemFor(
            task(deadline = LocalDate.of(2026, 4, 7), alertDays = 3, content = "問題集"),
            t,
            AlertRules.Slot.MORNING
        )
        assertEquals(
            "🔔 【期限まであと3日】\n数学III (課題)\n内容: 問題集\n期限: 2026/4/7",
            AlertRules.itemMessage(item!!)
        )
    }

    @Test
    fun batchFormat() {
        val t = LocalDate.of(2026, 4, 4)
        val item1 = AlertRules.itemFor(
            task(deadline = LocalDate.of(2026, 4, 7), alertDays = 3),
            t,
            AlertRules.Slot.MORNING
        )!!
        val item2 = AlertRules.itemFor(
            task(subject = "化学", type = "テスト", deadline = LocalDate.of(2026, 4, 6), alertDays = 2),
            t,
            AlertRules.Slot.MORNING
        )!!
        val body = AlertRules.batchBody(listOf(item1, item2), AlertRules.Slot.MORNING)
        assertTrue(body.contains(AlertRules.BATCH_SEPARATOR))
        assertTrue(body.endsWith("\n\n今日も頑張りましょう！"))
        // 本家のセパレータ（ダッシュ17個）と一致
        assertEquals("\n\n" + "-".repeat(17) + "\n\n", AlertRules.BATCH_SEPARATOR)
        assertEquals("📢 本日のTesMaリマインド", AlertRules.BATCH_TITLE)
        assertEquals("🎒 明日のTesMaリマインド", AlertRules.EVENING_TITLE)
    }
}