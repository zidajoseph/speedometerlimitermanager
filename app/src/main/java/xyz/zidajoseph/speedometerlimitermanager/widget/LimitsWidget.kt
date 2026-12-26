package xyz.zidajoseph.speedometerlimitermanager.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import xyz.zidajoseph.speedometerlimitermanager.MainActivity
import xyz.zidajoseph.speedometerlimitermanager.R
import xyz.zidajoseph.speedometerlimitermanager.alert.SpeedLimit
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.app
import xyz.zidajoseph.speedometerlimitermanager.data.Settings
import xyz.zidajoseph.speedometerlimitermanager.service.Access
import xyz.zidajoseph.speedometerlimitermanager.service.ActionReceiver
import xyz.zidajoseph.speedometerlimitermanager.service.DriveState
import xyz.zidajoseph.speedometerlimitermanager.service.SpeedService

/** Ce que le widget montre. Sans la vitesse : il n'est redessiné que si une de ces valeurs change. */
data class WidgetState(val limits: List<SpeedLimit>, val running: Boolean, val sounding: Zone?) {
    constructor(settings: Settings, drive: DriveState) : this(settings.limits, drive.running, drive.sounding)
}

class LimitsWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        manager.updateAppWidget(appWidgetIds, views(context, WidgetState(context.app.settings.value, context.app.drive.value)))
    }

    companion object {
        fun render(context: Context, state: WidgetState) {
            // Absent sur les appareils sans prise en charge des widgets.
            val manager = AppWidgetManager.getInstance(context) ?: return
            val ids = manager.getAppWidgetIds(ComponentName(context, LimitsWidget::class.java))
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, views(context, state))
        }

        internal fun views(context: Context, state: WidgetState) =
            RemoteViews(context.packageName, R.layout.widget_limits).apply {
                state.limits.forEach { limit ->
                    val city = limit.zone == Zone.CITY
                    val cell = if (city) R.id.city else R.id.road
                    val value = if (city) R.id.city_value else R.id.road_value
                    val label = if (city) R.id.city_label else R.id.road_label
                    val name = context.getString(if (city) R.string.city else R.string.road)
                    setTextViewText(value, limit.kmh.toString())
                    setTextColor(value, ink(context, limit.enabled))
                    setTextColor(label, ink(context, limit.enabled))
                    setInt(
                        cell, "setBackgroundResource",
                        when {
                            state.sounding == limit.zone -> R.drawable.widget_cell_alert
                            limit.enabled -> R.drawable.widget_cell_on
                            else -> R.drawable.widget_cell_off
                        },
                    )
                    setContentDescription(
                        cell,
                        context.getString(R.string.limit_description, name, limit.kmh) + ", " +
                            context.getString(if (limit.enabled) R.string.limit_on else R.string.limit_off),
                    )
                    setOnClickPendingIntent(cell, ActionReceiver.toggle(context, limit.zone))
                }
                setTextViewText(
                    R.id.power_label,
                    context.getString(if (state.running) R.string.widget_running else R.string.widget_stopped),
                )
                setTextColor(R.id.power_label, ink(context, state.running))
                setInt(R.id.power_icon, "setColorFilter", ink(context, state.running))
                setInt(
                    R.id.power, "setBackgroundResource",
                    if (state.running) R.drawable.widget_cell_on else R.drawable.widget_cell_off,
                )
                setOnClickPendingIntent(R.id.power, power(context, state.running))
            }

        private fun ink(context: Context, on: Boolean) =
            context.getColor(if (on) R.color.widget_ink_on else R.color.widget_ink_off)

        /** Un appui sur un widget a le droit de lancer un service de position, même en arrière-plan. */
        private fun power(context: Context, running: Boolean): PendingIntent = when {
            running -> ActionReceiver.stop(context)
            Access.LOCATION.isGranted(context) -> PendingIntent.getForegroundService(
                context, 0, SpeedService.intent(context), PendingIntent.FLAG_IMMUTABLE,
            )
            else -> PendingIntent.getActivity(
                context, 1, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
            )
        }
    }
}
