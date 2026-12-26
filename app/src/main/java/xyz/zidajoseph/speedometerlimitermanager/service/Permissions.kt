package xyz.zidajoseph.speedometerlimitermanager.service

import android.Manifest.permission
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/** Accès demandés au premier lancement, dans l'ordre d'affichage. */
enum class Access {
    LOCATION,
    BACKGROUND_LOCATION,
    OVERLAY,
    BATTERY,
    NOTIFICATIONS;

    fun isGranted(context: Context): Boolean = when (this) {
        LOCATION -> context.has(permission.ACCESS_FINE_LOCATION)
        BACKGROUND_LOCATION -> LOCATION.isGranted(context) &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || context.has(permission.ACCESS_BACKGROUND_LOCATION))
        OVERLAY -> Settings.canDrawOverlays(context)
        BATTERY -> context.getSystemService(PowerManager::class.java)
            .isIgnoringBatteryOptimizations(context.packageName)
        NOTIFICATIONS -> Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.has(permission.POST_NOTIFICATIONS)
    }

    companion object {
        fun missing(context: Context): List<Access> = entries.filterNot { it.isGranted(context) }

        private fun Context.has(name: String) =
            ContextCompat.checkSelfPermission(this, name) == PackageManager.PERMISSION_GRANTED
    }
}
