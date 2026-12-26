package xyz.zidajoseph.speedometerlimitermanager.alert

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import androidx.annotation.RawRes
import xyz.zidajoseph.speedometerlimitermanager.R

/** Son d'une limite et rythme de sa répétition. */
enum class AlertSound(val zone: Zone, @param:RawRes val sound: Int, val periodMs: Long) {
    CITY(Zone.CITY, R.raw.beep_city, 3_000),
    ROAD(Zone.ROAD, R.raw.beep_road, 1_500);

    companion object {
        fun of(zone: Zone) = entries.first { it.zone == zone }
    }
}

/** Joue les bips tant qu'une limite est dépassée. À utiliser depuis le thread principal. */
class AlertPlayer(context: Context) {

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val audioManager = context.getSystemService(AudioManager::class.java)
    private val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        .setAudioAttributes(attributes)
        .build()
    private val pool = SoundPool.Builder().setMaxStreams(1).setAudioAttributes(attributes).build()
    private val soundIds = AlertSound.entries.associateWith { pool.load(context, it.sound, 1) }
    private val loaded = mutableSetOf<Int>()

    /** Son demandé avant la fin de son chargement. */
    private var waiting: AlertSound? = null
    private val handler = Handler(Looper.getMainLooper())

    private var current: Zone? = null
    private var volume = 0
    private var hasFocus = false

    private val repeat = object : Runnable {
        override fun run() {
            val sound = AlertSound.of(current ?: return)
            play(sound)
            handler.postDelayed(this, sound.periodMs)
        }
    }

    init {
        pool.setOnLoadCompleteListener { _, id, _ ->
            loaded += id
            waiting?.takeIf { soundIds[it] == id }?.let(::play)
        }
    }

    /** Démarre, change ou arrête l'alerte. Sans effet si rien n'a changé. */
    fun set(zone: Zone?, volume: Int, duckMusic: Boolean) {
        this.volume = volume
        holdFocus(zone != null && duckMusic)
        if (zone == current) return
        current = zone
        handler.removeCallbacks(repeat)
        waiting = null
        if (zone != null) repeat.run()
    }

    /** Joue le son d'une limite une seule fois, pour les réglages. */
    fun preview(zone: Zone, volume: Int) {
        this.volume = volume
        play(AlertSound.of(zone))
    }

    fun release() {
        set(null, volume, duckMusic = false)
        pool.release()
    }

    private fun play(sound: AlertSound) {
        val id = soundIds.getValue(sound)
        if (id !in loaded) {
            waiting = sound
            return
        }
        waiting = null
        // L'oreille perçoit le volume de façon non linéaire : le carré rend les crans réguliers.
        val gain = (volume / 100f).let { it * it }
        pool.play(id, gain, gain, 1, 0, 1f)
    }

    /** La musique reste baissée pendant toute l'alerte, au lieu de remonter entre deux bips. */
    private fun holdFocus(hold: Boolean) {
        if (hold == hasFocus) return
        hasFocus = hold
        if (hold) audioManager.requestAudioFocus(focusRequest) else audioManager.abandonAudioFocusRequest(focusRequest)
    }
}
