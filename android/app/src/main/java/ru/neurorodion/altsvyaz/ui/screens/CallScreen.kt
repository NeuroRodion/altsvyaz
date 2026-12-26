package ru.neurorodion.altsvyaz.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.view.View
import android.view.ViewGroup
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.webrtc.SurfaceViewRenderer
import ru.neurorodion.altsvyaz.call.CallSignalBus
import ru.neurorodion.altsvyaz.call.WebRtcManager
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue

private val CallBg = Color(0xFF0F172A)

/**
 * АльтСвязь 2.0.9 — собственный нативный P2P WebRTC-звонок (без Jitsi и WebView).
 *
 *  • Сначала запрашиваются системные разрешения RECORD_AUDIO (+ CAMERA для видео)
 *    через ActivityResultContracts.RequestMultiplePermissions(); WebRTC запускается
 *    ТОЛЬКО после их получения.
 *  • Вся аппаратная инициализация WebRTC (PeerConnectionFactory, EglBase, AudioSource,
 *    VideoCapturer, SurfaceViewRenderer) обёрнута в try/catch(Throwable): любая ошибка
 *    устройства не роняет приложение, а показывает аккуратный статус на экране звонка.
 *  • Сигнализация offer / answer / ICE идёт через наш сервер (REST + WebSocket).
 */
