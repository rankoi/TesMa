package jp.rankoi.tesma.domain

import jp.rankoi.tesma.data.model.Task
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 期限バッジの状態（§6.4）。 */
sealed interface DeadlineBadge {
    /** 完了済み（課題: 「完了済み」 / テスト: 「対策完了済み」）。 */
    data class Completed(val isQuiz: Boolean) : DeadlineBadge

    /** 提出済み（issue #5: 「提出済み」。リマインド対象外）。 */
    data object Submitted : DeadlineBadge

    /** diffDays > 0 の未完了。「あと N 日」。warning=alertDays 以内。 */
    data class DaysAfter(val days: Int, val warning: Boolean) : DeadlineBadge

    /** diffDays = 0 の未完了。「本日！」（pulse）。 */
    object Today : DeadlineBadge

    /** diffDays < 0 の未完了。「期限切れ (N日超過)」。 */
    data class Expired(val daysOver: Int) : DeadlineBadge
}

/** 描画用データ（本家 renderTasks の各カード状態に対応）。 */
data class TaskDisplay(
    val task: Task,
    val diffDays: Long,
    val visible: Boolean,
    val glow: Boolean,
    val badge: DeadlineBadge,
    val effectiveAlertDays: Int
)

/**
 * 一覧の表示ロジック（pure Kotlin・テスト可能）。
 * 本家 index.html の renderTasks() / diffDays 計算に忠実。
 */
object TaskDisplayLogic {

    /** §9.1: 本家準拠 — `Number(v) || 3` により 0 が 3 になる。 */
    fun effectiveAlertDays(alertDays: Int): Int = if (alertDays == 0) 3 else alertDays

    /** diffDays = ceil((期限日 00:00 − 今日 00:00) / 86400000)。 */
    fun diffDays(today: LocalDate, deadline: LocalDate): Long =
        ChronoUnit.DAYS.between(today, deadline)

    /** §6.3: 課題は diffDays <= -3 で非描画、テストは diffDays < 0 で非描画。 */
    fun isVisible(task: Task, diff: Long): Boolean = when {
        task.isQuiz -> diff >= 0
        else -> diff > -3
    }

    /** §6.4 グロー強調: 未完了 かつ diffDays <= alertDays（有効値）。提出済みはグローしない（issue #5）。 */
    fun shouldGlow(task: Task, diff: Long): Boolean =
        !task.isCompleted && !task.isSubmitted && diff <= effectiveAlertDays(task.alertDays)

    /** §6.4 期限バッジ。提出済みは日付に関わらず「提出済み」（issue #5）。 */
    fun badge(task: Task, diff: Long): DeadlineBadge {
        if (task.isSubmitted) return DeadlineBadge.Submitted
        if (task.isCompleted) return DeadlineBadge.Completed(task.isQuiz)
        return when {
            diff > 0 -> DeadlineBadge.DaysAfter(diff.toInt(), diff <= effectiveAlertDays(task.alertDays))
            diff == 0L -> DeadlineBadge.Today
            else -> DeadlineBadge.Expired((-diff).toInt())
        }
    }

    fun compute(task: Task, today: LocalDate): TaskDisplay {
        val diff = diffDays(today, task.deadline)
        return TaskDisplay(
            task = task,
            diffDays = diff,
            visible = isVisible(task, diff),
            glow = shouldGlow(task, diff),
            badge = badge(task, diff),
            effectiveAlertDays = effectiveAlertDays(task.alertDays)
        )
    }

    /** 本家 renderTasks: 期限昇順（stable sort）でソートしてからフィルタ。 */
    fun prepare(tasks: List<Task>, today: LocalDate): List<TaskDisplay> =
        tasks.sortedBy { it.deadline }
            .map { compute(it, today) }
            .filter { it.visible }
}