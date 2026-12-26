package xyz.zidajoseph.speedometerlimitermanager.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import xyz.zidajoseph.speedometerlimitermanager.MainActivity
import xyz.zidajoseph.speedometerlimitermanager.R
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.data.Settings

/** Notification permanente du service. La vitesse n'y figure pas, pour ne pas la redessiner chaque seconde. */
object SpeedNotification {
    const val ID = 1
    private const val CHANNEL = "monitoring"

    fun build(context: Context, settings: Settings): Notification {
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL, context.getString(R.string.channel_name), NotificationManager.IMPORTANCE_LOW)
                .apply { setShowBadge(false) },
        )
        val active = settings.limits.filter { it.enabled }.joinToString(", ") { it.kmh.toString() }
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_road)
            .setContentTitle(context.getString(R.string.notification_title))
            .setContentText(
                if (active.isEmpty()) {
                    context.getString(R.string.notification_no_limit)
                } else {
                    context.getString(R.string.notification_limits, active)
                },
            )
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .apply {
                settings.limits.forEach {
                    val name = context.getString(if (it.zone == Zone.CITY) R.string.city else R.string.road)
                    addAction(
                        0,
                        context.getString(R.string.notification_action_limit, name, it.kmh),
                        ActionReceiver.toggle(context, it.zone),
                    )
                }
            }
            .addAction(0, context.getString(R.string.stop), ActionReceiver.stop(context))
            .build()
    }

    fun update(context: Context, settings: Settings) =
        context.getSystemService(NotificationManager::class.java).notify(ID, build(context, settings))
}
