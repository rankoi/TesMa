package jp.rankoi.tesma.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import jp.rankoi.tesma.MainActivity
import jp.rankoi.tesma.R

/** ローカル通知の発行（§7.2）。 */
object NotificationHelper {

    const val CHANNEL_ID = "tesma_reminders"

    /** スロットごとの通知 ID（issue #6: 朝と夕方の通知がお互いを上書きしない）。 */
    const val NOTIFICATION_ID_MORNING = 1001
    const val NOTIFICATION_ID_EVENING = 1002

    fun ensureChannel(context: Context) {
        val manager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notify_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(channel)
    }

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    /** Android 13+ は POST_NOTIFICATIONS 権限が必要（§7.2）。 */
    fun permissionNeeded(context: Context): Boolean =
        Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED

    /**
     * 1回のバッチ通知を発行する（§7.2: 本家同様 1通知に全該当項目を列挙）。
     * 通知タップでアプリが起動する。
     * issue #6: 通知 ID はスロットごとに分ける（朝/夕で上書きしない）。
     */
    fun notifyReminders(context: Context, title: String, body: String, notificationId: Int) {
        ensureChannel(context)
        if (permissionNeeded(context)) return

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context, notificationId, intent, PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setColor(ContextCompat.getColor(context, R.color.primary))
            .build()
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}