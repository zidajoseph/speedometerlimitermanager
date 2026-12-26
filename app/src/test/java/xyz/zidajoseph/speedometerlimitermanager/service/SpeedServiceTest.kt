package xyz.zidajoseph.speedometerlimitermanager.service

import android.Manifest.permission
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Looper
import android.os.SystemClock
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.shadows.ShadowSettings
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.app
import java.time.Duration

/** Le trajet complet : mesures GPS simulées, limites, alerte et arrêt. */
@RunWith(RobolectricTestRunner::class)
class SpeedServiceTest {

    private val app = RuntimeEnvironment.getApplication().app
    private val gps = shadowOf(app.getSystemService(LocationManager::class.java))
    private val service = Robolectric.buildService(SpeedService::class.java)
    private val looper = shadowOf(Looper.getMainLooper())

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(permission.ACCESS_FINE_LOCATION, permission.ACCESS_COARSE_LOCATION)
        gps.setProviderEnabled(LocationManager.GPS_PROVIDER, true)
        ShadowSettings.setCanDrawOverlays(true)
    }

    @After
    fun tearDown() {
        looper.idle()
    }

    private fun start() {
        service.create().startCommand(0, 1)
        looper.idle()
    }

    private fun drive(kmh: Int) {
        looper.idleFor(Duration.ofSeconds(1))
        gps.simulateLocation(
            Location(LocationManager.GPS_PROVIDER).apply {
                speed = kmh / 3.6f
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                time = System.currentTimeMillis()
            },
        )
        looper.idle()
    }

    @Test
    fun `cherche le GPS au demarrage, avec une notification`() {
        start()
        assertEquals(DriveState(GpsStatus.SEARCHING), app.drive.value)
        assertNotNull(shadowOf(service.get()).lastForegroundNotification)
    }

    @Test
    fun `sonne au-dessus de 50 puis de 90, et se tait en ralentissant`() {
        start()
        drive(45)
        assertEquals(DriveState(GpsStatus.OK, 45, null), app.drive.value)
        drive(56)
        assertEquals(DriveState(GpsStatus.OK, 56, Zone.CITY), app.drive.value)
        drive(97)
        assertEquals(Zone.ROAD, app.drive.value.sounding)
        drive(40)
        assertNull(app.drive.value.sounding)
    }

    @Test
    fun `couper une limite agit sans attendre le GPS`() {
        start()
        drive(56)
        app.settings.update { toggled(Zone.CITY) }
        looper.idle()
        assertNull(app.drive.value.sounding)
    }

    @Test
    fun `signal perdu apres 3 secondes, sans bip`() {
        start()
        drive(70)
        looper.idleFor(Duration.ofSeconds(3))
        assertEquals(DriveState(GpsStatus.LOST), app.drive.value)
        drive(70)
        assertEquals(Zone.CITY, app.drive.value.sounding)
    }

    @Test
    fun `deduit la vitesse des positions quand le GPS ne la donne pas`() {
        start()
        // 20 m/s vers le nord, chaque position étant envoyée deux fois comme le font certains GPS.
        repeat(12) { i ->
            looper.idleFor(Duration.ofMillis(if (i % 2 == 0) 900 else 100))
            gps.simulateLocation(
                Location(LocationManager.GPS_PROVIDER).apply {
                    latitude = 48.85 + (i / 2) * 20 / 111_195.0
                    longitude = 2.35
                    elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                    time = System.currentTimeMillis()
                },
            )
            looper.idle()
            if (i >= 6) assertEquals(72f, app.drive.value.speedKmh!!.toFloat(), 5f)
        }
    }

    @Test
    fun `GPS coupe dans les reglages`() {
        start()
        gps.setProviderEnabled(LocationManager.GPS_PROVIDER, false)
        looper.idle()
        assertEquals(GpsStatus.DISABLED, app.drive.value.gps)
    }

    @Test
    fun `l'arret remet tout a zero`() {
        start()
        drive(70)
        service.destroy()
        assertEquals(DriveState(), app.drive.value)
    }

    @Test
    fun `demarre avec la voiture seulement si la position est toujours autorisee`() {
        val boot = Intent(Intent.ACTION_BOOT_COMPLETED)
        BootReceiver().onReceive(app, boot)
        assertNull(shadowOf(app).nextStartedService)

        shadowOf(app).grantPermissions(permission.ACCESS_BACKGROUND_LOCATION)
        app.settings.update { copy(startWithCar = false) }
        BootReceiver().onReceive(app, boot)
        assertNull(shadowOf(app).nextStartedService)

        app.settings.update { copy(startWithCar = true) }
        BootReceiver().onReceive(app, boot)
        assertEquals(SpeedService::class.java.name, shadowOf(app).nextStartedService.component?.className)
    }

    @Test
    fun `le bouton du widget bascule la limite`() {
        ActionReceiver.toggle(app, Zone.ROAD).send()
        looper.idle()
        assertFalse(app.settings.value.road.enabled)
    }
}
