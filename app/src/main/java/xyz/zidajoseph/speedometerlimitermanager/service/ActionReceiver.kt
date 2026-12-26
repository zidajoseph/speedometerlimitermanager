package xyz.zidajoseph.speedometerlimitermanager.service

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.app
import xyz.zidajoseph.speedometerlimitermanager.widget.LimitsWidget
import xyz.zidajoseph.speedometerlimitermanager.widget.WidgetState

/** Appuis venant du widget et de la notification. */
class ActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_CITY -> toggle(context, Zone.CITY)
            ACTION_ROAD -> toggle(context, Zone.ROAD)
            ACTION_STOP -> SpeedService.stop(context)
        }
    }

    private fun toggle(context: Context, zone: Zone) {
        val app = context.app
        app.settings.update { toggled(zone) }
        // Sans attendre : si la surveillance est arrêtée, le processus peut être gelé juste après.
        LimitsWidget.render(context, WidgetState(app.settings.value, app.drive.value))
    }

    companion object {
        private const val ACTION_CITY = "toggle_city"
        private const val ACTION_ROAD = "toggle_road"
        private const val ACTION_STOP = "stop"

        fun toggle(context: Context, zone: Zone) =
            pending(context, if (zone == Zone.CITY) ACTION_CITY else ACTION_ROAD)

        fun stop(context: Context) = pending(context, ACTION_STOP)

        private fun pending(context: Context, action: String): PendingIntent = PendingIntent.getBroadcast(
            context, 0, Intent(context, ActionReceiver::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
