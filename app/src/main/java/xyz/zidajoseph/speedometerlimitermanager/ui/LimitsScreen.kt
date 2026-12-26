package xyz.zidajoseph.speedometerlimitermanager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import xyz.zidajoseph.speedometerlimitermanager.R
import xyz.zidajoseph.speedometerlimitermanager.alert.SpeedLimit
import xyz.zidajoseph.speedometerlimitermanager.alert.Zone
import xyz.zidajoseph.speedometerlimitermanager.data.Settings

@Composable
fun LimitsScreen(settings: Settings, onChange: (Zone, Int) -> Unit, onListen: (Zone) -> Unit, onBack: () -> Unit) = HaloScreen {
    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 28.dp)) {
        ScreenHeader(stringResource(R.string.limits_title), onBack)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            settings.limits.forEach { limit ->
                LimitEditor(limit, { onChange(limit.zone, it) }, { onListen(limit.zone) }, Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(20.dp))
        Label(stringResource(R.string.limits_note), size = 23, color = InkSoft)
    }
}

@Composable
private fun LimitEditor(limit: SpeedLimit, onChange: (Int) -> Unit, onListen: () -> Unit, modifier: Modifier) {
    val city = limit.zone == Zone.CITY
    val name = stringResource(if (city) R.string.city else R.string.road)
    Column(
        modifier.fillMaxSize().haloPanel().padding(horizontal = 32.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (city) R.drawable.ic_city else R.drawable.ic_road, 40)
            Column(Modifier.weight(1f)) {
                Label(name, size = 30, weight = FontWeight.Medium)
                Label(
                    stringResource(if (city) R.string.limits_city_sound else R.string.limits_road_sound),
                    size = 20, color = InkSoft,
                )
            }
            PillButton(stringResource(R.string.limits_listen), onListen, icon = R.drawable.ic_play)
        }
        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            SymbolButton(stringResource(R.string.decrease, name), { onChange(limit.kmh - Settings.LIMIT_STEP) }, size = 112) {
                Label("−", size = 60, weight = FontWeight.Light)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Label(limit.kmh.toString(), size = if (limit.kmh > 99) 156 else 184, lineHeight = 168, weight = FontWeight.Light)
                Label(stringResource(R.string.kmh), size = 26, color = InkSoft)
            }
            SymbolButton(stringResource(R.string.increase, name), { onChange(limit.kmh + Settings.LIMIT_STEP) }, size = 112) {
                Label("+", size = 60, weight = FontWeight.Light)
            }
        }
        Row(Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            (if (city) CITY_PRESETS else ROAD_PRESETS).forEach { kmh ->
                val on = kmh == limit.kmh
                Box(
                    Modifier
                        .weight(1f)
                        .height(72.dp)
                        .clip(CircleShape)
                        .background(if (on) Accent else ButtonFill)
                        .selectable(on, role = Role.RadioButton) { onChange(kmh) },
                    contentAlignment = Alignment.Center,
                ) {
                    Label(kmh.toString(), size = 30, weight = FontWeight.Medium, color = if (on) OnAccent else Ink)
                }
            }
        }
    }
}

private val CITY_PRESETS = listOf(30, 40, 50, 60, 70)
private val ROAD_PRESETS = listOf(80, 90, 100, 110, 120)
