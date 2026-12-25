package xyz.zidajoseph.speedometerlimitermanager.alert

/** Une limite de vitesse que le conducteur active ou coupe d'un appui. */
data class SpeedLimit(val kmh: Int, val enabled: Boolean)

/**
 * Décide quelle limite doit sonner pour une vitesse donnée.
 *
 * Une alerte démarre au-dessus de `limite + marginKmh` et ne s'arrête qu'à
 * [HYSTERESIS_KMH] sous ce seuil, pour éviter les bips en rafale autour de la limite.
 */
class LimitMonitor(private val marginKmh: Int = 0) {

    private var sounding = emptySet<Int>()

    /**
     * @param speedKmh vitesse actuelle, ou `null` si le signal GPS est perdu.
     * @return l'indice dans [limits] de la limite qui doit sonner, ou `null`.
     *   Si plusieurs limites sont dépassées, la plus haute l'emporte.
     */
    fun update(speedKmh: Float?, limits: List<SpeedLimit>): Int? {
        sounding = if (speedKmh == null) {
            emptySet()
        } else {
            limits.indices.filterTo(mutableSetOf()) { i ->
                val threshold = limits[i].kmh + marginKmh
                val stopBelow = if (i in sounding) threshold - HYSTERESIS_KMH else threshold
                limits[i].enabled && speedKmh > stopBelow
            }
        }
        return sounding.maxByOrNull { limits[it].kmh }
    }

    companion object {
        const val HYSTERESIS_KMH = 2
    }
}
