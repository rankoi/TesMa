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
 * 毎日のバッチ通知ワーカー（§7.2）。
 * 全タスクを走査（表示フィルタなし・完了済み含む＝本家 checkAndSendAlerts に忠実）し、
 * 該当項目が1件以上なら 1回のバッチ通知を発行する。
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
            val items = tasks.mapNotNull { AlertRules.itemFor(it, today) }
            if (items.isNotEmpty()) {
                NotificationHelper.notifyReminders(
                    applicationContext,
                    AlertRules.BATCH_TITLE,
                    AlertRules.batchBody(items)
                )
            }
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}