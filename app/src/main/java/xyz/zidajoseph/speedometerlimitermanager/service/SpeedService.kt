package xyz.zidajoseph.speedometerlimitermanager.service

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.content.res.Configuration
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import xyz.zidajoseph.speedometerlimitermanager.alert.AlertPlayer
import xyz.zidajoseph.speedometerlimitermanager.alert.LimitMonitor
import xyz.zidajoseph.speedometerlimitermanager.app
import xyz.zidajoseph.speedometerlimitermanager.overlay.BubbleController
import xyz.zidajoseph.speedometerlimitermanager.speed.SpeedFilter
import xyz.zidajoseph.speedometerlimitermanager.speed.SpeedSource

/**
 * Surveille la vitesse en permanence, même quand une autre app est à l'écran.
 * Seul composant qui lit le GPS et déclenche les bips.
 */
class SpeedService : Service() {

    private val scope = MainScope()
    private val handler = Handler(Looper.getMainLooper())
    private val filter = SpeedFilter()
    private val monitor = LimitMonitor()
    private lateinit var source: SpeedSource
    private lateinit var player: AlertPlayer
    private lateinit var bubble: BubbleController

    private var started = false
    private var gpsAvailable = true

    /** Réévalue quand la dernière mesure expire, pour couper l'alerte si le signal est perdu. */
    private val onSignalTimeout = Runnable { evaluate() }

    override fun onCreate() {
        super.onCreate()
        source = SpeedSource(this, ::onSpeed, ::onGpsAvailability)
        player = AlertPlayer(this)
        bubble = BubbleController(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!goForeground()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!started) {
            started = true
            source.start()
            observe()
        }
        return START_STICKY
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        bubble.rebuild()
    }

    override fun onDestroy() {
        scope.cancel()
        handler.removeCallbacks(onSignalTimeout)
        if (started) source.stop()
        player.release()
        bubble.hide()
        app.drive.value = DriveState()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun goForeground(): Boolean = try {
        ServiceCompat.startForeground(
            this,
            SpeedNotification.ID,
            SpeedNotification.build(this, app.settings.value),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
        )
        true
    } catch (e: SecurityException) {
        // Relancé par le système en arrière-plan sans « Toujours autoriser ».
        Log.w(TAG, "Position refusée au démarrage", e)
        false
    } catch (e: IllegalStateException) {
        Log.w(TAG, "Démarrage en arrière-plan refusé", e)
        false
    }

    private fun observe() {
        // Un réglage changé agit tout de suite, sans attendre la prochaine mesure.
        scope.launch { app.settings.settings.collect { evaluate() } }
        scope.launch {
            app.settings.settings.map { it.limits }.distinctUntilChanged()
                .collect { SpeedNotification.update(this@SpeedService, app.settings.value) }
        }
        scope.launch {
            combine(app.drive, app.settings.settings, app.screenVisible, ::Triple)
                .collect { (state, settings, screenVisible) ->
                    if (settings.bubble && !screenVisible) bubble.show(state, settings) else bubble.hide()
                }
        }
    }

    private fun onSpeed(metersPerSecond: Float) {
        gpsAvailable = true
        filter.onFix(SystemClock.elapsedRealtime(), metersPerSecond)
        handler.removeCallbacks(onSignalTimeout)
        handler.postDelayed(onSignalTimeout, SpeedFilter.SIGNAL_TIMEOUT_MS)
        evaluate()
    }

    private fun onGpsAvailability(available: Boolean) {
        gpsAvailable = available
        evaluate()
    }

    private fun evaluate() {
        val settings = app.settings.value
        val speed = if (gpsAvailable) {
            filter.speedAt(SystemClock.elapsedRealtime(), settings.correctionKmh)
        } else {
            null
        }
        val zone = monitor.update(speed, settings.limits, settings.marginKmh)
        player.set(zone, settings.volume, settings.duckMusic)
        app.drive.value = DriveState(
            gps = when {
                !gpsAvailable -> GpsStatus.DISABLED
                speed != null -> GpsStatus.OK
                filter.hasFix -> GpsStatus.LOST
                else -> GpsStatus.SEARCHING
            },
            speedKmh = speed,
            sounding = zone,
        )
    }

    companion object {
        private const val TAG = "SpeedService"

        fun intent(context: Context) = Intent(context, SpeedService::class.java)

        /**
         * À appeler quand l'app est visible ou après un appui de l'utilisateur.
         * @return `false` si la position précise n'est pas accordée.
         */
        fun start(context: Context): Boolean {
            if (!Access.LOCATION.isGranted(context)) return false
            ContextCompat.startForegroundService(context, intent(context))
            return true
        }

        /** Depuis l'arrière-plan, Android exige « Toujours autoriser ». */
        fun startFromBackground(context: Context): Boolean =
            Access.BACKGROUND_LOCATION.isGranted(context) && start(context)

        fun stop(context: Context) {
            context.stopService(intent(context))
        }
    }
}
