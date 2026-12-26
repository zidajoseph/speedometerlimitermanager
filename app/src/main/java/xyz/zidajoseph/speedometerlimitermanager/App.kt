package xyz.zidajoseph.speedometerlimitermanager

import android.app.Application
import android.content.Context
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import xyz.zidajoseph.speedometerlimitermanager.data.SettingsStore
import xyz.zidajoseph.speedometerlimitermanager.service.DriveState
import xyz.zidajoseph.speedometerlimitermanager.widget.LimitsWidget
import xyz.zidajoseph.speedometerlimitermanager.widget.WidgetState

/** État partagé par le service, l'écran, la bulle et le widget, qui vivent dans le même processus. */
class App : Application() {

    val settings by lazy { SettingsStore(getSharedPreferences("settings", MODE_PRIVATE)) }

    /** Écrit seulement par le service. */
    val drive = MutableStateFlow(DriveState())

    /** L'écran de l'app est visible : la bulle s'efface. */
    val screenVisible = MutableStateFlow(false)

    override fun onCreate() {
        super.onCreate()
        MainScope().launch {
            combine(settings.settings, drive, ::WidgetState)
                .distinctUntilChanged()
                .collect { LimitsWidget.render(this@App, it) }
        }
    }
}

val Context.app: App get() = applicationContext as App
