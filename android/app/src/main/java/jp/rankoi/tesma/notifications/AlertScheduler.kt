package jp.rankoi.tesma.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import jp.rankoi.tesma.prefs.Prefs
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * 毎日リマインドのスケジューリング（§7.2）。
 * WorkManager の periodic（flexible）で、既定 07:00 local に実行する。
 * 時刻変更時は force=true で再スケジュールする。
 */
object AlertScheduler {

    private const val UNIQUE_NAME = "tesma_daily_alerts"

    fun schedule(context: Context, force: Boolean = false) {
        val workManager = WorkManager.getInstance(context)
        val prefs = Prefs(context)

        // 次の指定時刻（現在より後）までの遅延を計算
        val now = ZonedDateTime.now()
        var next = now
            .withHour(prefs.notifyHour)
            .withMinute(prefs.notifyMinute)
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val initialDelay = Duration.between(now, next)

        val request = PeriodicWorkRequestBuilder<AlertWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay.toMillis(), TimeUnit.MILLISECONDS)
            .addTag("tesma-alerts")
            .build()

        workManager.enqueueUniquePeriodicWork(
            UNIQUE_NAME,
            if (force) ExistingPeriodicWorkPolicy.REPLACE
            else ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}