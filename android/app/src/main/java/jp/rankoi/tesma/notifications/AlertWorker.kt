package jp.rankoi.tesma.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import jp.rankoi.tesma.data.local.TesMaDatabase
import jp.rankoi.tesma.data.repository.TaskRepository
import jp.rankoi.tesma.domain.AlertRules
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

/**
 * 毎日のバッチ通知ワーカー（§7.2 / issue #6）。
 * 全タスクを走査（表示フィルタなし・完了済み含む）し、inputData のスロット
 * （朝/夕）に該当する項目が1件以上なら 1回のバッチ通知を発行する。
 * スロットごとにタイトル・本文・通知 ID が異なる（朝夕で通知が上書きしない）。
 *
 * 実行日基準（AGENTS.md §7.2）: [today] はワーカー実行時の LocalDate.now()。
 * WorkManager の周期通知は Doze / battery 最適化等で遅延することがあり、
 * 判定（「期限まであとN日」「前日」等）は常に実行日基準で行う。
 */
class AlertWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            NotificationHelper.ensureChannel(applicationContext)
            val db = TesMaDatabase.get(applicationContext)
            val repository = TaskRepository(db.taskDao(), db.subjectDao())
            val tasks = repository.getAll()
            val today = LocalDate.now()
            val slot = runCatching {
                AlertRules.Slot.valueOf(
                    inputData.getString(AlertScheduler.KEY_SLOT) ?: AlertRules.Slot.MORNING.name
                )
            }.getOrDefault(AlertRules.Slot.MORNING)
            val items = tasks.mapNotNull { AlertRules.itemFor(it, today, slot) }
            if (items.isNotEmpty()) {
                val evening = slot == AlertRules.Slot.EVENING
                NotificationHelper.notifyReminders(
                    applicationContext,
                    if (evening) AlertRules.EVENING_TITLE else AlertRules.BATCH_TITLE,
                    AlertRules.batchBody(items, slot),
                    if (evening) {
                        NotificationHelper.NOTIFICATION_ID_EVENING
                    } else {
                        NotificationHelper.NOTIFICATION_ID_MORNING
                    }
                )
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}