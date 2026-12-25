package ru.neurorodion.altsvyaz.ui.screens

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CallEnd

/**
 * Экран аудио-/видеозвонка 1-на-1 на базе Jitsi Meet.
 * URL: https://meet.jit.si/AltSvyaz_<roomId>#config.prejoinPageEnabled=false&config.startWithVideoMuted=<audioOnly>
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun CallScreen(
    title: String,
    roomId: String,
    audioOnly: Boolean,
    onClose: () -> Unit,
) {
    val cleanRoom = roomId.trim().ifEmpty { "room" }
    val url = "https://meet.jit.si/$cleanRoom" +
        "#config.prejoinPageEnabled=false&config.deeplinking.disabled=true" +
        "&config.startWithVideoMuted=${if (audioOnly) "true" else "false"}" +
        "&config.defaultLanguage=%22ru%22"
    var webView by remember { mutableStateOf<WebView?>(null) }

    BackHandler(enabled = true) { onClose() }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(0xFF10B981), CircleShape),
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title.ifBlank { if (audioOnly) "Аудиозвонок" else "Видеозвонок" },
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        maxLines = 1,
                    )
                    Text(
                        if (audioOnly) "Аудиозвонок · АльтСвязь" else "Видеозвонок · АльтСвязь",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp,
                        maxLines = 1,
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.Rounded.CallEnd,
                        contentDescription = "Завершить звонок",
                        tint = Color(0xFFEF4444),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    WebView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        // Не подменяем UA на десктопный: Jitsi должен открыть мобильный
                        // интерфейс, иначе в WebView ломается верстка и медиа.
                        settings.userAgentString = (settings.userAgentString ?: "").replace("; wv", "")
                        settings.javaScriptEnabled = true
                        settings.javaScriptCanOpenWindowsAutomatically = true
                        settings.setSupportMultipleWindows(false)
                        settings.databaseEnabled = true
                        settings.domStorageEnabled = true
                        settings.mediaPlaybackRequiresUserGesture = false
                        settings.loadWithOverviewMode = true
                        settings.useWideViewPort = true
                        webViewClient = WebViewClient()
                        webChromeClient = object : WebChromeClient() {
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
