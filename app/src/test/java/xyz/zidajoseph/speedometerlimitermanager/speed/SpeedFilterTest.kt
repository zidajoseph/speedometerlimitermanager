package xyz.zidajoseph.speedometerlimitermanager.speed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class SpeedFilterTest {

    private val filter = SpeedFilter()

    @Test
    fun `inconnue avant la premiere mesure`() {
        assertNull(filter.speedAt(0))
        assertFalse(filter.hasFix)
    }

    @Test
    fun `convertit en km-h et arrondit`() {
        filter.onFix(0, 13.89f)
        assertEquals(50, filter.speedAt(0))
    }

    @Test
    fun `affiche zero a l'arret, meme avec une correction`() {
        filter.onFix(0, 0.8f)
        assertEquals(0, filter.speedAt(0, correctionKmh = 4))
    }

    @Test
    fun `ajoute la correction en mouvement`() {
        filter.onFix(0, 25f)
        assertEquals(94, filter.speedAt(0, correctionKmh = 4))
    }

    @Test
    fun `inconnue apres 3 secondes sans mesure, puis revient`() {
        filter.onFix(1_000, 20f)
        assertEquals(72, filter.speedAt(3_999))
        assertNull(filter.speedAt(4_000))
        filter.onFix(5_000, 10f)
        assertEquals(36, filter.speedAt(5_000))
    }

    @Test
    fun `ignore les mesures aberrantes`() {
        filter.onFix(0, Float.NaN)
        filter.onFix(0, -1f)
        assertNull(filter.speedAt(0))
    }
}
