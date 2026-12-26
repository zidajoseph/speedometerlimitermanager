package xyz.zidajoseph.speedometerlimitermanager.service

import xyz.zidajoseph.speedometerlimitermanager.alert.SpeedLimit
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone

enum class GpsStatus {
    /** La surveillance est arrêtée. */
    OFF,

    /** Le GPS est désactivé dans les réglages de l'appareil. */
    DISABLED,

    /** Aucune mesure reçue depuis le démarrage. */
    SEARCHING,
    OK,

    /** Le signal a été reçu puis perdu, dans un tunnel par exemple. */
    LOST,
}

/** Ce que l'écran, la bulle et le widget affichent. */
data class DriveState(
    val gps: GpsStatus = GpsStatus.OFF,
    /** `null` quand la vitesse est inconnue. */
    val speedKmh: Int? = null,
    /** Limite dépassée qui sonne en ce moment. */
    val sounding: Zone? = null,
) {
    val running: Boolean get() = gps != GpsStatus.OFF
}

/** Situation du conducteur par rapport à ses limites. */
sealed interface DriveMessage {
    data object Paused : DriveMessage
    data object NoLimit : DriveMessage

    /** Repassé sous la limite, mais l'alerte n'est pas encore levée. */
    data object SlowDown : DriveMessage
    data class Over(val kmh: Int) : DriveMessage
    data class Before(val kmh: Int, val limit: Int) : DriveMessage

    companion object {
        fun of(state: DriveState, limits: List<SpeedLimit>): DriveMessage {
            val speed = state.speedKmh ?: return Paused
            val active = limits.filter { it.enabled }
            val exceeded = active.filter { it.kmh < speed }.maxOfOrNull { it.kmh }
            val next = active.filter { it.kmh >= speed }.minOfOrNull { it.kmh }
            val sounding = active.firstOrNull { it.zone == state.sounding }
            return when {
                sounding != null && speed <= sounding.kmh -> SlowDown
                sounding != null -> Over(speed - sounding.kmh)
                // Limite dépassée, mais dans la marge choisie : pas de bip.
                exceeded != null -> Over(speed - exceeded)
                next != null -> Before(next - speed, next)
                else -> NoLimit
            }
        }
    }
}
