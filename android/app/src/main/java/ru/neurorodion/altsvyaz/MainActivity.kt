package ru.neurorodion.altsvyaz

import kotlinx.coroutines.launch
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.MainApp
import ru.neurorodion.altsvyaz.ui.theme.AltSvyazTheme
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Фирменный синий фон окна до отрисовки Compose — без белого мигания перед сплэшем.
        window.setBackgroundDrawable(
            android.graphics.drawable.ColorDrawable(android.graphics.Color.parseColor("#1A6DFF"))
        )
        enableEdgeToEdge()
        val session = Session(this).also { it.ensureDeviceIdentity() }
        // Запрет скриншотов в чатах (FLAG_SECURE), если включено в Настройках.
        if (session.flagSecure) {
            try {
                window.addFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
            } catch (_: Exception) { }
        }
        AltThemeState.mode = session.themeMode
        AltThemeState.dark = session.darkTheme
        AltThemeState.fontScale = session.fontScale
        setContent {
            val mode = AltThemeState.mode
            val scale = AltThemeState.fontScale
            AltSvyazTheme(themeMode = mode, fontScale = scale) {
                MainApp()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        try {
            kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                ru.neurorodion.altsvyaz.data.Session(this@MainActivity).also { it.ensureDeviceIdentity() }.let {
                    ru.neurorodion.altsvyaz.data.NetworkRepository(it).offline()
                }
            }
        } catch (_: Exception) { }
    }
}
