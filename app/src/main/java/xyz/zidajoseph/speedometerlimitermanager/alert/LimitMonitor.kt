package xyz.zidajoseph.speedometerlimitermanager.alert

/** Les deux limites de l'app. L'ordre fixe celui de l'affichage. */
enum class Zone { CITY, ROAD }

/** Une limite de vitesse que le conducteur active ou coupe d'un appui. */
data class SpeedLimit(val zone: Zone, val kmh: Int, val enabled: Boolean)

/**
 * Décide quelle limite doit sonner pour une vitesse donnée.
 *
 * Une alerte démarre au-dessus de `limite + marge` et ne s'arrête qu'à
 * [HYSTERESIS_KMH] sous ce seuil, pour éviter les bips en rafale autour de la limite.
 */
class LimitMonitor {

    private var sounding = emptySet<Zone>()

    /**
     * @param speedKmh vitesse affichée, ou `null` si le signal GPS est perdu.
     * @return la limite qui doit sonner, ou `null`. Si les deux sont dépassées, la plus haute l'emporte.
     */
    fun update(speedKmh: Int?, limits: List<SpeedLimit>, marginKmh: Int = 0): Zone? {
        val exceeded = if (speedKmh == null) {
            emptyList()
        } else {
            limits.filter { limit ->
                val threshold = limit.kmh + marginKmh
                val stopAt = if (limit.zone in sounding) threshold - HYSTERESIS_KMH else threshold
                limit.enabled && speedKmh > stopAt
            }
        }
        sounding = exceeded.mapTo(mutableSetOf()) { it.zone }
        return exceeded.maxByOrNull { it.kmh }?.zone
    }

    companion object {
        const val HYSTERESIS_KMH = 2
    }
}
