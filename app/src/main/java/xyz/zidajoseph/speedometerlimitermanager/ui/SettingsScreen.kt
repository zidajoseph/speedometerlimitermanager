package xyz.zidajoseph.speedometerlimitermanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import xyz.zidajoseph.speedometerlimitermanager.R
import xyz.zidajoseph.speedometerlimitermanager.data.Settings

@Composable
fun SettingsScreen(
    settings: Settings,
    running: Boolean,
    missingAccess: Int,
    onUpdate: (Settings.() -> Settings) -> Unit,
    onVolume: (Int) -> Unit,
    onRunning: (Boolean) -> Unit,
    onPermissions: () -> Unit,
    onBack: () -> Unit,
) = HaloScreen {
    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp, vertical = 28.dp)) {
        ScreenHeader(stringResource(R.string.settings_title), onBack)
        Spacer(Modifier.height(24.dp))
        Row(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Panel(Modifier.weight(1f)) {
                SettingRow(stringResource(R.string.settings_volume)) {
                    val name = stringResource(R.string.settings_volume)
                    SymbolButton(stringResource(R.string.decrease, name), { onVolume(settings.volume - VOLUME_STEP) }) {
                        Label("−", size = 36)
                    }
                    Label(
                        stringResource(R.string.settings_volume_value, settings.volume),
                        Modifier.width(92.dp), size = 26, weight = FontWeight.Medium, align = TextAlign.Center,
                    )
                    SymbolButton(stringResource(R.string.increase, name), { onVolume(settings.volume + VOLUME_STEP) }) {
                        Label("+", size = 36)
                    }
                }
                SwitchRow(
                    stringResource(R.string.settings_duck), settings.duckMusic,
                    { onUpdate { copy(duckMusic = it) } }, stringResource(R.string.settings_duck_note),
                )
                SettingRow(stringResource(R.string.settings_correction), stringResource(R.string.settings_correction_note)) {
                    KmhSegments(CORRECTIONS, settings.correctionKmh) { onUpdate { copy(correctionKmh = it) } }
                }
                SettingRow(stringResource(R.string.settings_margin), stringResource(R.string.settings_margin_note)) {
                    KmhSegments(MARGINS, settings.marginKmh) { onUpdate { copy(marginKmh = it) } }
                }
            }
            Panel(Modifier.weight(1f)) {
                SwitchRow(stringResource(R.string.settings_bubble), settings.bubble, { onUpdate { copy(bubble = it) } })
                SettingRow(stringResource(R.string.settings_bubble_size)) {
                    Segments(
                        listOf(
                            true to stringResource(R.string.settings_bubble_compact),
                            false to stringResource(R.string.settings_bubble_full),
                        ),
                        settings.compactBubble,
                        { onUpdate { copy(compactBubble = it) } },
                    )
                }
                SwitchRow(stringResource(R.string.settings_boot), settings.startWithCar, { onUpdate { copy(startWithCar = it) } })
                SwitchRow(stringResource(R.string.settings_monitoring), running, onRunning)
                SettingRow(
                    stringResource(R.string.settings_permissions),
                    if (missingAccess == 0) {
                        stringResource(R.string.settings_permissions_ok)
                    } else {
                        pluralStringResource(R.plurals.settings_permissions_missing, missingAccess, missingAccess)
                    },
                ) {
                    PillButton(stringResource(R.string.settings_open), onPermissions, primary = missingAccess > 0)
                }
            }
        }
    }
}

@Composable
private fun Panel(modifier: Modifier, content: @Composable ColumnScope.() -> Unit) = Column(
    modifier.haloPanel().padding(horizontal = 32.dp, vertical = 16.dp),
    content = content,
)

@Composable
private fun SettingRow(title: String, note: String? = null, modifier: Modifier = Modifier, control: @Composable () -> Unit) = Row(
    modifier.fillMaxWidth().height(106.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    Column(Modifier.weight(1f)) {
        Label(title, size = 25, weight = FontWeight.Medium)
        if (note != null) Label(note, size = 20, color = InkSoft)
    }
    control()
}

/** Toute la ligne bascule l'interrupteur. */
@Composable
private fun SwitchRow(title: String, on: Boolean, onChange: (Boolean) -> Unit, note: String? = null) =
    SettingRow(title, note, Modifier.toggleable(on, role = Role.Switch, onValueChange = onChange)) { SwitchMark(on) }

@Composable
private fun KmhSegments(values: List<Int>, selected: Int, onSelect: (Int) -> Unit) = Segments(
    values.map { it to if (it == 0) "0" else stringResource(R.string.plus_value, it) },
    selected,
    onSelect,
)

private const val VOLUME_STEP = 10
private val CORRECTIONS = listOf(0, 2, 4, 6)
private val MARGINS = listOf(0, 3, 5)
