package ru.neurorodion.altsvyaz.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JavascriptInterface
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.neurorodion.altsvyaz.call.CallAudioRouter
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.net.Config
import ru.neurorodion.altsvyaz.net.RealtimeClient
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue

private val CallBg = Color(0xFF0F172A)
private const val TAG = "AltSvyaz.CallWeb"

/**
 * АльтСвязь 2.1.0 — звонок через системный WebView и собственный сервер (/call.html).
 *
 *  • Никаких нативных WebRTC-библиотек (stream-webrtc-android удалён): крашей .so нет.
 *  • Голос и видео передаёт RTCPeerConnection + getUserMedia внутри WebView на нашу
 *    страницу /call.html, сигнализация offer/answer/ICE идёт через наш сервер.
 *  • Только аудиозвонок: скрытый WebView 1.dp (alpha 0) + тёмный экран #0F172A.
 *  • Видеорежим полностью отключён: камера не запрашивается, видеопотока нет.
 *  • Разрешение RECORD_AUDIO запрашивается до запуска, WebChromeClient
 *    автоматически выдаёт PermissionRequest страницы.
 */
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun CallScreen(
    title: String,
    roomId: String,
    peerKey: String,
    audioOnly: Boolean,
    isVideo: Boolean = !audioOnly,
    isCaller: Boolean,
    answered: Boolean,
    avatarUrl: String = "",
    repository: NetworkRepository,
    onEnd: () -> Unit,
    onDismiss: () -> Unit = onEnd,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Только аудиорежим: камера не запрашивается никогда, видеопоток в WebView не идёт.
    val requiredPermissions = remember { arrayOf(Manifest.permission.RECORD_AUDIO) }
    fun hasAllPermissions(): Boolean = requiredPermissions.all {
        ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
    }
    var permissionsGranted by remember { mutableStateOf(hasAllPermissions()) }
    var permissionDenied by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = requiredPermissions.all { perm ->
            result[perm] == true ||
                ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        }
        permissionsGranted = granted
        permissionDenied = !granted
    }
    LaunchedEffect(Unit) {
        if (!permissionsGranted) {
            try {
                permissionLauncher.launch(requiredPermissions)
            } catch (_: Throwable) {
                permissionDenied = true
            }
        }
    }

    var micOn by remember { mutableStateOf(true) }
    var speakerOn by remember(roomId) { mutableStateOf(false) }
    var seconds by remember { mutableStateOf(0) }
    var connected by remember { mutableStateOf(false) }
    var callError by remember(roomId) { mutableStateOf<String?>(null) }
    var webView by remember(roomId) { mutableStateOf<WebView?>(null) }
    // Итог звонка от собеседника: "rejected" → «Звонок отклонён», "ended" → «Звонок завершён».
    var remoteEnded by remember(roomId) { mutableStateOf<String?>(null) }

    val audioRouter = remember(roomId) { CallAudioRouter(context) }

    // Со старта аудиозвонка — обычный разговорный динамик у уха.
    LaunchedEffect(roomId) {
        speakerOn = false
        try { audioRouter.startVoiceCall() } catch (_: Throwable) { }
    }

    // Chromium WebView на Android 12+ сам назначает аудиомаршрут (часто на громкую),
    // поэтому пока экран звонка открыт — удерживаем выбранный пользователем режим:
    // «ухо» по умолчанию или «громкая связь» после нажатия кнопки.
    LaunchedEffect(roomId, speakerOn) {
        while (true) {
            try { audioRouter.enforceRouting() } catch (_: Throwable) { }
            delay(500)
        }
    }

    // Надёжный дозвон: пока звонящий ждёт ответа, повторяем POST /api/calls/invite
    // каждые 2 секунды (обновляет TTL 35 с на сервере и WS-событие у получателя,
    // если первый запрос потерялся при плохой сети). Останавливается при ответе/сбросе.
    // Медиа-соединение (connected) тоже считается ответом — даже если WS-событие
    // call_answer потерялось, звонок не зависает на «Вызов...».
    val callActive = answered || connected
    LaunchedEffect(roomId, isCaller, callActive, peerKey) {
        if (!isCaller || callActive) return@LaunchedEffect
        while (!answered && !connected && remoteEnded == null && callError == null) {
            try {
                repository.callInvite(
                    peer = peerKey,
                    room = roomId,
                    audioOnly = true,
                    peerKey = peerKey,
                    roomId = roomId,
                    callType = "audio",
                )
            } catch (_: Throwable) { }
            delay(2000)
        }
    }

    // Гудки ожидания у звонящего (аудио и видео), пока идёт «Вызов...».
    // Отменяются мгновенно при ответе, ошибке, отклонении или сбросе.
    LaunchedEffect(roomId, isCaller, callActive, callError, remoteEnded) {
        if (!isCaller || callActive || callError != null || remoteEnded != null) return@LaunchedEffect
        var tone: ToneGenerator? = null
        try {
            tone = ToneGenerator(AudioManager.STREAM_VOICE_CALL, 85)
            while (true) {
                try { tone.startTone(ToneGenerator.TONE_SUP_RINGTONE, 1200) } catch (_: Throwable) { }
                delay(3000)
            }
        } catch (_: Throwable) {
        } finally {
            try { tone?.stopTone() } catch (_: Throwable) { }
            try { tone?.release() } catch (_: Throwable) { }
        }
    }

    // Слушаем отказ/завершение от собеседника по WebSocket + резервный опрос статуса комнаты (1 с).
    LaunchedEffect(roomId) {
        try {
            RealtimeClient.events.collect { ev ->
                val evRoom = ev.json.optString("room", "")
                if (evRoom.isNotBlank() && evRoom != roomId) return@collect
                when (ev.type) {
                    "call_rejected", "call_reject", "call_declined" -> {
                        if (remoteEnded == null) remoteEnded = "rejected"
                    }
                    "call_ended", "call_end" -> {
                        if (remoteEnded == null && answered) remoteEnded = "ended"
                        else if (remoteEnded == null && isCaller) remoteEnded = "ended"
                    }
                }
            }
        } catch (_: Throwable) { }
    }
    LaunchedEffect(roomId) {
        while (remoteEnded == null) {
            delay(1000)
            if (remoteEnded != null) break
            val status = withContext(Dispatchers.IO) {
                try {
                    val url = URL("${Config.API_BASE}/api/calls/status?room=" + URLEncoder.encode(roomId, "UTF-8"))
                    val conn = url.openConnection() as HttpURLConnection
                    conn.connectTimeout = 1500
                    conn.readTimeout = 1500
                    try {
                        val body = conn.inputStream.bufferedReader().use { it.readText() }
                        val obj = JSONObject(body)
                        obj.optString("status", "") to obj.optString("reason", "")
                    } finally {
                        conn.disconnect()
                    }
                } catch (_: Throwable) { "" to "" }
            }
            val st = status.first
            val reason = status.second
            if (st == "ended" || st == "rejected") {
                remoteEnded = if (reason == "rejected" || st == "rejected") "rejected" else "ended"
            }
        }
    }
    LaunchedEffect(remoteEnded) {
        if (remoteEnded != null) {
            delay(1000)
            onDismiss()
        }
    }

    DisposableEffect(roomId) {
        onDispose {
            try { audioRouter.release() } catch (_: Throwable) { }
            try {
                webView?.let { wv ->
                    wv.stopLoading()
                    wv.loadUrl("about:blank")
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.destroy()
                }
            } catch (_: Throwable) { }
            webView = null
        }
    }

    // Живой таймер разговора стартует строго после ответа собеседника (или при принятии).
    LaunchedEffect(callActive, roomId) {
        if (!callActive) {
            seconds = 0
            return@LaunchedEffect
        }
        seconds = 0
        while (true) {
            delay(1000)
            seconds++
        }
    }

    // Создаём WebView строго после получения разрешений и грузим нашу /call.html.
    LaunchedEffect(roomId, permissionsGranted) {
        if (!permissionsGranted || webView != null) return@LaunchedEffect
        try {
            val mainHandler = Handler(Looper.getMainLooper())
            val url = repository.callPageUrl(
                room = roomId,
                peer = peerKey,
                audioOnly = true,
                isCaller = isCaller,
            )
            val wv = WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(0xFF000000.toInt())
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    cacheMode = WebSettings.LOAD_NO_CACHE
                }
                webChromeClient = object : WebChromeClient() {
                    override fun onPermissionRequest(request: PermissionRequest?) {
                        if (request == null) return
                        try {
                            if (permissionsGranted) request.grant(request.resources)
                            else request.deny()
                        } catch (_: Throwable) { }
                    }

                    override fun onConsoleMessage(message: ConsoleMessage?): Boolean {
                        if (message != null) {
                            Log.d(TAG, "${message.message()} @${message.lineNumber()}")
                        }
                        return true
                    }
                }
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        view: WebView?,
                        request: WebResourceRequest?,
                    ): Boolean {
                        val target = request?.url ?: return false
                        val expectedHost = try {
                            Uri.parse(Config.API_BASE).host
                        } catch (_: Throwable) {
                            null
                        }
                        return expectedHost != null && target.host != expectedHost
                    }

                    override fun onReceivedError(
                        view: WebView?,
                        request: WebResourceRequest?,
                        error: WebResourceError?,
                    ) {
                        if (request?.isForMainFrame == true) {
                            mainHandler.post {
                                callError = "Не удалось подключиться к серверу звонка"
                            }
                        }
                    }
                }
                addJavascriptInterface(object {
                    @JavascriptInterface
                    fun onConnected() {
                        mainHandler.post {
                            connected = true
                            // WebRTC стартовал и мог перебить маршрут — сразу возвращаем
                            // выбранный режим (ухо или громкая связь).
                            try { audioRouter.enforceRouting() } catch (_: Throwable) { }
                        }
                    }

                    @JavascriptInterface
                    fun onRemoteVideo(on: Boolean) {
                        // Видеорежим отключён: событие игнорируем.
                    }

                    @JavascriptInterface
                    fun onFailed(reason: String?) {
                        mainHandler.post {
                            callError = reason?.takeIf { it.isNotBlank() } ?: "Ошибка звонка"
                        }
                    }
                }, "AltSvyazBridge")
                loadUrl(url)
            }
            webView = wv
        } catch (t: Throwable) {
            Log.e(TAG, "WebView init failed", t)
            callError = "Не удалось запустить звонок: ${t.message ?: "ошибка устройства"}"
        }
    }

    BackHandler(enabled = true) { onEnd() }

    val bmp = remember(avatarUrl) { decodeBase64Image(avatarUrl) }

    val statusText = when {
        remoteEnded == "rejected" -> "Звонок отклонён"
        remoteEnded == "ended" -> "Звонок завершён"
        !permissionsGranted ->
            if (permissionDenied) "Нужно разрешение на микрофон"
            else "Запрос разрешений…"
        callError != null -> "Звонок недоступен"
        webView == null -> "Подготовка…"
        !callActive -> "Вызов..."
        else -> formatCallDuration(seconds)
    }

    fun runJs(script: String) {
        try { webView?.evaluateJavascript(script, null) } catch (_: Throwable) { }
    }

    Surface(modifier = Modifier.fillMaxSize(), color = CallBg) {
        Box(modifier = Modifier.fillMaxSize()) {
            // ===== WebView: только аудио — скрытый 1.dp, без видеопотока =====
            val wv = webView
            if (wv != null) {
                AndroidView(
                    modifier = Modifier.size(1.dp).alpha(0.02f),
                    factory = {
                        try { (wv.parent as? ViewGroup)?.removeView(wv) } catch (_: Throwable) { }
                        wv
                    },
                )
            }

            // ===== АУДИОЗВОНОК: чистый тёмный экран #0F172A + крупная аватарка =====
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(150.dp)
                        .clip(CircleShape)
                        .background(RoyalBlue.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center,
                ) {
                    AvatarCircle(
                        seed = title.ifBlank { "АльтСвязь" },
                        size = 140,
                        bitmap = bmp,
                        modifier = Modifier.size(140.dp),
                    )
                }
            }

            // Затемняющий градиент сверху и снизу для читаемости интерфейса.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xB30F172A), Color(0x000F172A),
                                Color(0x000F172A), Color(0xCC0F172A),
                            ),
                        ),
                    ),
            )

            // ===== Верх: тип звонка, имя, честный статус / таймер =====
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(top = 22.dp, start = 24.dp, end = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Аудиозвонок",
                    color = Color(0xFFB8C4D9),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.4.sp,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    title.ifBlank { "АльтСвязь" },
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    maxLines = 1,
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (answered && webView != null && callError == null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(if (connected) OnlineGreen else RoyalBlue, CircleShape),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        statusText,
                        color = if (callError != null || permissionDenied) Color(0xFFFDBA74) else Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                }
                if (callError != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Проверьте доступ к микрофону и попробуйте ещё раз",
                        color = Color(0xFFB8C4D9),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // ===== Низ: кнопки управления звонком =====
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(bottom = 34.dp, start = 20.dp, end = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CallControlButton(
                        icon = if (micOn) Icons.Rounded.Mic else Icons.Rounded.MicOff,
                        label = "Микрофон",
                        active = micOn,
                        onClick = {
                            micOn = !micOn
                            runJs("window.AltSvyazCall&&window.AltSvyazCall.setMic(${if (micOn) "true" else "false"})")
                        },
                    )
                    CallControlButton(
                        icon = if (speakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeDown,
                        label = "Громкая связь",
                        active = speakerOn,
                        onClick = {
                            val next = !speakerOn
                            speakerOn = next
                            try { audioRouter.setSpeakerOn(next) } catch (_: Throwable) { }
                        },
                    )
                }
                Spacer(Modifier.height(26.dp))
                // Красная кнопка завершения вызова
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                        .clickableNoRipple { onEnd() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.CallEnd,
                        contentDescription = "Завершить звонок",
                        tint = Color.White,
                        modifier = Modifier.size(32.dp),
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Завершить",
                    color = Color(0xFFFCA5A5),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .clip(CircleShape)
                .background(if (active) Color.White.copy(alpha = 0.22f) else Color(0xFF1F2937).copy(alpha = 0.82f))
                .clickableNoRipple { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            label,
            color = Color.White.copy(alpha = 0.9f),
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

private fun Modifier.clickableNoRipple(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

private fun formatCallDuration(totalSeconds: Int): String {
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}
