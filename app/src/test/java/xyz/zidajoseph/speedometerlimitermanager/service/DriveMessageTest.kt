package xyz.zidajoseph.speedometerlimitermanager.service

import org.junit.Assert.assertEquals
import org.junit.Test
import xyz.zidajoseph.speedometerlimitermanager.alert.SpeedLimit
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone

class DriveMessageTest {

    private val city = SpeedLimit(Zone.CITY, 50, enabled = true)
    private val road = SpeedLimit(Zone.ROAD, 90, enabled = true)

    private fun message(speed: Int?, sounding: Zone? = null, limits: List<SpeedLimit> = listOf(city, road)) =
        DriveMessage.of(DriveState(GpsStatus.OK, speed, sounding), limits)

    @Test
    fun `annonce la prochaine limite`() {
        assertEquals(DriveMessage.Before(8, 50), message(42))
        assertEquals(DriveMessage.Before(0, 50), message(50))
        assertEquals(DriveMessage.Before(18, 90), message(72, limits = listOf(city.copy(enabled = false), road)))
    }

    @Test
    fun `annonce le depassement de la limite qui sonne`() {
        assertEquals(DriveMessage.Over(7), message(57, Zone.CITY))
        assertEquals(DriveMessage.Over(5), message(95, Zone.ROAD))
    }

    @Test
    fun `annonce le depassement dans la marge, sans bip`() = assertEquals(DriveMessage.Over(2), message(52))

    @Test
    fun `demande de ralentir encore quand l'alerte n'est pas levee`() =
        assertEquals(DriveMessage.SlowDown, message(49, Zone.CITY))

    @Test
    fun `sans limite ou sans vitesse`() {
        assertEquals(DriveMessage.NoLimit, message(72, limits = listOf(city.copy(enabled = false), road.copy(enabled = false))))
        assertEquals(DriveMessage.Paused, message(null))
    }
}
