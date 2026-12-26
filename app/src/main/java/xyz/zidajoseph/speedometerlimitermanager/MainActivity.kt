package xyz.zidajoseph.speedometerlimitermanager

import android.Manifest.permission
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import xyz.zidajoseph.speedometerlimitermanager.alert.AlertPlayer
import xyz.zidajoseph.speedometerlimitermanager.service.Access
import xyz.zidajoseph.speedometerlimitermanager.service.SpeedService
import xyz.zidajoseph.speedometerlimitermanager.ui.DriveActions
import xyz.zidajoseph.speedometerlimitermanager.ui.DriveScreen
import xyz.zidajoseph.speedometerlimitermanager.ui.LimitsScreen
import xyz.zidajoseph.speedometerlimitermanager.ui.PermissionsScreen
import xyz.zidajoseph.speedometerlimitermanager.ui.SettingsScreen

private enum class Screen { DRIVE, LIMITS, SETTINGS, PERMISSIONS }

class MainActivity : ComponentActivity() {

    private val previewPlayer = lazy { AlertPlayer(this) }
    private var missingAccess by mutableStateOf(emptyList<Access>())

    /** Accès dont on attend la réponse, et moment de la demande. */
    private var asked: Access? = null
    private var askedAt = 0L

    private val permissionRequest =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
            refreshAccess()
            // Après plusieurs refus, Android répond aussitôt sans rien afficher : il reste la page de l'app.
            val unseen = SystemClock.elapsedRealtime() - askedAt < UNSEEN_MS
            if (unseen && asked in missingAccess) openAppDetails()
            asked = null
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        refreshAccess()
        // Ouvrir l'app, c'est vouloir surveiller sa vitesse.
        if (savedInstanceState == null && app.settings.value.onboarded) SpeedService.start(this)
        setContent { Content() }
    }

    override fun onStart() {
        super.onStart()
        app.screenVisible.value = true
    }

    override fun onResume() {
        super.onResume()
        refreshAccess()
    }

    override fun onStop() {
        app.screenVisible.value = false
        super.onStop()
    }

    override fun onDestroy() {
        if (previewPlayer.isInitialized()) previewPlayer.value.release()
        super.onDestroy()
    }

    @Composable
    private fun Content() {
        val settings by app.settings.settings.collectAsStateWithLifecycle()
        val drive by app.drive.collectAsStateWithLifecycle()
        var screen by rememberSaveable { mutableStateOf(Screen.DRIVE) }
        val shown = if (settings.onboarded && Access.LOCATION !in missingAccess) screen else Screen.PERMISSIONS

        BackHandler(enabled = shown != Screen.DRIVE && settings.onboarded) { screen = Screen.DRIVE }
        when (shown) {
            Screen.DRIVE -> DriveScreen(
                drive, settings,
                DriveActions(
                    toggle = { zone -> app.settings.update { toggled(zone) } },
                    start = { SpeedService.start(this) },
                    enableGps = { open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) },
                    bubble = ::showBubble,
                    limits = { screen = Screen.LIMITS },
                    settings = { screen = Screen.SETTINGS },
                ),
            )
            Screen.LIMITS -> LimitsScreen(
                settings,
                onChange = { zone, kmh -> app.settings.update { withKmh(zone, kmh) } },
                onListen = { previewPlayer.value.preview(it, settings.volume) },
                onBack = { screen = Screen.DRIVE },
            )
            Screen.SETTINGS -> SettingsScreen(
                settings,
                running = drive.running,
                missingAccess = missingAccess.size,
                onUpdate = app.settings::update,
                onVolume = { volume ->
                    app.settings.update { copy(volume = volume.coerceIn(0, 100)) }
                    previewPlayer.value.preview(settings.city.zone, app.settings.value.volume)
                },
                onRunning = { if (it) SpeedService.start(this) else SpeedService.stop(this) },
                onPermissions = { screen = Screen.PERMISSIONS },
                onBack = { screen = Screen.DRIVE },
            )
            Screen.PERMISSIONS -> PermissionsScreen(
                missingAccess,
                onGrant = ::request,
                onContinue = {
                    app.settings.update { copy(onboarded = true) }
                    SpeedService.start(this)
                    screen = Screen.DRIVE
                },
            )
        }
    }

    /** Active la bulle et laisse la place à l'app précédente. */
    private fun showBubble() {
        if (!Access.OVERLAY.isGranted(this)) {
            request(Access.OVERLAY)
            return
        }
        app.settings.update { copy(bubble = true) }
        moveTaskToBack(true)
    }

    private fun refreshAccess() {
        missingAccess = Access.missing(this)
    }

    @SuppressLint("BatteryLife", "InlinedApi") // Usage prévu : surveillance continue demandée par l'utilisateur.
    private fun request(access: Access) {
        asked = access
        askedAt = SystemClock.elapsedRealtime()
        val packageUri = Uri.fromParts("package", packageName, null)
        when (access) {
            Access.LOCATION -> permissionRequest.launch(
                arrayOf(permission.ACCESS_FINE_LOCATION, permission.ACCESS_COARSE_LOCATION),
            )
            Access.BACKGROUND_LOCATION -> permissionRequest.launch(arrayOf(permission.ACCESS_BACKGROUND_LOCATION))
            Access.NOTIFICATIONS -> permissionRequest.launch(arrayOf(permission.POST_NOTIFICATIONS))
            Access.OVERLAY -> open(
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri),
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION),
            )
            Access.BATTERY -> open(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, packageUri),
                Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS),
            )
        }
    }

    private fun openAppDetails() =
        open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

    /** Ouvre la première page que l'appareil possède : les autoradios en suppriment souvent. */
    private fun open(vararg intents: Intent) {
        for (intent in intents) {
            try {
                startActivity(intent)
                return
            } catch (_: ActivityNotFoundException) {
                continue
            } catch (_: SecurityException) {
                continue
            }
        }
        Toast.makeText(this, R.string.permission_unavailable, Toast.LENGTH_LONG).show()
    }

    private companion object {
        const val UNSEEN_MS = 400L
    }
}
