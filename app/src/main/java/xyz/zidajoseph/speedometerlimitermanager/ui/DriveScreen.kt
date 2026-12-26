package xyz.zidajoseph.speedometerlimitermanager.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import xyz.zidajoseph.speedometerlimitermanager.R
import xyz.zidajoseph.speedometerlimitermanager.alert.SpeedLimit
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.data.Settings
import xyz.zidajoseph.speedometerlimitermanager.service.DriveMessage
import xyz.zidajoseph.speedometerlimitermanager.service.DriveState
import xyz.zidajoseph.speedometerlimitermanager.service.GpsStatus
import java.util.Date
import kotlin.math.cos
import kotlin.math.sin

class DriveActions(
    val toggle: (Zone) -> Unit = {},
    val start: () -> Unit = {},
    val enableGps: () -> Unit = {},
    val bubble: () -> Unit = {},
    val limits: () -> Unit = {},
    val settings: () -> Unit = {},
)

@Composable
fun DriveScreen(state: DriveState, settings: Settings, actions: DriveActions) = HaloScreen {
    val tone = HaloColors.tone(state.sounding != null)
    Box(Modifier.fillMaxSize()) {
        Glow(tone)
        // Au-delà de 16:9, les cartes restent près du cadran plutôt qu'aux bords de l'écran.
        Box(Modifier.align(Alignment.Center).widthIn(max = 1440.dp).fillMaxSize()) {
            GpsLabel(state.gps, actions.enableGps, Modifier.align(Alignment.TopStart).padding(start = 40.dp, top = 24.dp))
            Clock(Modifier.align(Alignment.TopEnd).padding(end = 40.dp, top = 34.dp))
            Gauge(state, settings, tone, actions.start)
            LimitCard(
                settings.city, state.sounding == Zone.CITY, { actions.toggle(Zone.CITY) },
                Modifier.align(Alignment.CenterStart).padding(start = 40.dp),
            )
            LimitCard(
                settings.road, state.sounding == Zone.ROAD, { actions.toggle(Zone.ROAD) },
                Modifier.align(Alignment.CenterEnd).padding(end = 40.dp),
            )
            Row(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                PillButton(stringResource(R.string.nav_bubble), actions.bubble, icon = R.drawable.ic_bubble)
                PillButton(stringResource(R.string.nav_limits), actions.limits, icon = R.drawable.ic_limits)
                PillButton(stringResource(R.string.nav_settings), actions.settings, icon = R.drawable.ic_settings)
            }
        }
    }
}

@Composable
private fun Glow(tone: HaloColors.Tone) = Canvas(Modifier.fillMaxSize()) {
    drawRect(
        Brush.radialGradient(
            listOf(Color(tone.glow), Color(tone.glow).copy(alpha = 0f)),
            center = center.copy(y = center.y - 20.dp.toPx()),
            radius = 600.dp.toPx(),
        ),
    )
}

@Composable
private fun GpsLabel(gps: GpsStatus, onEnable: () -> Unit, modifier: Modifier) = Row(
    modifier
        .height(52.dp)
        .then(if (gps == GpsStatus.DISABLED) Modifier.clickable(role = Role.Button, onClick = onEnable) else Modifier),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Icon(R.drawable.ic_pin, 28, InkSoft)
    Label(
        stringResource(
            when (gps) {
                GpsStatus.OFF -> R.string.gps_off
                GpsStatus.DISABLED -> R.string.gps_disabled
                GpsStatus.SEARCHING -> R.string.gps_searching
                GpsStatus.OK -> R.string.gps_ok
                GpsStatus.LOST -> R.string.gps_lost
            },
        ),
        color = InkSoft,
    )
}

@Composable
private fun Clock(modifier: Modifier) {
    val context = LocalContext.current
    val time by produceState("") {
        val format = android.text.format.DateFormat.getTimeFormat(context)
        while (true) {
            val now = System.currentTimeMillis()
            value = format.format(Date(now))
            delay(MINUTE_MS - now % MINUTE_MS)
        }
    }
    Label(time, modifier, size = 28)
}

