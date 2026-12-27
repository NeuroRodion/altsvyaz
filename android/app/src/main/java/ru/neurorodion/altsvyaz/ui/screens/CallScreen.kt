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
 *  • Аудиозвонок: скрытый WebView 1.dp (alpha 0) + красивый тёмный экран #0F172A.
 *  • Видеозвонок: полноэкранный WebView с видео собеседника/своим превью.
 *  • Разрешения RECORD_AUDIO/CAMERA запрашиваются до запуска, WebChromeClient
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

    val requiredPermissions = remember(audioOnly, isVideo) {
        if (isVideo) {
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        } else if (audioOnly) {
            arrayOf(Manifest.permission.RECORD_AUDIO)
        } else {
            arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
        }
    }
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
    var speakerOn by remember(roomId, isVideo) { mutableStateOf(isVideo) }
    var seconds by remember { mutableStateOf(0) }
    var connected by remember { mutableStateOf(false) }
    var remoteVideo by remember { mutableStateOf(false) }
    var callError by remember(roomId) { mutableStateOf<String?>(null) }
    var webView by remember(roomId) { mutableStateOf<WebView?>(null) }
    // Итог звонка от собеседника: "rejected" → «Звонок отклонён», "ended" → «Звонок завершён».
    var remoteEnded by remember(roomId) { mutableStateOf<String?>(null) }

    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    val audioRouter = remember(roomId) { CallAudioRouter(context) }

    // Видеозвонок: сразу включаем громкую связь, чтобы собеседник и гудки шли через динамик.
    LaunchedEffect(roomId, isVideo) {
        if (isVideo) {
            try {
                audioManager?.mode = AudioManager.MODE_IN_COMMUNICATION
                audioManager?.isSpeakerphoneOn = true
                speakerOn = true
                audioRouter.setSpeakerOn(true)
            } catch (t: Throwable) {
                t.printStackTrace()
            }
        }
    }

    // Дозвон без спама: POST /api/calls/invite один раз при старте звонка
    // и максимум один повтор через 4 секунды, если ответа всё ещё нет
    // (на случай потери первого запроса при плохой сети). Без цикла каждые 2 сек.
    // Медиа-соединение (connected) тоже считается ответом — даже если WS-событие
    // call_answer потерялось, звонок не зависает на «Вызов...».
    val callActive = answered || connected
    LaunchedEffect(roomId, isCaller, callActive, peerKey) {
        if (!isCaller || callActive) return@LaunchedEffect
        if (answered || connected || remoteEnded != null || callError != null) return@LaunchedEffect
        suspend fun sendInviteOnce() {
            try {
                repository.callInvite(
                    peer = peerKey,
                    room = roomId,
                    audioOnly = audioOnly,
                    peerKey = peerKey,
                    roomId = roomId,
                    callType = if (audioOnly) "audio" else "video",
                )
            } catch (_: Throwable) { }
        }
        sendInviteOnce()
        delay(4000)
        if (!answered && !connected && remoteEnded == null && callError == null) {
            sendInviteOnce()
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
        } catch (t: Throwable) {
            t.printStackTrace()
        } finally {
            try { tone?.stopTone() } catch (t: Throwable) { t.printStackTrace() }
            try { tone?.release() } catch (t: Throwable) { t.printStackTrace() }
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
            try { audioManager?.isSpeakerphoneOn = false } catch (_: Throwable) { }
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
                audioOnly = audioOnly,
                isCaller = isCaller,
            )
            val wv = WebView(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
                setBackgroundColor(0xFF000000.toInt())
                // Программный слой рендеринга: WebView с видео не падает на MIUI/слабых GPU.
                try {
                    setLayerType(android.view.View.LAYER_TYPE_SOFTWARE, null)
                } catch (t: Throwable) {
                    t.printStackTrace()
                }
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
                        } catch (t: Throwable) {
                            t.printStackTrace()
                        }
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
                        mainHandler.post { connected = true }
                    }

                    @JavascriptInterface
                    fun onRemoteVideo(on: Boolean) {
                        mainHandler.post { remoteVideo = on }
                    }

                    @JavascriptInterface
                    fun onFailed(reason: String?) {
                        mainHandler.post {
                            callError = reason?.takeIf { it.isNotBlank() } ?: "Ошибка звонка"
                        }
                    }
                }, "AltSvyazBridge")
                try {
                    loadUrl(url)
                } catch (t: Throwable) {
                    t.printStackTrace()
                }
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
            if (permissionDenied) {
                if (audioOnly) "Нужно разрешение на микрофон" else "Нужно разрешение на микрофон и камеру"
            } else "Запрос разрешений…"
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
            // ===== WebView: видео на весь экран, аудио — скрытый 1.dp =====
            val wv = webView
            if (wv != null) {
                AndroidView(
                    modifier = if (audioOnly) {
                        Modifier.size(1.dp).alpha(0.02f)
                    } else {
                        Modifier.fillMaxSize()
                    },
                    factory = {
                        try { (wv.parent as? ViewGroup)?.removeView(wv) } catch (_: Throwable) { }
                        wv
                    },
                )
            }

            // ===== ВИДЕОЗВОНОК: пока нет видео собеседника — аватарка и имя =====
            if (!audioOnly && !remoteVideo) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(132.dp)
                            .clip(CircleShape)
                            .background(RoyalBlue.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        AvatarCircle(
                            seed = title.ifBlank { "АльтСвязь" },
                            size = 124,
                            bitmap = bmp,
                            modifier = Modifier.size(124.dp),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        title.ifBlank { "АльтСвязь" },
                        color = Color.White.copy(alpha = 0.9f),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 18.sp,
                        maxLines = 1,
                    )
                }
            }

            // ===== АУДИОЗВОНОК: чистый тёмный экран #0F172A + крупная аватарка =====
            if (audioOnly) {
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
                    if (audioOnly) "Аудиозвонок" else "Видеозвонок",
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
                        text = "Проверьте доступ к микрофону/камере и попробуйте ещё раз",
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
                            speakerOn = !speakerOn
                            try { audioRouter.setSpeakerOn(speakerOn) } catch (_: Throwable) { }
                        },
                    )
                    if (!audioOnly) {
                        CallControlButton(
                            icon = Icons.Rounded.Cameraswitch,
                            label = "Камера",
                            active = true,
                            onClick = {
                                runJs("window.AltSvyazCall&&window.AltSvyazCall.switchCamera()")
                            },
                        )
                    }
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
