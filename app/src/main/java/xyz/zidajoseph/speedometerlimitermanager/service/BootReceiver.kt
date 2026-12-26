package xyz.zidajoseph.speedometerlimitermanager.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import xyz.zidajoseph.speedometerlimitermanager.app

/** Reprend la surveillance quand l'autoradio s'allume ou que l'app vient d'être mise à jour. */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS || !context.app.settings.value.startWithCar) return
        if (!SpeedService.startFromBackground(context)) {
            Log.w("BootReceiver", "Démarrage impossible sans position « Toujours autoriser »")
        }
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            // Démarrage rapide de certains appareils.
            "android.intent.action.QUICKBOOT_POWERON",
        )
    }
}