@Composable
private fun BoxScope.Gauge(state: DriveState, settings: Settings, tone: HaloColors.Tone, onStart: () -> Unit) {
    val speed = state.speedKmh
    // Un court fondu entre deux mesures ; rien ne s'anime quand la vitesse est stable.
    val shown by animateFloatAsState((speed ?: 0).coerceIn(0, GAUGE_MAX_KMH).toFloat(), tween(400), label = "vitesse")
    val active = settings.limits.filter { it.enabled }
    val message = messageText(DriveMessage.of(state, settings.limits))

    Canvas(Modifier.align(Alignment.Center).size((RADIUS * 2).dp)) { drawGauge(shown, tone, active) }
    active.forEach { limit ->
        val angle = angleOf(limit.kmh.toFloat())
        Label(
            limit.kmh.toString(),
            Modifier.align(Alignment.Center)
                .offset((LABEL_RADIUS * cos(angle)).dp, (LABEL_RADIUS * sin(angle)).dp)
                .clearAndSetSemantics {},
            size = 28,
            weight = FontWeight.Medium,
        )
    }
    Column(
        Modifier.align(Alignment.Center).offset(y = 24.dp).width(440.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Label(
            speed?.toString() ?: stringResource(R.string.no_speed),
            size = if (speed != null && speed > 99) 204 else 232,
            weight = FontWeight.Light,
            lineHeight = 206,
        )
        Label(stringResource(R.string.kmh), size = 30, color = InkSoft)
        Spacer(Modifier.height(if (state.running) 22.dp else 14.dp))
        if (state.running) {
            Label(message, Modifier.fillMaxWidth(), size = 28, weight = FontWeight.Medium, color = Color(tone.message), align = TextAlign.Center)
        } else {
            PillButton(stringResource(R.string.start), onStart, icon = R.drawable.ic_play, primary = true)
        }
    }
}

private fun DrawScope.drawGauge(speed: Float, tone: HaloColors.Tone, limits: List<SpeedLimit>) {
    val arcSize = Size(size.width, size.height)
    fun arc(brush: Brush, sweep: Float, width: Float) = drawArc(
        brush, START_ANGLE, sweep, useCenter = false, topLeft = Offset.Zero, size = arcSize,
        style = Stroke(width.dp.toPx(), cap = StrokeCap.Round),
    )
    arc(Brush.linearGradient(listOf(Color(HaloColors.TRACK), Color(HaloColors.TRACK))), SWEEP_ANGLE, 34f)
    if (speed > 0f) {
        val sweep = SWEEP_ANGLE * speed / GAUGE_MAX_KMH
        // Halo : traits translucides superposés, bien moins coûteux qu'un flou.
        val glow = Color(tone.accent)
        GLOW_LAYERS.forEach { (width, alpha) ->
            val color = glow.copy(alpha = alpha)
            arc(Brush.linearGradient(listOf(color, color)), sweep, width)
        }
        arc(
            Brush.linearGradient(
                listOf(Color(tone.start), Color(tone.end)),
                start = Offset(0f, size.height),
                end = Offset(size.width, 0f),
            ),
            sweep, 34f,
        )
    }
    limits.forEach {
        val angle = angleOf(it.kmh.toFloat())
        val direction = Offset(cos(angle), sin(angle))
        drawLine(
            Color.White,
            center + direction * (RADIUS - 30).dp.toPx(),
            center + direction * (RADIUS + 30).dp.toPx(),
            strokeWidth = 6.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}

private fun angleOf(kmh: Float) = Math.toRadians((START_ANGLE + SWEEP_ANGLE * kmh / GAUGE_MAX_KMH).toDouble()).toFloat()

@Composable
private fun messageText(message: DriveMessage): String = when (message) {
    DriveMessage.Paused -> stringResource(R.string.status_paused)
    DriveMessage.NoLimit -> stringResource(R.string.status_no_limit)
    DriveMessage.SlowDown -> stringResource(R.string.status_slow_down)
    is DriveMessage.Over -> stringResource(R.string.status_over, message.kmh)
    is DriveMessage.Before ->
        if (message.kmh == 0) stringResource(R.string.status_at_limit, message.limit)
        else stringResource(R.string.status_before, message.kmh, message.limit)
}

/** Carte entière cliquable : la plus grande cible possible en conduisant. */
@Composable
private fun LimitCard(limit: SpeedLimit, alert: Boolean, onToggle: () -> Unit, modifier: Modifier) {
    val tone = HaloColors.tone(alert)
    val ink = if (limit.enabled) Ink else InkOff
    val city = limit.zone == Zone.CITY
    val name = stringResource(if (city) R.string.city else R.string.road)
    val description = stringResource(R.string.limit_description, name, limit.kmh)
    Column(
        modifier
            .size(268.dp, 392.dp)
            .haloPanel(
                fill = if (limit.enabled) Color(tone.fill) else PanelFill,
                edge = Color(if (limit.enabled) tone.accent else HaloColors.EDGE_OFF),
            )
            .toggleable(limit.enabled, role = Role.Switch) { onToggle() }
            .semantics { contentDescription = description }
            .padding(28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(if (city) R.drawable.ic_city else R.drawable.ic_road, 36, ink)
            Label(name, size = 28, weight = FontWeight.Medium, color = ink)
        }
        Column {
            Label(
                limit.kmh.toString(), Modifier.height(120.dp),
                size = if (limit.kmh > 99) 112 else 136, lineHeight = 120, weight = FontWeight.Light, color = ink,
            )
            Label(stringResource(R.string.kmh), color = ink)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            Label(stringResource(if (limit.enabled) R.string.limit_on else R.string.limit_off), weight = FontWeight.Medium, color = ink)
            SwitchMark(limit.enabled, Color(tone.accent))
        }
    }
}

private const val MINUTE_MS = 60_000L
private const val RADIUS = 262
private const val LABEL_RADIUS = RADIUS + 58
private const val START_ANGLE = 150f
private const val SWEEP_ANGLE = 240f
private val GLOW_LAYERS = listOf(84f to 0.05f, 68f to 0.07f, 54f to 0.10f, 42f to 0.16f)
