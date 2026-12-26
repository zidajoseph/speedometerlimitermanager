package xyz.zidajoseph.speedometerlimitermanager.speed

import kotlin.math.roundToInt

/** Transforme les mesures brutes du GPS en vitesse affichable. */
class SpeedFilter {

    private var lastFixAt: Long? = null
    private var lastKmh = 0f

    /** Vrai dès la première mesure reçue. */
    val hasFix: Boolean get() = lastFixAt != null

    fun onFix(timeMs: Long, metersPerSecond: Float) {
        if (!metersPerSecond.isFinite() || metersPerSecond < 0f) return
        lastFixAt = timeMs
        lastKmh = metersPerSecond * 3.6f
    }

    /**
     * @param correctionKmh ajouté en mouvement, pour coller au compteur de la voiture.
     * @return la vitesse en km/h, ou `null` si la dernière mesure est trop ancienne.
     */
    fun speedAt(timeMs: Long, correctionKmh: Int = 0): Int? {
        val fixAt = lastFixAt ?: return null
        if (timeMs - fixAt >= SIGNAL_TIMEOUT_MS) return null
        // À l'arrêt, le GPS « bouge » de quelques km/h.
        if (lastKmh < STANDSTILL_KMH) return 0
        return (lastKmh + correctionKmh).roundToInt()
    }

    companion object {
        const val SIGNAL_TIMEOUT_MS = 3_000L
        const val STANDSTILL_KMH = 3f
    }
}
