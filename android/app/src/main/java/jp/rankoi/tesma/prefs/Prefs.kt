package jp.rankoi.tesma.prefs

import android.content.Context

/** 設定・フラグの保存（SharedPreferences）。 */
class Prefs(context: Context) {

    private val sp = context.applicationContext
        .getSharedPreferences("tesma_prefs", Context.MODE_PRIVATE)

    /** 通知権限を要求したか（初回起動時1回、§7.2）。 */
    var notificationPermissionAsked: Boolean
        get() = sp.getBoolean(KEY_NOTIF_ASKED, false)
        set(value) {
            sp.edit().putBoolean(KEY_NOTIF_ASKED, value).apply()
        }

    /** 通知時刻（既定 07:00、§7.2 / §12）。 */
    var notifyHour: Int
        get() = sp.getInt(KEY_NOTIFY_HOUR, DEFAULT_NOTIFY_HOUR)
        set(value) {
            sp.edit().putInt(KEY_NOTIFY_HOUR, value).apply()
        }

    var notifyMinute: Int
        get() = sp.getInt(KEY_NOTIFY_MINUTE, DEFAULT_NOTIFY_MINUTE)
        set(value) {
            sp.edit().putInt(KEY_NOTIFY_MINUTE, value).apply()
        }

    companion object {
        private const val KEY_NOTIF_ASKED = "notification_permission_asked"
        private const val KEY_NOTIFY_HOUR = "notify_hour"
        private const val KEY_NOTIFY_MINUTE = "notify_minute"
        const val DEFAULT_NOTIFY_HOUR = 7
        const val DEFAULT_NOTIFY_MINUTE = 0
    }
}