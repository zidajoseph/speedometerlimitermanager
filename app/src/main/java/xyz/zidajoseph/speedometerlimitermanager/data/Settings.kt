package xyz.zidajoseph.speedometerlimitermanager.data

import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import xyz.zidajoseph.speedometerlimitermanager.alert.SpeedLimit
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone

data class Settings(
    val city: SpeedLimit = SpeedLimit(Zone.CITY, 50, enabled = true),
    val road: SpeedLimit = SpeedLimit(Zone.ROAD, 90, enabled = true),
    /** De 0 à 100. */
    val volume: Int = 80,
    val duckMusic: Boolean = true,
    val correctionKmh: Int = 0,
    val marginKmh: Int = 0,
    val bubble: Boolean = true,
    val compactBubble: Boolean = false,
    /** Position de la bulle en pixels, ou `null` tant qu'elle n'a pas été déplacée. */
    val bubblePosition: Pair<Int, Int>? = null,
    val startWithCar: Boolean = true,
    /** Le premier lancement est terminé. */
    val onboarded: Boolean = false,
) {
    val limits: List<SpeedLimit> get() = listOf(city, road)

    fun limit(zone: Zone) = if (zone == Zone.CITY) city else road

    fun toggled(zone: Zone) = with(limit(zone)) { withLimit(copy(enabled = !enabled)) }

    /** La valeur est ramenée dans [LIMIT_RANGE]. */
    fun withKmh(zone: Zone, kmh: Int) = withLimit(limit(zone).copy(kmh = kmh.coerceIn(LIMIT_RANGE)))

    private fun withLimit(limit: SpeedLimit) =
        if (limit.zone == Zone.CITY) copy(city = limit) else copy(road = limit)

    companion object {
        val LIMIT_RANGE = 20..130
        const val LIMIT_STEP = 5
    }
}

/** Réglages conservés d'un trajet à l'autre. */
class SettingsStore(private val prefs: SharedPreferences) {

    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    val value: Settings get() = _settings.value

    /** À appeler depuis le thread principal. */
    fun update(transform: Settings.() -> Settings) {
        val new = _settings.value.transform()
        if (new == _settings.value) return
        _settings.value = new
        write(new)
    }

    private fun read(): Settings {
        val default = Settings()
        fun limit(limit: SpeedLimit) = limit.copy(
            kmh = prefs.getInt("${limit.zone}_kmh", limit.kmh).coerceIn(Settings.LIMIT_RANGE),
            enabled = prefs.getBoolean("${limit.zone}_enabled", limit.enabled),
        )
        return Settings(
            city = limit(default.city),
            road = limit(default.road),
            volume = prefs.getInt("volume", default.volume),
            duckMusic = prefs.getBoolean("duckMusic", default.duckMusic),
            correctionKmh = prefs.getInt("correctionKmh", default.correctionKmh),
            marginKmh = prefs.getInt("marginKmh", default.marginKmh),
            bubble = prefs.getBoolean("bubble", default.bubble),
            compactBubble = prefs.getBoolean("compactBubble", default.compactBubble),
            bubblePosition = if (prefs.contains("bubbleX")) {
                prefs.getInt("bubbleX", 0) to prefs.getInt("bubbleY", 0)
            } else {
                null
            },
            startWithCar = prefs.getBoolean("startWithCar", default.startWithCar),
            onboarded = prefs.getBoolean("onboarded", default.onboarded),
        )
    }

    private fun write(settings: Settings) = prefs.edit {
        settings.limits.forEach {
            putInt("${it.zone}_kmh", it.kmh)
            putBoolean("${it.zone}_enabled", it.enabled)
        }
        putInt("volume", settings.volume)
        putBoolean("duckMusic", settings.duckMusic)
        putInt("correctionKmh", settings.correctionKmh)
        putInt("marginKmh", settings.marginKmh)
        putBoolean("bubble", settings.bubble)
        putBoolean("compactBubble", settings.compactBubble)
        settings.bubblePosition?.let { (x, y) ->
            putInt("bubbleX", x)
            putInt("bubbleY", y)
        }
        putBoolean("startWithCar", settings.startWithCar)
        putBoolean("onboarded", settings.onboarded)
    }
}
