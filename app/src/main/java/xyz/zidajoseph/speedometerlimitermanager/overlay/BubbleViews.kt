package xyz.zidajoseph.speedometerlimitermanager.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout
import xyz.zidajoseph.speedometerlimitermanager.R
import xyz.zidajoseph.speedometerlimitermanager.alert.SpeedLimit
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.data.Settings
import xyz.zidajoseph.speedometerlimitermanager.service.DriveState
import xyz.zidajoseph.speedometerlimitermanager.ui.GAUGE_MAX_KMH
import xyz.zidajoseph.speedometerlimitermanager.ui.HaloColors
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Bulle : cadran miniature et deux boutons de limite, déplaçable au doigt.
 *
 * Vues natives plutôt que Compose : plus légères, et seule la partie qui change est redessinée.
 * @param unit pixels de l'écran pour un pixel de la maquette (1280 × 720).
 */
@SuppressLint("ViewConstructor")
class BubbleView(
    context: Context,
    unit: Float,
    onOpen: () -> Unit,
    onToggle: (Zone) -> Unit,
    private val onDrag: (dx: Int, dy: Int) -> Unit,
    private val onDrop: () -> Unit,
) : LinearLayout(context) {

    private val speed = SpeedRing(context, unit).apply { setOnClickListener { onOpen() } }
    private val chips = Zone.entries.associateWith { zone ->
        LimitChip(context, unit).apply { setOnClickListener { onToggle(zone) } }
    }
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    init {
        fun px(value: Int) = (value * unit).roundToInt()
        gravity = Gravity.CENTER_VERTICAL
        setPadding(px(14), px(14), px(14), px(14))
        background = GradientDrawable().apply {
            setColor(HaloColors.PANEL)
            cornerRadius = 52 * unit
        }
        addView(speed, LayoutParams(px(124), px(124)))
        chips.values.forEach { addView(it, LayoutParams(px(104), px(104)).apply { marginStart = px(14) }) }
    }

    fun render(state: DriveState, settings: Settings) {
        speed.render(state)
        chips.forEach { (zone, chip) ->
            chip.visibility = if (settings.compactBubble) GONE else VISIBLE
            chip.render(settings.limit(zone), state.sounding == zone)
        }
    }

    // Un appui va aux boutons ; un déplacement au-delà du seuil appartient à la bulle entière.
    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                downX = event.rawX
                downY = event.rawY
                dragging = false
            }
            MotionEvent.ACTION_MOVE ->
                if (abs(event.rawX - downX) > slop || abs(event.rawY - downY) > slop) dragging = true
        }
        return dragging
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && (abs(event.rawX - downX) > slop || abs(event.rawY - downY) > slop)) dragging = true
                if (dragging) {
                    onDrag((event.rawX - downX).roundToInt(), (event.rawY - downY).roundToInt())
                    downX = event.rawX
                    downY = event.rawY
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> if (dragging) onDrop()
        }
        return true
    }
}

private fun textPaint(context: Context, size: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    typeface = context.resources.getFont(R.font.outfit_regular)
    fontFeatureSettings = "tnum"
    textAlign = Paint.Align.CENTER
    textSize = size
}

private fun Canvas.drawCentered(text: String, x: Float, y: Float, paint: Paint) =
    drawText(text, x, y - (paint.ascent() + paint.descent()) / 2, paint)

@SuppressLint("ViewConstructor")
private class SpeedRing(context: Context, private val unit: Float) : View(context) {

    private val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 9 * unit
    }
    private val number = textPaint(context, 54 * unit).apply { color = HaloColors.INK }
    private val caption = textPaint(context, 18 * unit).apply { color = HaloColors.INK_SOFT }
    private val kmh = context.getString(R.string.kmh)
    private val noSpeed = context.getString(R.string.no_speed)
    private var state = DriveState()

    init {
        contentDescription = context.getString(R.string.bubble_speed)
    }

    fun render(new: DriveState) {
        if (new == state) return
        state = new
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val inset = 8 * unit
        arc.color = HaloColors.TRACK
        canvas.drawArc(inset, inset, width - inset, height - inset, START, SWEEP, false, arc)
        val speed = state.speedKmh
        if (speed != null && speed > 0) {
            arc.color = HaloColors.tone(state.sounding != null).accent
            val sweep = SWEEP * speed.coerceAtMost(GAUGE_MAX_KMH) / GAUGE_MAX_KMH
            canvas.drawArc(inset, inset, width - inset, height - inset, START, sweep, false, arc)
        }
        number.textSize = (if (speed != null && speed > 99) 46 else 54) * unit
        canvas.drawCentered(speed?.toString() ?: noSpeed, width / 2f, 57 * unit, number)
        canvas.drawCentered(kmh, width / 2f, 99 * unit, caption)
    }

    private companion object {
        const val START = 135f
        const val SWEEP = 270f
    }
}

@SuppressLint("ViewConstructor")
private class LimitChip(context: Context, private val unit: Float) : View(context) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2 * unit
    }
    private val number = textPaint(context, 46 * unit)
    private var limit: SpeedLimit? = null
    private var alert = false

    fun render(newLimit: SpeedLimit, newAlert: Boolean) {
        if (newLimit == limit && newAlert == alert) return
        limit = newLimit
        alert = newAlert
        val name = context.getString(if (newLimit.zone == Zone.CITY) R.string.city else R.string.road)
        contentDescription = context.getString(R.string.limit_description, name, newLimit.kmh) + ", " +
            context.getString(if (newLimit.enabled) R.string.limit_on else R.string.limit_off)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val limit = limit ?: return
        val tone = HaloColors.tone(alert)
        fill.color = if (limit.enabled) tone.fill else HaloColors.FILL_OFF
        edge.color = if (limit.enabled) tone.accent else HaloColors.EDGE_OFF
        number.color = if (limit.enabled) HaloColors.INK else HaloColors.INK_OFF
        number.textSize = (if (limit.kmh > 99) 38 else 46) * unit
        val radius = 34 * unit
        val inset = edge.strokeWidth / 2
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, fill)
        canvas.drawRoundRect(inset, inset, width - inset, height - inset, radius - inset, radius - inset, edge)
        canvas.drawCentered(limit.kmh.toString(), width / 2f, height / 2f, number)
    }
}
