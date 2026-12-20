package jp.rankoi.tesma

import jp.rankoi.tesma.data.model.Task
import jp.rankoi.tesma.domain.DeadlineBadge
import jp.rankoi.tesma.domain.TaskDisplayLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * §6.3 / §6.4 / §9.1 の表示ロジックのテスト。
 */
class TaskDisplayTest {

    private val today = LocalDate.of(2026, 12, 13)

    private fun task(
        id: String = "t1",
        type: String = "課題",
        deadline: LocalDate,
        alertDays: Int,
        status: String = "未完了",
        submitted: Boolean = false
    ) = Task(
        id = id,
        subject = "数学III",
        type = type,
        deadline = deadline,
        alertDays = alertDays,
        link = "",
        memo = "",
        status = status,
        submitted = submitted,
        createdAt = 0L,
        content = "内容",
        customColor = "#007bff"
    )

    @Test
    fun assignmentVisibleBoundaries() {
        // 課題: diffDays <= -3 で非描画（-1・-2 は「期限切れ」バッジで表示）
        assertTrue(TaskDisplayLogic.isVisible(task(deadline = today.minusDays(1), alertDays = 3), -1))
        assertTrue(TaskDisplayLogic.isVisible(task(deadline = today.minusDays(2), alertDays = 3), -2))
        assertFalse(TaskDisplayLogic.isVisible(task(deadline = today.minusDays(3), alertDays = 3), -3))
        assertTrue(TaskDisplayLogic.isVisible(task(deadline = today, alertDays = 3), 0))
    }

    @Test
    fun quizVisibleBoundaries() {
        // テスト: diffDays < 0 で非描画（期限切れ翌日から消える）
        assertTrue(TaskDisplayLogic.isVisible(task(type = "テスト", deadline = today, alertDays = 3), 0))
        assertFalse(TaskDisplayLogic.isVisible(task(type = "テスト", deadline = today.minusDays(1), alertDays = 3), -1))
    }

    @Test
    fun effectiveAlertDaysZeroBecomesThree() {
        // §9.1: 本家準拠（Number(v) || 3）
        assertEquals(3, TaskDisplayLogic.effectiveAlertDays(0))
        assertEquals(5, TaskDisplayLogic.effectiveAlertDays(5))
        assertEquals(10, TaskDisplayLogic.effectiveAlertDays(10))
    }

    @Test
    fun diffDaysFormula() {
        assertEquals(3L, TaskDisplayLogic.diffDays(LocalDate.of(2026, 4, 4), LocalDate.of(2026, 4, 7)))
        assertEquals(0L, TaskDisplayLogic.diffDays(today, today))
        assertEquals(-2L, TaskDisplayLogic.diffDays(today, today.minusDays(2)))
    }

    @Test
    fun badges() {
        assertEquals(DeadlineBadge.Today, TaskDisplayLogic.badge(task(deadline = today, alertDays = 3), 0))
        // 未完了・diffDays>0・alertDays 以内 → 警告付き「あと N 日」
        assertEquals(DeadlineBadge.DaysAfter(2, true), TaskDisplayLogic.badge(task(deadline = today.plusDays(2), alertDays = 3), 2))
        // 未完了・diffDays>0・alertDays 超 → 通常「あと N 日」
        assertEquals(DeadlineBadge.DaysAfter(5, false), TaskDisplayLogic.badge(task(deadline = today.plusDays(5), alertDays = 3), 5))
        assertEquals(DeadlineBadge.Expired(2), TaskDisplayLogic.badge(task(deadline = today.minusDays(2), alertDays = 3), -2))
        assertEquals(DeadlineBadge.Completed(false), TaskDisplayLogic.badge(task(deadline = today.plusDays(2), alertDays = 3, status = "完了"), 2))
        assertEquals(DeadlineBadge.Completed(true), TaskDisplayLogic.badge(task(type = "テスト", deadline = today.plusDays(2), alertDays = 3, status = "完了"), 2))
        // issue #5: 提出済み（submitted フラグ）は日付・種別・完了状態に関わらず「提出済み」バッジ
        assertEquals(DeadlineBadge.Submitted, TaskDisplayLogic.badge(task(deadline = today.plusDays(2), alertDays = 3, submitted = true), 2))
        assertEquals(DeadlineBadge.Submitted, TaskDisplayLogic.badge(task(type = "テスト", deadline = today, alertDays = 3, submitted = true), 0))
        assertEquals(DeadlineBadge.Submitted, TaskDisplayLogic.badge(task(deadline = today.minusDays(1), alertDays = 3, submitted = true), -1))
        // 完了済みかつ提出済みでも「提出済み」バッジ（独立フラグ）
        assertEquals(DeadlineBadge.Submitted, TaskDisplayLogic.badge(task(deadline = today.plusDays(2), alertDays = 3, status = "完了", submitted = true), 2))
    }

    @Test
    fun glow() {
        assertTrue(TaskDisplayLogic.shouldGlow(task(deadline = today.plusDays(2), alertDays = 3), 2))
        assertTrue(TaskDisplayLogic.shouldGlow(task(deadline = today, alertDays = 3), 0))
        assertTrue(TaskDisplayLogic.shouldGlow(task(deadline = today.minusDays(1), alertDays = 3), -1))
        assertFalse(TaskDisplayLogic.shouldGlow(task(deadline = today.plusDays(5), alertDays = 3), 5))
        // 完了済みはグローしない
        assertFalse(TaskDisplayLogic.shouldGlow(task(deadline = today.plusDays(2), alertDays = 3, status = "完了"), 2))
        // issue #5: 提出済みはグローしない
        assertFalse(TaskDisplayLogic.shouldGlow(task(deadline = today.plusDays(2), alertDays = 3, submitted = true), 2))
        assertFalse(TaskDisplayLogic.shouldGlow(task(deadline = today, alertDays = 3, submitted = true), 0))
        // alertDays=0 → 有効値 3（§9.1）
        assertTrue(TaskDisplayLogic.shouldGlow(task(deadline = today.plusDays(3), alertDays = 0), 3))
    }

    @Test
    fun prepareSortsByDeadlineAndFilters() {
        val tasks = listOf(
            task(id = "a", deadline = today.plusDays(10), alertDays = 3),
            task(id = "b", deadline = today.minusDays(5), alertDays = 3), // 課題・diffDays<=-3 → 非表示
            task(id = "c", deadline = today.plusDays(1), alertDays = 3)
        )
        val displays = TaskDisplayLogic.prepare(tasks, today)
        assertEquals(listOf("c", "a"), displays.map { it.task.id })
    }
}