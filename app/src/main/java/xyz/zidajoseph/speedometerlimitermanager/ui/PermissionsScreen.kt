package xyz.zidajoseph.speedometerlimitermanager.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import xyz.zidajoseph.speedometerlimitermanager.R
import xyz.zidajoseph.speedometerlimitermanager.service.Access

@Composable
fun PermissionsScreen(missing: List<Access>, onGrant: (Access) -> Unit, onContinue: () -> Unit) = HaloScreen {
    val ready = Access.LOCATION !in missing
    Row(Modifier.fillMaxSize().padding(48.dp), horizontalArrangement = Arrangement.spacedBy(48.dp)) {
        Column(Modifier.width(370.dp).fillMaxHeight()) {
            Label(
                stringResource(R.string.permissions_title), Modifier.semantics { heading() },
                size = 48, lineHeight = 54, weight = FontWeight.Medium, maxLines = 4,
            )
            Spacer(Modifier.height(24.dp))
            Label(stringResource(R.string.permissions_privacy), size = 25, lineHeight = 35, color = InkSoft, maxLines = 5)
            Spacer(Modifier.weight(1f))
            // Seule la position est indispensable ; le reste peut attendre.
            if (ready) {
                PillButton(
                    stringResource(R.string.permissions_continue), onContinue, Modifier.fillMaxWidth(),
                    primary = true, height = 76,
                )
            }
        }
        Column(
            Modifier.weight(1f).fillMaxHeight().haloPanel().padding(horizontal = 32.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceEvenly,
        ) {
            Access.entries.forEach { access -> AccessRow(access, access !in missing, ready) { onGrant(access) } }
        }
    }
}

@Composable
private fun AccessRow(access: Access, granted: Boolean, locationReady: Boolean, onGrant: () -> Unit) = Row(
    Modifier.fillMaxWidth().height(108.dp),
    horizontalArrangement = Arrangement.spacedBy(24.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    val (icon, title, note) = when (access) {
        Access.LOCATION -> Triple(R.drawable.ic_pin, R.string.permission_location, R.string.permission_location_note)
        Access.BACKGROUND_LOCATION -> Triple(R.drawable.ic_car, R.string.permission_background, R.string.permission_background_note)
        Access.OVERLAY -> Triple(R.drawable.ic_bubble, R.string.permission_overlay, R.string.permission_overlay_note)
        Access.BATTERY -> Triple(R.drawable.ic_battery, R.string.permission_battery, R.string.permission_battery_note)
        Access.NOTIFICATIONS -> Triple(R.drawable.ic_bell, R.string.permission_notifications, R.string.permission_notifications_note)
    }
    Icon(icon, 44, if (granted) Accent else Ink)
    Column(Modifier.weight(1f)) {
        Label(stringResource(title), size = 26, weight = FontWeight.Medium)
        Label(stringResource(note), size = 21, color = InkSoft)
    }
    when {
        granted -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(R.drawable.ic_check, 30, Accent)
            Label(stringResource(R.string.permission_granted), size = 23, weight = FontWeight.Medium, color = Accent)
        }
        // Android refuse « Toujours autoriser » tant que la position simple n'est pas accordée.
        access == Access.BACKGROUND_LOCATION && !locationReady -> Box(Modifier.size(1.dp))
        else -> PillButton(stringResource(R.string.permission_grant), onGrant, primary = true)
    }
}
