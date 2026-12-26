package ru.neurorodion.altsvyaz

import android.app.Application
import ru.neurorodion.altsvyaz.data.Session

class AltSvyazApp : Application() {
    companion object {
        lateinit var instance: AltSvyazApp
            private set
        fun appContext(): AltSvyazApp = instance
        fun context(): AltSvyazApp = instance
        fun session(): Session = Session(instance).also { it.ensureDeviceIdentity() }
    }

    override fun onCreate() {
        super.onCreate()
        instance = this
        try { Session(this).ensureDeviceIdentity() } catch (_: Exception) { }
        try { ru.neurorodion.altsvyaz.data.PrefsManager.init(this) } catch (_: Exception) { }
        // При обновлении с версии с ForegroundService сразу убираем старую
        // несвайпываемую плашку и её канал, затем поднимаем лёгкий опрос.
        try { ru.neurorodion.altsvyaz.push.AltSvyazPushService.ensureChannels(this) } catch (_: Exception) { }
        try { ru.neurorodion.altsvyaz.push.AltSvyazPushService.ensureRunning(this) } catch (_: Exception) { }
    }
}
