package jp.rankoi.tesma

import android.app.Application
import jp.rankoi.tesma.notifications.AlertScheduler
import jp.rankoi.tesma.notifications.NotificationHelper

class TesMaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NotificationHelper.ensureChannel(this)
        // 毎日のリマインドをスケジュール（既存スケジュールは KEEP、§7.2）
        AlertScheduler.schedule(this)
    }
}