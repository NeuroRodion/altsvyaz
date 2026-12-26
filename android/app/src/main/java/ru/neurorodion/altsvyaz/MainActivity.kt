package ru.neurorodion.altsvyaz

import kotlinx.coroutines.launch
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.data.StartupRecovery
import ru.neurorodion.altsvyaz.push.AltSvyazPushService
import ru.neurorodion.altsvyaz.push.PushRuntime
import ru.neurorodion.altsvyaz.ui.MainApp
import ru.neurorodion.altsvyaz.ui.components.StartupErrorScreen
import ru.neurorodion.altsvyaz.ui.theme.AltSvyazTheme
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Обработка push-интента до отрисовки не должна ломать запуск.
        try { handlePushIntent(intent) } catch (_: Throwable) { }
        // Фирменный синий фон окна до отрисовки Compose — без белого мигания перед сплэшем.
        try {
            window.setBackgroundDrawable(
                android.graphics.drawable.ColorDrawable(android.graphics.Color.parseColor("#1A6DFF"))
            )
        } catch (_: Throwable) { }
        try { enableEdgeToEdge() } catch (_: Throwable) { }
        // Чтение темы и сессии — в безопасном блоке: повреждённые старые
        // SharedPreferences не должны блокировать первый кадр Compose.
        try {
            val session = Session(this).also { it.ensureDeviceIdentity() }
            val mode = session.themeMode.takeIf { it.isNotBlank() } ?: "royal"
            val scale = session.fontScale.takeIf { it in 0.7f..2.0f } ?: 1f
            AltThemeState.mode = mode
            AltThemeState.dark = session.darkTheme
            AltThemeState.fontScale = scale
        } catch (_: Throwable) {
            AltThemeState.mode = "royal"
            AltThemeState.dark = false
            AltThemeState.fontScale = 1f
        }
        // Скриншоты и запись экрана работают свободно: FLAG_SECURE не устанавливается.
        try {
            window.clearFlags(android.view.WindowManager.LayoutParams.FLAG_SECURE)
        } catch (_: Throwable) { }
        // setContent рисует корневой экран сразу: никаких сетевых запросов и
        // ожиданий heartbeat на главном потоке — только локальные чтения выше.
        setContent {
            val context = LocalContext.current
            // Ошибка запуска из прошлого падения (перехвачено обработчиком) —
            // показываем понятный экран восстановления вместо белого экрана.
            val startupCrash = remember {
                try { StartupRecovery.lastCrash(context) } catch (_: Throwable) { null }
            }
            var watchdogError by remember { mutableStateOf<String?>(null) }

            // Сторожевой таймер на фоновом потоке: если первый кадр не отрисовался
            // за 8 секунд — показываем экран восстановления, а не пустой экран.
            LaunchedEffect(Unit) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    try { kotlinx.coroutines.delay(8000) } catch (_: Throwable) { }
                    if (!StartupRecovery.firstFrameDrawn) {
                        try {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                watchdogError = "Экран запуска не отрисовался вовремя"
                            }
                        } catch (_: Throwable) { }
                    }
                }
            }

            fun restartApp(clearCache: Boolean) {
                try { if (clearCache) StartupRecovery.resetLocalStorage(context) } catch (_: Throwable) { }
                try { StartupRecovery.clearCrash(context) } catch (_: Throwable) { }
                try {
                    val i = Intent(context, MainActivity::class.java).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    }
                    context.startActivity(i)
                    (context as? android.app.Activity)?.finish()
                } catch (_: Throwable) { }
            }

            val fatal = startupCrash ?: watchdogError
            if (fatal != null) {
                StartupErrorScreen(
                    details = fatal,
                    onRestart = { restartApp(clearCache = false) },
                    onResetCache = { restartApp(clearCache = true) },
                )
            } else {
                val mode = AltThemeState.mode
                val scale = AltThemeState.fontScale
                AltSvyazTheme(themeMode = mode, fontScale = scale) {
                    // Основной интерфейс стартует сразу под фирменным экраном запуска:
                    // 450 мс логотипа «АльтСвязь» и плавный уход без белого экрана.
                    Box(modifier = Modifier.fillMaxSize()) {
                        MainApp()
                        ru.neurorodion.altsvyaz.ui.AltSvyazSplashHost()
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        try { handlePushIntent(intent) } catch (_: Throwable) { }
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
        } catch (_: Throwable) { }
    }
}
