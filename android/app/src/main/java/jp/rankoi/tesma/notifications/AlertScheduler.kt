package jp.rankoi.tesma.notifications

import android.content.Context
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import jp.rankoi.tesma.domain.AlertRules
import jp.rankoi.tesma.prefs.Prefs
import java.time.Duration
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

/**
 * 毎日のリマインドのスケジューリング（§7.2 / issue #6）。
 * 朝と夕方の 2本の periodic（flexible）WorkManager を、それぞれ指定時刻に実行する。
 * Worker には inputData でスロットを渡し、通知内容を切り替える（AlertRules.itemFor）。
 * 時刻変更時は force=true で再スケジュールする。
 */
object AlertScheduler {

    private const val UNIQUE_NAME_MORNING = "tesma_daily_alerts_morning"
    private const val UNIQUE_NAME_EVENING = "tesma_daily_alerts_evening"

    /** issue #6 以前の単一スケジュール名。アップデート後にキャンセルする（存在しなければ no-op）。 */
    private const val UNIQUE_NAME_LEGACY = "tesma_daily_alerts"

    /** AlertWorker の inputData キー（値は [AlertRules.Slot] の名前）。 */
    const val KEY_SLOT = "slot"

    fun schedule(context: Context, force: Boolean = false) {
        val workManager = WorkManager.getInstance(context)
        val prefs = Prefs(context)

        // 旧単一スケジュールをキャンセル（未設定なら何もしない）
        workManager.cancelUniqueWork(UNIQUE_NAME_LEGACY)

        scheduleSlot(
            workManager = workManager,
            uniqueName = UNIQUE_NAME_MORNING,
            hour = prefs.notifyHour,
            minute = prefs.notifyMinute,
            slot = AlertRules.Slot.MORNING,
            force = force
        )
        scheduleSlot(
            workManager = workManager,
            uniqueName = UNIQUE_NAME_EVENING,
            hour = prefs.notifyEveningHour,
            minute = prefs.notifyEveningMinute,
            slot = AlertRules.Slot.EVENING,
            force = force
        )
    }

    private fun scheduleSlot(
        workManager: WorkManager,
        uniqueName: String,
        hour: Int,
        minute: Int,
        slot: AlertRules.Slot,
        force: Boolean
    ) {
        // 次の指定時刻（現在より後）までの遅延を計算
        val now = ZonedDateTime.now()
        var next = now
            .withHour(hour)
            .withMinute(minute)
            .withSecond(0)
            .withNano(0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val initialDelay = Duration.between(now, next)

        val request = PeriodicWorkRequestBuilder<AlertWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(initialDelay.toMillis(), TimeUnit.MILLISECONDS)
            .setInputData(workDataOf(KEY_SLOT to slot.name))
            .addTag("tesma-alerts")
            .build()

        workManager.enqueueUniquePeriodicWork(
            uniqueName,
            if (force) ExistingPeriodicWorkPolicy.REPLACE
            else ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }
}