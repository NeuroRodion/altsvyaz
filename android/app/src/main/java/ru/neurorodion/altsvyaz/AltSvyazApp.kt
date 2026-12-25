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
        Session(this).ensureDeviceIdentity()
    }
}
