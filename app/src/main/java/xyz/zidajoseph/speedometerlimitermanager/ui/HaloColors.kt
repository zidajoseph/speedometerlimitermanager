package xyz.zidajoseph.speedometerlimitermanager.ui

/** Couleurs du design Halo, en ARGB : partagées entre Compose et les vues natives de la bulle. */
object HaloColors {
    const val BACKGROUND = 0xFF0A0E11.toInt()
    const val PANEL = 0xFF0F1519.toInt()
    const val INK = 0xFFFFFFFF.toInt()
    const val INK_SOFT = 0xFFB7C3CA.toInt()
    const val INK_OFF = 0xFF98A5AD.toInt()
    const val FILL_OFF = 0x0DFFFFFF
    const val EDGE_OFF = 0x17FFFFFF
    const val TRACK = 0x1AFFFFFF

    /** Teintes d'un état : bleu Glace en conduite, rouge en alerte. */
    class Tone(val start: Int, val end: Int, val accent: Int, val fill: Int, val glow: Int, val message: Int)

    val CALM = Tone(
        start = 0xFF2F8DFF.toInt(),
        end = 0xFF8FF3FF.toInt(),
        accent = 0xFF63D6FF.toInt(),
        fill = 0x2663D6FF,
        glow = 0x293CA0FF,
        message = INK_SOFT,
    )
    val ALERT = Tone(
        start = 0xFFFF2D46.toInt(),
        end = 0xFFFF8A5C.toInt(),
        accent = 0xFFFF5A63.toInt(),
        fill = 0x52FF2D46,
        glow = 0x5CFF2D46,
        message = 0xFFFFA39D.toInt(),
    )

    fun tone(alert: Boolean) = if (alert) ALERT else CALM
}

/** Échelle du cadran, partagée entre l'écran et la bulle. */
const val GAUGE_MAX_KMH = 140
