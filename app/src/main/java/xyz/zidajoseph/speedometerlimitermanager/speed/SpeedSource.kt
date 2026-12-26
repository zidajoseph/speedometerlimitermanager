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

    /** Dernières positions, utiles seulement si le GPS ne donne pas la vitesse. */
    private val track = ArrayDeque<Location>()

    // Toutes les méthodes sont redéfinies : avant Android 11, elles n'ont pas d'implémentation par défaut.
    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            speedOf(location)?.let(onSpeed)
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

    private fun speedOf(location: Location): Float? = if (location.hasSpeed()) location.speed else speedFromTrack(location)

    /**
     * Certains GPS d'autoradio ne donnent pas la vitesse : on la déduit de la distance parcourue,
     * sur au moins [MIN_TRACK_S] secondes. Entre deux positions trop proches, elle sauterait sans cesse.
     */
    private fun speedFromTrack(location: Location): Float? {
        if (track.isNotEmpty() && secondsBetween(track.last(), location) > MAX_GAP_S) track.clear()
        track.addLast(location)
        while (track.size > 2 && secondsBetween(track[1], location) >= MIN_TRACK_S) track.removeFirst()
        val seconds = secondsBetween(track.first(), location)
        return if (seconds >= MIN_TRACK_S) track.first().distanceTo(location) / seconds else null
    }

    private fun secondsBetween(from: Location, to: Location) =
        (to.elapsedRealtimeNanos - from.elapsedRealtimeNanos) / 1e9f

    private companion object {
        const val INTERVAL_MS = 1_000L
        const val MIN_TRACK_S = 1.9f
        const val MAX_GAP_S = 3f
    }
}
