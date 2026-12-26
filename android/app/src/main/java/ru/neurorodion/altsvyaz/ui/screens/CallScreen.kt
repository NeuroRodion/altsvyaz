package ru.neurorodion.altsvyaz.ui.screens

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioManager
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VideocamOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue

/**
 * Фирменный экран аудио-/видеозвонка АльтСвязь поверх Jitsi Meet.
 *  • Английское окно «Allow microphone» не показывается: WebChromeClient.onPermissionRequest
 *    сразу выдаёт микрофон и камеру.
 *  • Стандартная английская шторка Jitsi скрыта CSS-инъекцией.
 *  • Поверх — чистый интерфейс АльтСвязь: аватар, имя, живой таймер, кнопки
 *    «Микрофон», «Громкая связь», «Камера» и красная кнопка завершения.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CallScreen(
    title: String,
    roomId: String,
    audioOnly: Boolean,
    onClose: () -> Unit,
    avatarUrl: String = "",
) {
    val context = LocalContext.current
    val cleanRoom = roomId.trim().ifEmpty { "room" }
    val url = "https://meet.jit.si/$cleanRoom" +
        "#config.prejoinPageEnabled=false&config.deeplinking.disabled=true" +
        "&config.startWithVideoMuted=${if (audioOnly) "true" else "false"}" +
        "&config.defaultLanguage=%22ru%22" +
        "&config.hideConferenceSubject=true" +
        "&config.disableTileEnlargement=false" +
        "&config.toolbarButtons=%5B%5D" +
        "&config.hideLobbyButton=true" +
        "&config.notifications=%5B%5D" +
        "&config.interfaceConfigOverwrite=" +
        "%7B%22TOOLBAR_BUTTONS%22%3A%5B%5D%2C%22DISABLE_JOIN_LEAVE_NOTIFICATIONS%22%3Atrue" +
        "%2C%22HIDE_INVITE_MORE_HEADER%22%3Atrue%2C%22SHOW_JITSI_WATERMARK%22%3Afalse" +
        "%2C%22SHOW_BRAND_WATERMARK%22%3Afalse%2C%22SHOW_WATERMARK%22%3Afalse" +
        "%2C%22CHAT_DISABLED%22%3Atrue%2C%22FILM_STRIP_MAX_HEIGHT%22%3A0%7D"

    var webView by remember { mutableStateOf<WebView?>(null) }
    var micOn by remember { mutableStateOf(true) }
    var cameraOn by remember { mutableStateOf(!audioOnly) }
    var speakerOn by remember { mutableStateOf(false) }
    var seconds by remember { mutableStateOf(0) }

    // Живой таймер разговора.
    LaunchedEffect(Unit) {
        seconds = 0
        while (true) {
            delay(1000)
            seconds++
        }
    }

    // Громкая связь через системный AudioManager.
    DisposableEffect(Unit) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        val prevSpeaker = try { am?.isSpeakerphoneOn ?: false } catch (_: Exception) { false }
        try { am?.isSpeakerphoneOn = speakerOn } catch (_: Exception) { }
        onDispose {
            try { am?.isSpeakerphoneOn = prevSpeaker } catch (_: Exception) { }
        }
    }
    LaunchedEffect(speakerOn) {
        try {
            val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            am?.isSpeakerphoneOn = speakerOn
        } catch (_: Exception) { }
    }

    fun js(code: String) {
        try { webView?.evaluateJavascript(code, null) } catch (_: Exception) { }
    }

    BackHandler(enabled = true) { onClose() }

    Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF0B0F17)) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Видео/аудио Jitsi на заднем плане — стандартные элементы скрыты CSS.
            // Для аудиозвонка WebView полностью скрыт (1.dp, alpha 0f), чтобы английская
            // страница Jitsi не просвечивала сквозь тёмный экран звонка.
            AndroidView(
                modifier = if (audioOnly) Modifier.size(1.dp).alpha(0f) else Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        settings.userAgentString = (settings.userAgentString ?: "").replace("; wv", "")
                        settings.javaScriptEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(false)
                        settings.databaseEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, pageUrl: String?) {
                                super.onPageFinished(view, pageUrl)
                                // Скрываем английскую шторку Jitsi и все её панели.
                                view?.evaluateJavascript(
                                    "(function(){" +
                                        "var s=document.createElement('style');s.id='altsvyaz-call-hide';" +
                                        "s.innerHTML='.new-toolbox,.toolbox,.subject,.watermark,.details-container," +
                                        ".largeVideoWrapper .videocontainer__toolbar,.videocontainer__toolbar," +
                                        ".filmstrip,#filmstrip,.notifications-container,.invite-more-dialog," +
                                        ".join-leave-button,.prejoin,'+'{display:none!important;visibility:hidden!important;}';" +
                                        "(document.head||document.documentElement).appendChild(s);" +
                                        "var pre=document.querySelector('.prejoin-container,.prejoin');" +
                                        "if(pre){pre.style.display='none';}" +
                                        "})();",
                                    null,
                                )
                            }
                        }
                        webChromeClient = object : WebChromeClient() {
                            // Автоматически разрешаем микрофон и камеру без английского окна.
                            override fun onPermissionRequest(request: PermissionRequest?) {
                                try {
                                    request?.grant(request.resources)
                                } catch (_: Exception) { }
                            }
                        }
                        loadUrl(url)
                        webView = this
                    }
                },
                update = { wv ->
                    if (wv.url != url) wv.loadUrl(url)
                },
            )

            // Затемняющий градиент для читаемости фирменного интерфейса.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xCC0B0F17), Color(0x330B0F17),
                                Color(0x330B0F17), Color(0xE60B0F17),
                            ),
                        ),
                    ),
            )

            // ===== Верх: имя и таймер =====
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
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(OnlineGreen, CircleShape),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        formatCallDuration(seconds),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // ===== Центр: крупный аватар собеседника =====
            Box(
                modifier = Modifier.align(Alignment.Center),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = remember(avatarUrl) { decodeBase64Image(avatarUrl) }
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
            }

            // ===== Низ: фирменные кнопки управления =====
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
                            js("try{APP.conference.muteAudio(${if (micOn) "false" else "true"});}catch(e){}")
                        },
                    )
                    CallControlButton(
                        icon = if (speakerOn) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeDown,
                        label = "Громкая связь",
                        active = speakerOn,
                        onClick = { speakerOn = !speakerOn },
                    )
                    if (!audioOnly) {
                        CallControlButton(
                            icon = if (cameraOn) Icons.Rounded.Videocam else Icons.Rounded.VideocamOff,
                            label = "Камера",
                            active = cameraOn,
                            onClick = {
                                cameraOn = !cameraOn
                                js("try{APP.conference.muteVideo(${if (cameraOn) "false" else "true"});}catch(e){}")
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
                        .clickableNoRipple { onClose() },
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

    DisposableEffect(Unit) {
        onDispose {
            try { webView?.stopLoading() } catch (_: Exception) { }
            try { webView?.destroy() } catch (_: Exception) { }
            webView = null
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
