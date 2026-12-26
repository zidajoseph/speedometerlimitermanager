package xyz.zidajoseph.speedometerlimitermanager.overlay

import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowSettings
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.data.Settings
import xyz.zidajoseph.speedometerlimitermanager.service.DriveState

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w1280dp-h720dp-mdpi")
class BubbleTest {

    private val app = RuntimeEnvironment.getApplication()
    private val toggled = mutableListOf<Zone>()
    private var opened = 0
    private var moved = 0 to 0
    private var dropped = 0
    private val bubble = BubbleView(
        app, 1f, { opened++ }, { toggled += it },
        { dx, dy -> moved = moved.first + dx to moved.second + dy }, { dropped++ },
    )

    @Before
    fun setUp() {
        bubble.render(DriveState(), Settings())
        bubble.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        bubble.layout(0, 0, bubble.measuredWidth, bubble.measuredHeight)
    }

    private fun touch(action: Int, x: Float, y: Float) =
        bubble.dispatchTouchEvent(MotionEvent.obtain(0, 0, action, x, y, 0))

    @Test
    fun `les trois zones repondent a l'appui`() {
        (0 until (bubble as ViewGroup).childCount).forEach { bubble.getChildAt(it).performClick() }
        assertEquals(1, opened)
        assertEquals(listOf(Zone.CITY, Zone.ROAD), toggled)
    }

    @Test
    fun `glisser deplace la bulle sans basculer de limite`() {
        touch(MotionEvent.ACTION_DOWN, 200f, 70f)
        touch(MotionEvent.ACTION_MOVE, 240f, 70f)
        touch(MotionEvent.ACTION_MOVE, 300f, 100f)
        touch(MotionEvent.ACTION_UP, 300f, 100f)
        assertEquals(100 to 30, moved)
        assertEquals(1, dropped)
        assertEquals(emptyList<Zone>(), toggled)
    }

    @Test
    fun `la taille compacte ne garde que la vitesse`() {
        bubble.render(DriveState(), Settings(compactBubble = true))
        assertEquals(View.GONE, bubble.getChildAt(1).visibility)
        assertEquals(View.GONE, bubble.getChildAt(2).visibility)
    }

    @Test
    fun `sans autorisation, rien ne s'affiche et rien ne plante`() {
        ShadowSettings.setCanDrawOverlays(false)
        val controller = BubbleController(app)
        controller.show(DriveState(), Settings())
        controller.rebuild()
        controller.hide()
        assertNull(shadowOf(app).nextStartedActivity)
    }
}
