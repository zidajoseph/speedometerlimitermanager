package xyz.zidajoseph.speedometerlimitermanager.alert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LimitMonitorTest {

    private val city = SpeedLimit(Zone.CITY, 50, enabled = true)
    private val road = SpeedLimit(Zone.ROAD, 90, enabled = true)
    private val both = listOf(city, road)
    private val monitor = LimitMonitor()

    @Test
    fun `silencieux jusqu'a la limite incluse`() {
        assertNull(monitor.update(49, both))
        assertNull(monitor.update(50, both))
    }

    @Test
    fun `sonne au-dessus de la limite`() = assertEquals(Zone.CITY, monitor.update(51, both))

    @Test
    fun `la plus haute limite depassee l'emporte`() = assertEquals(Zone.ROAD, monitor.update(91, both))

    @Test
    fun `la plus haute l'emporte meme si la ville est reglee au-dessus de la route`() =
        assertEquals(Zone.CITY, monitor.update(130, listOf(city.copy(kmh = 100), road)))

    @Test
    fun `une limite coupee ne sonne pas`() {
        assertEquals(Zone.CITY, monitor.update(120, listOf(city, road.copy(enabled = false))))
        assertNull(monitor.update(120, both.map { it.copy(enabled = false) }))
    }

    @Test
    fun `l'alerte ne s'arrete qu'a 2 km-h sous la limite`() {
        monitor.update(51, both)
        assertEquals(Zone.CITY, monitor.update(50, both))
        assertEquals(Zone.CITY, monitor.update(49, both))
        assertNull(monitor.update(48, both))
        assertNull(monitor.update(50, both))
    }

    @Test
    fun `couper une limite pendant l'alerte l'arrete aussitot`() {
        monitor.update(60, both)
        assertNull(monitor.update(60, listOf(city.copy(enabled = false), road)))
    }

    @Test
    fun `retombe sur la ville quand la route n'est plus depassee`() {
        assertEquals(Zone.ROAD, monitor.update(95, both))
        assertEquals(Zone.CITY, monitor.update(88, both))
    }

    @Test
    fun `la marge repousse le declenchement`() {
        assertNull(monitor.update(53, both, marginKmh = 3))
        assertEquals(Zone.CITY, monitor.update(54, both, marginKmh = 3))
        assertNull(monitor.update(51, both, marginKmh = 3))
    }

    @Test
    fun `la perte du signal arrete l'alerte`() {
        monitor.update(60, both)
        assertNull(monitor.update(null, both))
        assertNull(monitor.update(50, both))
    }
}
