package ru.neurorodion.altsvyaz

import kotlinx.coroutines.launch
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.push.AltSvyazPushService
import ru.neurorodion.altsvyaz.push.PushRuntime
import ru.neurorodion.altsvyaz.ui.MainApp
import ru.neurorodion.altsvyaz.ui.theme.AltSvyazTheme
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Обработка push-интента до отрисовки не должна ломать запуск.
        try { handlePushIntent(intent) } catch (_: Exception) { }
        // Фирменный синий фон окна до отрисовки Compose — без белого мигания перед сплэшем.
        try {
            window.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.parseColor("#1A6DFF"))
            )
        } catch (_: Exception) { }
        try { enableEdgeToEdge() } catch (_: Exception) { }
        // Чтение темы и сессии — в безопасном блоке: повреждённые старые
        // SharedPreferences не должны блокировать первый кадр Compose.
        try {
            val session = Session(this).also { it.ensureDeviceIdentity() }
            val mode = session.themeMode.takeIf { it.isNotBlank() } ?: "royal"
            val scale = session.fontScale.takeIf { it in 0.7f..2.0f } ?: 1f
            AltThemeState.mode = mode
            AltThemeState.dark = session.darkTheme
            AltThemeState.fontScale = scale
        } catch (_: Exception) {
            AltThemeState.mode = "royal"
            AltThemeState.dark = false
            AltThemeState.fontScale = 1f
        }
        // Скриншоты и запись экрана работают свободно: FLAG_SECURE не устанавливается.
        try {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } catch (_: Exception) { }
        // setContent рисует корневой экран сразу: никаких сетевых запросов и
        // ожиданий heartbeat на главном потоке — только локальные чтения выше.
        setContent {
            val mode = AltThemeState.mode
            val scale = AltThemeState.fontScale
            AltSvyazTheme(themeMode = mode, fontScale = scale) {
                MainApp()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handlePushIntent(intent)
    }

    /** Открытие нужного экрана при нажатии на фоновое push-уведомление. */
    private fun handlePushIntent(intent: Intent?) {
        if (intent == null) return
        val code = intent.getStringExtra(AltSvyazPushService.EXTRA_OPEN_CODE).orEmpty()
        if (code.isNotEmpty()) {
            val title = intent.getStringExtra(AltSvyazPushService.EXTRA_OPEN_TITLE).orEmpty()
            PushRuntime.requestOpenChat(code, title)
            return
        }
        if (intent.getBooleanExtra(AltSvyazPushService.EXTRA_OPEN_SUPPORT, false)) {
            PushRuntime.openSupport.value = true
        }
        if (intent.getBooleanExtra(AltSvyazPushService.EXTRA_OPEN_DATING, false)) {
            PushRuntime.openDating.value = true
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
