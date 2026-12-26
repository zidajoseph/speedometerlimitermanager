package xyz.zidajoseph.speedometerlimitermanager.data

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone

@RunWith(RobolectricTestRunner::class)
class SettingsStoreTest {

    private val prefs = RuntimeEnvironment.getApplication().getSharedPreferences("test", Context.MODE_PRIVATE)

    @Test
    fun `valeurs de depart`() {
        val settings = SettingsStore(prefs).value
        assertEquals(listOf(50, 90), settings.limits.map { it.kmh })
        assertFalse(settings.onboarded)
    }

    @Test
    fun `tout est retrouve au trajet suivant`() {
        val store = SettingsStore(prefs)
        store.update {
            toggled(Zone.CITY).withKmh(Zone.ROAD, 110).copy(
                volume = 30, duckMusic = false, correctionKmh = 4, marginKmh = 3, bubble = false,
                compactBubble = true, bubblePosition = 12 to 34, startWithCar = false, onboarded = true,
            )
        }
        assertEquals(store.value, SettingsStore(prefs).value)
        assertFalse(store.value.city.enabled)
        assertEquals(110, store.value.road.kmh)
    }

    @Test
    fun `une limite reste entre 20 et 130`() {
        assertEquals(20, Settings().withKmh(Zone.CITY, 15).city.kmh)
        assertEquals(130, Settings().withKmh(Zone.ROAD, 135).road.kmh)
    }
}
