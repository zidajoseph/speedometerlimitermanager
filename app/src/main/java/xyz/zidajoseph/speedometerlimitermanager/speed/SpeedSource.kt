package xyz.zidajoseph.speedometerlimitermanager.speed

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper

/**
 * Vitesse mesurée par le GPS de l'appareil, une fois par seconde.
 * Sans Google Play Services, souvent absent des autoradios.
 */
class SpeedSource(
    context: Context,
    private val onSpeed: (metersPerSecond: Float) -> Unit,
    private val onAvailability: (available: Boolean) -> Unit,
) {
    private val manager = context.getSystemService(LocationManager::class.java)
    private var previous: Location? = null

    // Toutes les méthodes sont redéfinies : avant Android 11, elles n'ont pas d'implémentation par défaut.
    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            speedOf(location)?.let(onSpeed)
            previous = location
        }

        override fun onProviderEnabled(provider: String) = onAvailability(true)

        override fun onProviderDisabled(provider: String) = onAvailability(false)

        @Deprecated("Appelée seulement avant Android 10")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    /** La position précise doit être accordée. */
    @SuppressLint("MissingPermission")
    fun start() {
        if (LocationManager.GPS_PROVIDER !in manager.allProviders) {
            onAvailability(false)
            return
        }
        onAvailability(manager.isProviderEnabled(LocationManager.GPS_PROVIDER))
        manager.requestLocationUpdates(
            LocationManager.GPS_PROVIDER, INTERVAL_MS, 0f, listener, Looper.getMainLooper(),
        )
    }

    fun stop() = manager.removeUpdates(listener)

    /** Certains GPS d'autoradio ne donnent pas la vitesse : on la déduit alors de la distance parcourue. */
    private fun speedOf(location: Location): Float? {
        if (location.hasSpeed()) return location.speed
        val from = previous ?: return null
        val seconds = (location.elapsedRealtimeNanos - from.elapsedRealtimeNanos) / 1e9f
        return if (seconds in 0.2f..5f) from.distanceTo(location) / seconds else null
    }

    private companion object {
        const val INTERVAL_MS = 1_000L
    }
}
