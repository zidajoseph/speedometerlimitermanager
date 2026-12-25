package xyz.zidajoseph.speedometerlimitermanager.alert

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LimitMonitorTest {

    private val both = limits(city = true, road = true)
    private val roadOnly = limits(city = false, road = true)
    private val cityOnly = limits(city = true, road = false)

    @Test
    fun `silence at or below the limit`() {
        val monitor = LimitMonitor()
        assertNull(monitor.update(0f, both))
        assertNull(monitor.update(50f, both))
    }

    @Test
    fun `sounds as soon as the limit is exceeded`() {
        assertEquals(CITY, LimitMonitor().update(50.5f, both))
    }

    @Test
    fun `highest exceeded limit wins`() {
        assertEquals(ROAD, LimitMonitor().update(95f, both))
    }

    @Test
    fun `highest limit wins even when the limits are swapped`() {
        val swapped = listOf(SpeedLimit(90, true), SpeedLimit(50, true))
        assertEquals(0, LimitMonitor().update(95f, swapped))
    }

    @Test
    fun `disabled limit never sounds`() {
        assertNull(LimitMonitor().update(80f, roadOnly))
        assertEquals(CITY, LimitMonitor().update(120f, cityOnly))
    }

    @Test
    fun `alert holds until two kmh below the limit`() {
        val monitor = LimitMonitor()
        assertEquals(CITY, monitor.update(51f, both))
        assertEquals(CITY, monitor.update(49f, both))
        assertNull(monitor.update(48f, both))
        assertNull(monitor.update(49.5f, both))
    }

    @Test
    fun `falls back to the lower limit when slowing down`() {
        val monitor = LimitMonitor()
        assertEquals(ROAD, monitor.update(92f, both))
        assertEquals(CITY, monitor.update(87f, both))
    }

    @Test
    fun `switching a limit off silences it immediately`() {
        val monitor = LimitMonitor()
        assertEquals(CITY, monitor.update(70f, both))
        assertNull(monitor.update(70f, roadOnly))
    }

    @Test
    fun `losing the gps signal stops the alert and clears its memory`() {
        val monitor = LimitMonitor()
        assertEquals(CITY, monitor.update(60f, both))
        assertNull(monitor.update(null, both))
        assertNull(monitor.update(49f, both))
    }

    @Test
    fun `margin delays the alert`() {
        val monitor = LimitMonitor(marginKmh = 5)
        assertNull(monitor.update(55f, both))
        assertEquals(CITY, monitor.update(56f, both))
    }

    private fun limits(city: Boolean, road: Boolean) =
        listOf(SpeedLimit(50, city), SpeedLimit(90, road))

    private companion object {
        const val CITY = 0
        const val ROAD = 1
    }
}
