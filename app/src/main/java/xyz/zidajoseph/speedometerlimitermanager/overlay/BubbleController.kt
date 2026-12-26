package xyz.zidajoseph.speedometerlimitermanager.overlay

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.os.Build
import android.provider.Settings.canDrawOverlays
import android.util.Log
import android.view.Display
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import xyz.zidajoseph.speedometerlimitermanager.MainActivity
import xyz.zidajoseph.speedometerlimitermanager.app
import xyz.zidajoseph.speedometerlimitermanager.data.Settings
import xyz.zidajoseph.speedometerlimitermanager.service.DriveState
import kotlin.math.min
import kotlin.math.roundToInt

/** Affiche la bulle au-dessus des autres apps et retient sa position. */
class BubbleController(private val context: Context) {

    // Un contexte de fenêtre est exigé depuis Android 11 pour mesurer correctement hors d'une activité.
    private val windowContext = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val display = context.getSystemService(DisplayManager::class.java).getDisplay(Display.DEFAULT_DISPLAY)
        context.createDisplayContext(display).createWindowContext(LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    } else {
        context
    }
    private val windowManager = windowContext.getSystemService(WindowManager::class.java)

    private var view: BubbleView? = null
    private var params = LayoutParams()
    private var last: Pair<DriveState, Settings>? = null

    fun show(state: DriveState, settings: Settings) {
        last = state to settings
        val bubble = view ?: attach(settings) ?: return
        bubble.render(state, settings)
    }

    fun hide() {
        last = null
        detach()
    }

    /** L'écran a changé de taille ou d'orientation. */
    fun rebuild() {
        val (state, settings) = last ?: return
        detach()
        show(state, settings)
    }

    private fun attach(settings: Settings): BubbleView? {
        if (!canDrawOverlays(context)) return null
        val metrics = windowContext.resources.displayMetrics
        val unit = min(metrics.widthPixels / 1280f, metrics.heightPixels / 720f)
        val bubble = BubbleView(
            windowContext,
            unit,
            onOpen = {
                context.startActivity(
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            },
            onToggle = { zone -> context.app.settings.update { toggled(zone) } },
            onDrag = ::move,
            onDrop = { context.app.settings.update { copy(bubblePosition = params.x to params.y) } },
        )
        val margin = (40 * unit).roundToInt()
        val (x, y) = settings.bubblePosition ?: (margin to margin)
        params = LayoutParams(
            LayoutParams.WRAP_CONTENT,
            LayoutParams.WRAP_CONTENT,
            LayoutParams.TYPE_APPLICATION_OVERLAY,
            LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            this.x = x
            this.y = y
        }
        // Rendue avant d'être mesurée, pour que la position tienne compte de la taille choisie.
        last?.let { bubble.render(it.first, it.second) }
        keepOnScreen(bubble)
        return try {
            windowManager.addView(bubble, params)
            view = bubble
            bubble
        } catch (e: RuntimeException) {
            // Des fabricants refusent la fenêtre alors que la permission est accordée.
            Log.w("BubbleController", "Superposition refusée", e)
            null
        }
    }

    private fun detach() {
        view?.let(windowManager::removeView)
        view = null
    }

    private fun move(dx: Int, dy: Int) {
        val bubble = view ?: return
        params.x += dx
        params.y += dy
        keepOnScreen(bubble)
        windowManager.updateViewLayout(bubble, params)
    }

    private fun keepOnScreen(bubble: View) {
        val metrics = windowContext.resources.displayMetrics
        bubble.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        params.x = params.x.coerceIn(0, (metrics.widthPixels - bubble.measuredWidth).coerceAtLeast(0))
        params.y = params.y.coerceIn(0, (metrics.heightPixels - bubble.measuredHeight).coerceAtLeast(0))
    }
}
