package ru.neurorodion.altsvyaz

import android.app.Application
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.data.StartupRecovery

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
        // Защита запуска: сначала фиксируем старт и перехватываем ошибки,
        // затем лечим повреждённые SharedPreferences ДО первого чтения.
        try { StartupRecovery.beginProcessStart() } catch (_: Throwable) { }
        try { StartupRecovery.installCrashHandler(this) } catch (_: Throwable) { }
        try { StartupRecovery.sanitizeSharedPreferences(this) } catch (_: Throwable) { }
        try { Session(this).ensureDeviceIdentity() } catch (_: Throwable) { }
        try { ru.neurorodion.altsvyaz.data.PrefsManager.init(this) } catch (_: Throwable) { }
        // При обновлении с версии с ForegroundService сразу убираем старую
        // несвайпываемую плашку и её канал, затем поднимаем лёгкий опрос.
        try { ru.neurorodion.altsvyaz.push.AltSvyazPushService.ensureChannels(this) } catch (_: Throwable) { }
        // Планирование опроса — в фоне, чтобы инициализация WorkManager/AlarmManager
        // никогда не задерживала первый кадр интерфейса.
        try {
            Thread {
                try { ru.neurorodion.altsvyaz.push.AltSvyazPushService.ensureRunning(this) } catch (_: Throwable) { }
            }.start()
        } catch (_: Throwable) { }
    }
}
