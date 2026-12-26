package xyz.zidajoseph.speedometerlimitermanager.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.height
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.data.Settings
import xyz.zidajoseph.speedometerlimitermanager.overlay.BubbleView
import xyz.zidajoseph.speedometerlimitermanager.service.Access
import xyz.zidajoseph.speedometerlimitermanager.service.DriveState
import xyz.zidajoseph.speedometerlimitermanager.service.GpsStatus
import xyz.zidajoseph.speedometerlimitermanager.widget.LimitsWidget
import xyz.zidajoseph.speedometerlimitermanager.widget.WidgetState
import java.io.File

/** Dessine chaque écran aux formats d'autoradio courants, dans `app/build/screenshots`. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "fr-w1280dp-h720dp-land-mdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val settings = Settings(onboarded = true)
    private val cityOff = settings.toggled(Zone.CITY)

    private fun save(name: String, bitmap: Bitmap) =
        File("build/screenshots").apply { mkdirs() }.resolve("$name.png").outputStream()
            .use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

    private fun screen(name: String, content: @Composable () -> Unit) {
        compose.setContent(content)
        compose.waitForIdle()
        save(name, compose.onRoot().captureToImage().asAndroidBitmap())
    }

    /** @param text doit être visible sous la vitesse. */
    private fun drive(name: String, state: DriveState, text: String, settings: Settings = this.settings) {
        screen(name) { DriveScreen(state, settings, DriveActions()) }
        val shown = compose.onNodeWithText(text).assertIsDisplayed().getBoundsInRoot()
        val speed = compose.onNodeWithText(state.speedKmh?.toString() ?: "– –").getBoundsInRoot()
        assertTrue("« $text » chevauche la vitesse", shown.top > (speed.top + speed.bottom) / 2)
        assertTrue("« $text » est coupé", shown.height.value > 12)
    }

    @Test
    fun conduite() = drive("conduite", DriveState(GpsStatus.OK, 72), "18 km/h avant 90", cityOff)

    @Test
    fun alerte() = drive("alerte", DriveState(GpsStatus.OK, 57, Zone.CITY), "+7 km/h")

    @Test
    fun troisChiffres() = drive("trois-chiffres", DriveState(GpsStatus.OK, 128, Zone.ROAD), "+18 km/h", settings.withKmh(Zone.ROAD, 110))

    @Test
    fun signalPerdu() = drive("signal-perdu", DriveState(GpsStatus.LOST), "Alertes en pause")

    @Test
    fun arretee() = drive("arretee", DriveState(), "Démarrer")

    @Test
    @Config(qualifiers = "fr-w1024dp-h600dp-land-mdpi")
    fun petitEcran() = drive("conduite-1024x600", DriveState(GpsStatus.OK, 57, Zone.CITY), "+7 km/h")

    @Test
    @Config(qualifiers = "fr-w1920dp-h720dp-land-mdpi")
    fun ecranLarge() = drive("conduite-1920x720", DriveState(GpsStatus.OK, 72), "18 km/h avant 90", cityOff)

    @Test
    fun limites() = screen("limites") { LimitsScreen(settings.withKmh(Zone.ROAD, 130), { _, _ -> }, {}, {}) }

    @Test
    fun reglages() = screen("reglages") { SettingsScreen(settings, true, 2, {}, {}, {}, {}, {}) }

    @Test
    fun autorisations() = screen("autorisations") {
        PermissionsScreen(listOf(Access.OVERLAY, Access.BATTERY, Access.NOTIFICATIONS), {}, {})
    }

    @Test
    fun bulleEtWidget() {
        val app = RuntimeEnvironment.getApplication()
        fun bubble(state: DriveState, settings: Settings) =
            BubbleView(app, 1f, {}, {}, { _, _ -> }, {}).apply { render(state, settings) }

        fun draw(name: String, view: View, width: Int, height: Int) {
            view.measure(width, height)
            view.layout(0, 0, view.measuredWidth, view.measuredHeight)
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            save(name, bitmap)
        }

        val free = View.MeasureSpec.UNSPECIFIED
        draw("bulle", bubble(DriveState(GpsStatus.OK, 72), cityOff), free, free)
        draw("bulle-alerte", bubble(DriveState(GpsStatus.OK, 128, Zone.ROAD), settings), free, free)
        draw("bulle-compacte", bubble(DriveState(GpsStatus.LOST), settings.copy(compactBubble = true)), free, free)

        fun widget(name: String, state: WidgetState, width: Int, height: Int) = draw(
            name,
            LimitsWidget.views(app, state).apply(app, FrameLayout(app)),
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(height, View.MeasureSpec.EXACTLY),
        )
        widget("widget", WidgetState(cityOff.limits, true, null), 460, 180)
        widget("widget-petit", WidgetState(settings.limits, false, Zone.CITY), 260, 90)
    }
}