@Composable
fun CallScreen(
    title: String,
    roomId: String,
    peerKey: String,
    audioOnly: Boolean,
    isCaller: Boolean,
    answered: Boolean,
    avatarUrl: String = "",
    repository: NetworkRepository,
    onEnd: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val requiredPermissions = remember(audioOnly) {
        if (audioOnly) arrayOf(Manifest.permission.RECORD_AUDIO)
        else arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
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
            try { permissionLauncher.launch(requiredPermissions) } catch (_: Throwable) {
                permissionDenied = true
            }
        }
    }

    var micOn by remember { mutableStateOf(true) }
    var speakerOn by remember { mutableStateOf(false) }
    var cameraOn by remember { mutableStateOf(!audioOnly) }
    var seconds by remember { mutableStateOf(0) }
    var connected by remember { mutableStateOf(false) }
    var remoteVideo by remember { mutableStateOf(false) }

    var manager by remember(roomId) { mutableStateOf<WebRtcManager?>(null) }
    var callError by remember(roomId) { mutableStateOf<String?>(null) }

    // Запускаем WebRTC строго после получения разрешений и в try/catch(Throwable).
    LaunchedEffect(roomId, permissionsGranted) {
        if (!permissionsGranted || manager != null) return@LaunchedEffect
        try {
            val created = WebRtcManager(
                context = context,
                audioOnly = audioOnly,
                isCaller = isCaller,
                onSignal = { type, sdp, candidate, sdpMid, sdpMLineIndex ->
                    scope.launch {
                        try {
                            if (type == "ice") {
                                repository.callSignal(
                                    peer = peerKey,
                                    room = roomId,
                                    type = "ice",
                                    candidate = candidate,
                                    sdpMid = sdpMid,
                                    sdpMLineIndex = sdpMLineIndex,
                                )
                            } else {
                                repository.callSignal(
                                    peer = peerKey,
                                    room = roomId,
                                    type = type,
                                    sdp = sdp,
                                )
                            }
                        } catch (_: Throwable) { }
                    }
                },
                onRemoteVideoAvailable = { available -> remoteVideo = available },
                onConnected = { connected = true },
                onFailed = { },
            )
            val initErr = created.initError
            if (initErr != null) {
                callError = "Не удалось запустить звонок: $initErr"
                try { created.release() } catch (_: Throwable) { }
            } else {
                manager = created
            }
        } catch (t: Throwable) {
            callError = "Не удалось запустить звонок: ${t.message ?: "ошибка устройства"}"
        }
    }

    DisposableEffect(roomId, manager) {
        onDispose {
            try { manager?.release() } catch (_: Throwable) { }
        }
    }

    val seenSignalIds = remember(roomId) { mutableSetOf<Long>() }
    var lastSignalId by remember(roomId) { mutableStateOf(0L) }

    // Живой таймер разговора стартует строго после ответа собеседника (или при принятии).
    LaunchedEffect(answered, roomId) {
        if (!answered) {
            seconds = 0
            return@LaunchedEffect
        }
        seconds = 0
        while (true) {
            delay(1000)
            seconds++
        }
    }

    // Приём WebRTC-сигналов: мгновенно по WebSocket + резервный опрос очереди сервера.
    LaunchedEffect(roomId, answered, manager) {
        val mgr = manager ?: return@LaunchedEffect
        fun process(type: String, json: JSONObject) {
            val sigRoom = json.optString("room", "")
            if (sigRoom.isNotEmpty() && sigRoom != roomId) return
            val id = json.optLong("id", 0L)
            if (id > 0L) {
                if (!seenSignalIds.add(id)) return
                if (id > lastSignalId) lastSignalId = id
            }
            try {
                when (type) {
                    "webrtc_offer" -> if (!isCaller) mgr.handleOffer(json.optString("sdp", ""))
                    "webrtc_answer" -> if (isCaller) mgr.handleAnswer(json.optString("sdp", ""))
                    "webrtc_ice" -> {
                        val candRaw = json.opt("candidate")
                        val candSdp = when (candRaw) {
                            is JSONObject -> candRaw.optString("candidate", "")
                            is String -> candRaw
                            else -> candRaw?.toString() ?: ""
                        }
                        mgr.handleIce(
                            candSdp,
                            json.optString("sdpMid", ""),
                            json.optInt("sdpMLineIndex", 0),
                        )
                    }
                }
            } catch (_: Throwable) { }
        }

        val collector = launch {
            try {
                CallSignalBus.signals.collect { sig ->
                    process(sig.type, sig.json)
                }
            } catch (_: Throwable) { }
        }

        while (true) {
            try {
                val arr = repository.callSignals(lastSignalId)
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val sig = arr.optJSONObject(i) ?: continue
                        process(sig.optString("type", ""), sig)
                    }
                }
            } catch (_: Throwable) { }
            delay(1200)
        }
        collector.cancel()
    }

    BackHandler(enabled = true) { onEnd() }

    val bmp = remember(avatarUrl) { decodeBase64Image(avatarUrl) }

    val statusText = when {
        !permissionsGranted ->
            if (permissionDenied) {
                if (audioOnly) "Нужно разрешение на микрофон" else "Нужно разрешение на микрофон и камеру"
            } else "Запрос разрешений…"
        callError != null -> "Звонок недоступен"
        manager == null -> "Подготовка…"
        !answered -> "Вызов..."
        else -> formatCallDuration(seconds)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = CallBg) {
        Box(modifier = Modifier.fillMaxSize()) {
            // ===== ВИДЕОЗВОНОК: полноэкранное нативное видео собеседника =====
            if (!audioOnly) {
                val mgr = manager
                if (mgr != null) {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { ctx ->
                            try {
                                SurfaceViewRenderer(ctx).apply {
                                    layoutParams = ViewGroup.LayoutParams(
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                        ViewGroup.LayoutParams.MATCH_PARENT,
                                    )
                                    mgr.attachRemoteRenderer(this)
                                }
                            } catch (t: Throwable) {
                                callError = "Не удалось запустить видео: ${t.message ?: "ошибка устройства"}"
                                View(ctx)
                            }
                        },
                    )
                }

                // Пока видео собеседника ещё не пришло — показываем аватарку и имя.
                if (!remoteVideo) {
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

                // Маленькое превью своей камеры в правом верхнем углу.
                if (cameraOn && mgr != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 14.dp, end = 14.dp)
                            .size(width = 108.dp, height = 158.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF1E293B)),
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                try {
                                    SurfaceViewRenderer(ctx).apply {
                                        layoutParams = ViewGroup.LayoutParams(
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                            ViewGroup.LayoutParams.MATCH_PARENT,
                                        )
                                        mgr.attachLocalRenderer(this)
                                    }
                                } catch (t: Throwable) {
                                    View(ctx)
                                }
                            },
                        )
                    }
                }
            } else {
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
            }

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
                    if (answered && manager != null && callError == null) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(OnlineGreen, CircleShape),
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
                            try { manager?.setMicEnabled(micOn) } catch (_: Throwable) { }
                        },
                    )
                    CallControlButton(
                        icon = if (speakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeDown,
                        label = "Громкая связь",
                        active = speakerOn,
                        onClick = {
                            speakerOn = !speakerOn
                            try { manager?.setSpeakerOn(speakerOn) } catch (_: Throwable) { }
                        },
                    )
                    if (!audioOnly) {
                        CallControlButton(
                            icon = Icons.Rounded.Cameraswitch,
                            label = "Камера",
                            active = true,
                            onClick = {
                                try { manager?.switchCamera() } catch (_: Throwable) { }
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
