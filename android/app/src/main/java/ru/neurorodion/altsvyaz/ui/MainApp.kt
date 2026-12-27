package ru.neurorodion.altsvyaz.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.neurorodion.altsvyaz.call.CallSignalBus
import ru.neurorodion.altsvyaz.data.LocalStore
import ru.neurorodion.altsvyaz.data.LoginAlert
import ru.neurorodion.altsvyaz.net.RealtimeClient
import ru.neurorodion.altsvyaz.push.AltSvyazPushService
import ru.neurorodion.altsvyaz.push.BootReceiver
import ru.neurorodion.altsvyaz.push.PushRuntime
import ru.neurorodion.altsvyaz.ui.components.rememberRepository
import ru.neurorodion.altsvyaz.ui.components.rememberSession
import ru.neurorodion.altsvyaz.ui.screens.AgeGateScreen
import ru.neurorodion.altsvyaz.ui.screens.AiScreen
import ru.neurorodion.altsvyaz.ui.screens.AuthScreen
import ru.neurorodion.altsvyaz.ui.screens.CallScreen
import ru.neurorodion.altsvyaz.ui.screens.ChatProfileScreen
import ru.neurorodion.altsvyaz.ui.screens.ChatsMemoryCache
import ru.neurorodion.altsvyaz.ui.screens.ChatsScreen
import ru.neurorodion.altsvyaz.ui.screens.DatingScreen
import ru.neurorodion.altsvyaz.ui.screens.EditProfileScreen
import ru.neurorodion.altsvyaz.ui.screens.MessageScreen
import ru.neurorodion.altsvyaz.ui.screens.MyProfileScreen
import ru.neurorodion.altsvyaz.ui.screens.PrivacySecurityScreen
import ru.neurorodion.altsvyaz.ui.screens.ProSubscriptionScreen
import ru.neurorodion.altsvyaz.ui.screens.ProfileData
import ru.neurorodion.altsvyaz.ui.screens.SettingsScreen
import ru.neurorodion.altsvyaz.ui.screens.SupportScreen
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.util.MessageSoundPlayer

/**
 * Технический идентификатор (U_..., PA-XXXX, guest, чистые цифры) —
 * его нельзя показывать пользователю как имя звонящего.
 */
private fun isTechnicalCallerText(raw: String, keys: Collection<String> = emptyList()): Boolean {
    val s = raw.trim().removePrefix("@")
    if (s.isEmpty()) return true
    val low = s.lowercase()
    if (low.startsWith("u_") || low.startsWith("pa-") || low.startsWith("guest")) return true
    if (s.all { it.isDigit() }) return true
    return keys.any { it.trim().removePrefix("@").lowercase() == low }
}

/** Достаёт человеческое имя и @username звонящего из данных сервера/локального кэша чатов. */
private fun resolveCallerIdentity(
    context: Context,
    sessionUserKey: String,
    fromKey: String,
    rawName: String,
    rawUsername: String,
    rawCode: String = "",
): Pair<String, String> {
    val keyNorm = fromKey.trim().lowercase()
    val rawU = rawUsername.trim().removePrefix("@")
    var username = if (isTechnicalCallerText(rawU, listOf(fromKey))) "" else rawU
    val rawN = rawName.trim()
    var name = if (isTechnicalCallerText(rawN, listOf(fromKey, username))) "" else rawN

    var local = ChatsMemoryCache.activePeople + ChatsMemoryCache.catalog
    if (local.isEmpty()) {
        try { local = LocalStore.loadChats(context, sessionUserKey) } catch (_: Exception) { }
    }
    val ids = listOf(fromKey, rawUsername, rawCode, username)
        .map { it.trim().lowercase().removePrefix("@") }
        .filter { it.isNotEmpty() }
        .toSet()
    val match = local.firstOrNull { p ->
        val pids = try { LocalStore.peerIdentifiers(p) } catch (_: Exception) { emptyList() }
        pids.any { it in ids } || p.userKey.trim().lowercase() == keyNorm
    }
    if (match != null) {
        if (username.isEmpty()) {
            val localUser = match.username.trim().removePrefix("@")
            if (!isTechnicalCallerText(localUser, ids)) username = localUser
        }
        if (name.isEmpty()) {
            val localNick = match.nick.trim()
            val localKeys = ids + listOf(match.userKey, match.username, match.code)
            if (!isTechnicalCallerText(localNick, localKeys)) name = localNick
        }
    }
    if (username.isNotEmpty() && isTechnicalCallerText(username, ids)) username = ""
    if (name.isEmpty()) name = username.ifBlank { "Входящий звонок" }
    if (isTechnicalCallerText(name, ids + username)) {
        name = username.ifBlank { "Входящий звонок" }
    }
    return name to username
}

/** Показывает push-уведомление Android о входе с нового устройства. */
private fun pushLoginAlert(context: Context, alert: LoginAlert) {
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channelId = "altsvyaz_login_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Вход в аккаунт",
                NotificationManager.IMPORTANCE_HIGH,
            )
            channel.description = "Уведомления о входе с новых устройств"
            manager.createNotificationChannel(channel)
        }
        val place = listOf(alert.city, alert.os).filter { it.isNotBlank() }.joinToString(", ")
        val text = buildString {
            append("Новый вход: ")
            append(alert.device.ifBlank { "Устройство" })
            if (place.isNotEmpty()) append(" · ").append(place)
            append(". Если это не вы — завершите сеансы в Настройках.")
        }
        val builder = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("АльтСвязь · Новый вход в аккаунт")
            .setContentText(text)
            .setStyle(androidx.core.app.NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(androidx.core.app.NotificationCompat.PRIORITY_HIGH)
            .setOngoing(false)
            .setAutoCancel(true)
        manager.notify(9000 + (alert.id % 1000), builder.build())
    } catch (_: Exception) { }
}

@Composable
fun MainApp() {
    val context = LocalContext.current
    val session = rememberSession(context)
    val repository = rememberRepository(session)
    val scope = rememberCoroutineScope()
    // Восстановление активного аккаунта из saved_profiles до чтения onboarded:
    // если процесс был убит/телефон перезагружен, сессия не слетает на экран входа.
    val restoredFromDisk = remember(session) {
        try { session.restoreSessionFromSaved() } catch (_: Throwable) { false }
    }

    // Первый кадр MainApp применён — снимаем сторожевой таймер запуска.
    LaunchedEffect(Unit) {
        try { ru.neurorodion.altsvyaz.data.StartupRecovery.markFirstFrameDrawn() } catch (_: Throwable) { }
    }

    var chatOpen by remember { mutableStateOf<ChatTarget?>(null) }
    var pendingCallAudioOnly by remember { mutableStateOf<Boolean?>(null) }
    // АльтСвязь 2.0.7: нативный P2P WebRTC-звонок — входящий (WS call_invite + резервный опрос),
    // активный звонок и признак «собеседник ответил» (таймер стартует только после ответа).
    var incomingCall by remember { mutableStateOf<IncomingCallInfo?>(null) }
    var activeCall by remember { mutableStateOf<ActiveCallInfo?>(null) }
    var callAnswered by remember { mutableStateOf(false) }
    var pendingAcceptCall by remember { mutableStateOf<IncomingCallInfo?>(null) }
    var profile by remember { mutableStateOf<ProfileData?>(null) }
    var channelAuthorMode by remember { mutableStateOf(session.channelAuthorMode) }
    var myProfileOpen by remember { mutableStateOf(false) }
    var editProfileOpen by remember { mutableStateOf(false) }
    var profileRefreshKey by remember { mutableStateOf(0) }
    var privacyOpen by remember { mutableStateOf(false) }
    var proOpen by remember { mutableStateOf(false) }
    var supportOpen by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) }
    // Создатель никогда не ограничивается возрастным барьером:
    // при входе создателя автоматически сбрасываем флаг блокировки возраста.
    // Побочные эффекты — только в LaunchedEffect, не в теле композиции.
    LaunchedEffect(Unit) {
        try { if (session.isCreator) session.resetAgeBlockIfCreator() } catch (_: Throwable) { }
    }
    var ageOk by remember { mutableStateOf(session.ageOk || session.isCreator) }
    var onboarded by remember { mutableStateOf(session.onboarded || restoredFromDisk) }
    var loginBanner by remember { mutableStateOf<LoginAlert?>(null) }
    // Номер смены аккаунта: мгновенно пересоздаёт экраны с данными нового профиля.
    var accountNonce by remember { mutableStateOf(0) }
    fun onAccountSwitched() {
        ChatsMemoryCache.activePeople = emptyList()
        ChatsMemoryCache.catalog = emptyList()
        ChatsMemoryCache.channels = emptyList()
        ChatsMemoryCache.channelSubscribed = false
        ChatsMemoryCache.loaded = false
        chatOpen = null
        profile = null
        profileRefreshKey++
        accountNonce++
        if (session.isCreator) session.resetAgeBlockIfCreator()
        ageOk = session.isCreator || session.ageOk
    }

    // Принятие входящего звонка: обязательно отправляем POST /api/calls/answer,
    // чтобы вызывающий телефон сразу получил сигнал call_answer и оба WebView
    // начали обмен offer/answer/ICE без ожидания таймаута.
    fun acceptIncomingCall(inc: IncomingCallInfo) {
        incomingCall = null
        callAnswered = true
        activeCall = ActiveCallInfo(
            title = inc.fromName,
            peerKey = inc.fromKey,
            room = inc.room,
            audioOnly = true,
            isCaller = false,
            avatarUrl = "",
        )
        scope.launch {
            try {
                repository.callAnswer(inc.fromKey, inc.room, true)
            } catch (_: Exception) { }
        }
    }

    // Разрешение на микрофон при принятии входящего звонка (только аудиорежим).
    val callPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val inc = pendingAcceptCall
        pendingAcceptCall = null
        if (inc != null) {
            val micOk = perms[android.Manifest.permission.RECORD_AUDIO] == true
            if (micOk) {
                acceptIncomingCall(inc)
            } else {
                Toast.makeText(
                    context,
                    "Нужно разрешение на микрофон",
                    Toast.LENGTH_LONG,
                ).show()
                incomingCall = null
                scope.launch {
                    try { repository.callReject(inc.fromKey, inc.room) } catch (_: Exception) { }
                }
            }
        }
    }

    // Запрос разрешения на уведомления (Android 13+).
    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }
    LaunchedEffect(onboarded) {
        if (onboarded && Build.VERSION.SDK_INT >= 33) {
            try {
                val granted = context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                if (!granted) notifPermLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            } catch (_: Exception) { }
        }
    }

    // Отслеживаем ON_RESUME/ON_PAUSE для фонового presence-цикла «в сети».
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var appResumed by remember { mutableStateOf(true) }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> appResumed = true
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> {
                    // При сворачивании сразу сообщаем серверу офлайн с точным временем last_seen.
                    appResumed = false
                    scope.launch {
                        try { repository.presenceOffline() } catch (_: Exception) { }
                    }
                }
                androidx.lifecycle.Lifecycle.Event.ON_STOP -> {
                    appResumed = false
                    scope.launch {
                        try { repository.presenceOffline() } catch (_: Exception) { }
                    }
                }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        appResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Заставка убрана из блокирующего пути: первый экран (AgeGate/Auth/Chats)
    // отрисовывается сразу в первом кадре, без ожидания таймера или сети.

    // Блокируется только раздел «Знакомства 18+» (внутри DatingScreen);
    // чаты, звонки и настройки остаются доступны. Создатель не ограничивается.
    if (!ageOk && !session.isCreator) {
        AgeGateScreen(
            session = session,
            onPassed = { ageOk = true },
            onExit = { (context as? android.app.Activity)?.finish() },
            onUnderage = {
                // Навсегда фиксируем возраст < 18 на сервере (userId + устройство).
                scope.launch {
                    try { repository.flagUnderage() } catch (_: Exception) { }
                }
            },
        )
        return
    }

    if (!onboarded) {
        AuthScreen(
            session = session,
            repository = repository,
            onSuccess = {
                // Ещё раз фиксируем только что созданный/введённый аккаунт на диск.
                session.persistCurrentSessionToDisk()
                if (session.isCreator) {
                    session.resetAgeBlockIfCreator()
                    ageOk = true
                }
                onboarded = true
            },
        )
        return
    }

    // Код-пароль / биометрия на вход: если включён 4-значный ПИН, не пускаем к чатам до разблокировки.
    var pinUnlocked by remember(session.username, onboarded) { mutableStateOf(!session.pinEnabled) }
    if (!pinUnlocked) {
        ru.neurorodion.altsvyaz.ui.components.PinLockScreen(
            session = session,
            onUnlocked = { pinUnlocked = true },
        )
        return
    }

    // E2EE: при старте/входе генерируем пару ключей ECDH P-256 (закрытый ключ
    // остаётся только на устройстве) и публикуем публичный ключ на сервер.
    LaunchedEffect(session.userKey, session.username, onboarded) {
        if (onboarded && session.username.isNotEmpty()) {
            try { session.persistCurrentSessionToDisk() } catch (_: Exception) { }
            try { repository.publishOwnKey(context) } catch (_: Exception) { }
        }
    }

    // Синхронизация профиля и аватарки с сервером (GET /api/me) при входе:
    // пустой avatar_url с сервера не затирает локальное фото, а доотправляет его.
    LaunchedEffect(onboarded, session.userKey, session.username) {
        if (onboarded && session.username.isNotEmpty()) {
            try { repository.syncMe() } catch (_: Exception) { }
        }
    }

    // Оповещения о входе с нового устройства: push + защитный баннер в приложении.
    LaunchedEffect(appResumed, onboarded, session.userKey, session.username) {
        if (!onboarded || session.username.isEmpty()) return@LaunchedEffect
        while (appResumed) {
            try {
                val alerts = repository.loginAlerts()
                if (alerts.isNotEmpty()) {
                    loginBanner = alerts.first()
                    alerts.take(3).forEach { pushLoginAlert(context, it) }
                    repository.ackAlerts(alerts.map { it.id })
                }
            } catch (_: Exception) { }
            delay(60000)
        }
    }

    // Живой статус «в сети»: пока приложение на экране (ON_RESUME) —
    // POST /api/users/heartbeat каждые 8 секунд (сервер считает онлайн не дольше 25 с).
    // При сворачивании (ON_PAUSE) — сразу POST /api/users/offline.
    LaunchedEffect(appResumed, session.userKey, session.username, accountNonce) {
        if (!appResumed || session.username.isEmpty()) return@LaunchedEffect
        while (appResumed) {
            try { repository.presencePing() } catch (_: Exception) { }
            delay(8000)
        }
    }

    // Живой индикатор «печатает...» в общем списке чатов: ключ (user_key / username)
    // → момент окончания набора (now + 4000 мс). Заполняется мгновенно по WebSocket.
    var typingPeers by remember { mutableStateOf<Map<String, Long>>(emptyMap()) }
    // Убираем истёкшие метки «печатает...» раз в секунду, чтобы список перерисовался.
    LaunchedEffect(onboarded) {
        if (!onboarded) return@LaunchedEffect
        while (true) {
            delay(1000)
            if (typingPeers.isNotEmpty()) {
                val nowMs = System.currentTimeMillis()
                val alive = typingPeers.filterValues { it > nowMs }
                if (alive.size != typingPeers.size) typingPeers = alive
            }
        }
    }

    // Статусы собеседников в чатах и переписке обновляются каждые 3 секунды:
    // счётчик-тик передаётся дочерним экранам, чтобы они перезапрашивали presence.
    var presenceTick by remember { mutableStateOf(0L) }
    LaunchedEffect(appResumed, onboarded, session.username) {
        if (!appResumed || !onboarded || session.username.isEmpty()) return@LaunchedEffect
        while (appResumed) {
            delay(3000)
            presenceTick++
        }
    }

    // Фоновая доставка push-уведомлений по прямому каналу связи: запускаем сервис после
    // входа и останавливаем при выходе из аккаунта.
    LaunchedEffect(appResumed, onboarded, session.username) {
        PushRuntime.appInForeground = appResumed
        if (onboarded && session.username.isNotEmpty()) {
            if (session.pushEnabled) {
                try { AltSvyazPushService.start(context) } catch (_: Exception) { }
                try { BootReceiver.scheduleWatchdog(context) } catch (_: Exception) { }
            }
        } else if (!onboarded) {
            try { AltSvyazPushService.stop(context) } catch (_: Exception) { }
        }
    }

    // WebSocket в реальном времени (wss://.../ws?user_key=...&token=...):
    // автопереподключение каждые 2 секунды, мгновенная доставка сообщений и сигналов звонка.
    LaunchedEffect(onboarded, session.userKey, session.sessionToken, session.username) {
        if (onboarded && session.username.isNotEmpty() && session.sessionToken.isNotEmpty()) {
            RealtimeClient.start(session.userKey, session.sessionToken)
        } else {
            RealtimeClient.stop()
        }
    }

    // Входящие звонки по WebSocket: call_invite → экран «Входящий звонок — Принять / Отклонить».
    LaunchedEffect(onboarded, session.userKey) {
        if (!onboarded) return@LaunchedEffect
        try {
            RealtimeClient.events.collect { ev ->
                when (ev.type) {
                    "typing" -> {
                        val fromRaw = ev.json.optString("from_key", ev.json.optString("from", "")).trim()
                        val fromKey = fromRaw.lowercase().removePrefix("@")
                        val fromUsername = ev.json.optString("from_username", "").trim().lowercase().removePrefix("@")
                        val peerId = ev.json.optString("id", ev.json.optString("from_id", "")).trim().lowercase()
                        val myUsername = session.username.trim().lowercase().removePrefix("@")
                        val until = System.currentTimeMillis() + 4500L
                        // Обновляем состояние на Main.immediate — Compose перерисует
                        // «печатает...» в шапке и списке чатов в тот же кадр.
                        withContext(Dispatchers.Main.immediate) {
                            val updated = typingPeers.toMutableMap()
                            if (fromKey.isNotEmpty() && fromKey != session.userKey.lowercase()) {
                                updated[fromKey] = until
                                updated[fromRaw] = until
                            }
                            if (fromUsername.isNotEmpty() && fromUsername != myUsername) {
                                updated[fromUsername] = until
                                updated["@$fromUsername"] = until
                            }
                            if (peerId.isNotEmpty()) updated[peerId] = until
                            if (updated.isNotEmpty()) typingPeers = updated
                        }
                    }
                    "typing_stop" -> {
                        val fromRaw = ev.json.optString("from_key", ev.json.optString("from", "")).trim()
                        val fromKey = fromRaw.lowercase().removePrefix("@")
                        val fromUsername = ev.json.optString("from_username", "").trim().lowercase().removePrefix("@")
                        val peerId = ev.json.optString("id", ev.json.optString("from_id", "")).trim().lowercase()
                        val stopKeys = listOfNotNull(
                            fromRaw.takeIf { it.isNotEmpty() },
                            fromRaw.takeIf { it.isNotEmpty() }?.lowercase(),
                            fromKey.takeIf { it.isNotEmpty() },
                            fromUsername.takeIf { it.isNotEmpty() },
                            fromUsername.takeIf { it.isNotEmpty() }?.let { "@$it" },
                            peerId.takeIf { it.isNotEmpty() },
                        ).toSet()
                        val normStop = stopKeys.map { it.trim().lowercase().removePrefix("@") }.toSet()
                        if (normStop.isNotEmpty()) {
                            withContext(Dispatchers.Main.immediate) {
                                val cleaned = typingPeers.filterKeys {
                                    it.trim().lowercase().removePrefix("@") !in normStop
                                }
                                if (cleaned.size != typingPeers.size) typingPeers = cleaned
                            }
                        }
                    }
                    "new_message", "message" -> {
                        // Пришло сообщение — статус набора отправителя снимаем сразу.
                        val m = ev.json.optJSONObject("message")
                        val senderKey = m?.optString("user_key", "")?.trim() ?: ""
                        val senderUsername = (m?.optString("username", "")?.trim() ?: "")
                            .ifBlank { m?.optString("sender_username", "")?.trim() ?: "" }
                            .ifBlank { ev.json.optString("from_username", "").trim() }
                            .lowercase().removePrefix("@")
                        val peerField = ev.json.optString("peer", "").trim()
                        val stopFromKey = ev.json.optString("from_key", ev.json.optString("from", "")).trim()
                        val stopKeys = listOfNotNull(
                            senderKey.takeIf { it.isNotEmpty() },
                            senderKey.takeIf { it.isNotEmpty() }?.lowercase(),
                            senderUsername.takeIf { it.isNotEmpty() },
                            senderUsername.takeIf { it.isNotEmpty() }?.let { "@$it" },
                            peerField.takeIf { it.isNotEmpty() }?.lowercase(),
                            stopFromKey.takeIf { it.isNotEmpty() },
                            m?.optString("code", "")?.takeIf { it.isNotEmpty() },
                        ).toSet()
                        val normStop = stopKeys.map { it.trim().lowercase().removePrefix("@") }.toSet()
                        if (normStop.isNotEmpty()) {
                            withContext(Dispatchers.Main.immediate) {
                                val cleaned = typingPeers.filterKeys {
                                    it.trim().lowercase().removePrefix("@") !in normStop
                                }
                                if (cleaned.size != typingPeers.size) typingPeers = cleaned
                            }
                        }
                    }
                    "call_invite" -> {
                        val room = ev.json.optString("room_id", "").ifBlank { ev.json.optString("room", "") }
                        if (room.isNotEmpty() && activeCall == null && incomingCall?.room != room) {
                            val rawName = ev.json.optString("from_name", "").ifBlank { ev.json.optString("caller_name", "") }
                            val rawUsername = ev.json.optString("from_username", "").ifBlank { ev.json.optString("caller_username", "") }
                            val fromKey = ev.json.optString(
                                "from_key",
                                ev.json.optString("from", rawUsername),
                            ).ifBlank { rawUsername }
                            val (callerName, callerUsername) = resolveCallerIdentity(
                                context = context,
                                sessionUserKey = session.userKey,
                                fromKey = fromKey,
                                rawName = rawName,
                                rawUsername = rawUsername,
                            )
                            incomingCall = IncomingCallInfo(
                                fromKey = fromKey,
                                fromName = callerName,
                                room = room,
                                audioOnly = true,
                                fromUsername = callerUsername,
                            )
                        }
                    }
                    "call_answer" -> {
                        val room = ev.json.optString("room_id", "").ifBlank { ev.json.optString("room", "") }
                        val act = activeCall
                        if (act != null && act.isCaller && (room.isEmpty() || room == act.room)) {
                            callAnswered = true
                        }
                    }
                    "call_reject", "call_declined", "call_rejected" -> {
                        // Входящий звонок отменён/отклонён — убираем диалог и останавливаем рингтон.
                        // Активный звонок закрывает сам CallScreen (показывает статус и вызывает onDismiss).
                        val room = ev.json.optString("room", "")
                        val inc = incomingCall
                        if (inc != null && (room.isEmpty() || room == inc.room)) incomingCall = null
                    }
                    "call_end", "call_ended" -> {
                        val room = ev.json.optString("room", "")
                        // call_ended завершает активный звонок в CallScreen; здесь только входящий диалог.
                        val inc = incomingCall
                        if (inc != null && (room.isEmpty() || room == inc.room)) incomingCall = null
                    }
                    "webrtc_offer", "webrtc_answer", "webrtc_ice" -> {
                        CallSignalBus.emit(ev.type, ev.json)
                    }
                }
            }
        } catch (_: Exception) { }
    }

    // Звук входящего сообщения по WebSocket в любой части приложения (список чатов и т.д.).
    // Внутри открытого диалога звук играет MessageScreen, чтобы не дублировать сигнал.
    LaunchedEffect(onboarded, session.userKey) {
        if (!onboarded) return@LaunchedEffect
        var lastPlayedId = 0L
        try {
            RealtimeClient.events.collect { ev ->
                if (ev.type == "new_message" || ev.type == "message") {
                    val m = ev.json.optJSONObject("message") ?: return@collect
                    val sender = m.optString("user_key", "")
                    val mid = m.optLong("id", 0L)
                    if (sender.isNotEmpty() && sender != session.userKey && mid != lastPlayedId) {
                        if (mid > 0L) lastPlayedId = mid
                        if (chatOpen == null) {
                            val peerField = ev.json.optString("peer", "")
                            try {
                                MessageSoundPlayer.playIncoming(context, session, peerField)
                            } catch (_: Exception) { }
                        }
                    }
                }
            }
        } catch (_: Exception) { }
    }

    // Надёжный резервный опрос входящих звонков (если WebSocket ещё переподключается):
    // GET /api/calls/pending каждые 1.5 секунды. Как только найден входящий вызов —
    // сразу показываем экран «Входящий звонок — Принять / Отклонить» с рингтоном и вибрацией.
    LaunchedEffect(onboarded, session.userKey, session.username) {
        if (!onboarded || session.username.isEmpty()) return@LaunchedEffect
        while (true) {
            try {
                if (incomingCall == null && activeCall == null) {
                    val call = repository.callPending()
                    if (call != null) {
                        val room = call.optString("room_id", "").ifBlank { call.optString("room", "") }
                        if (room.isNotEmpty() && incomingCall?.room != room) {
                            val rawName = call.optString("from_name", "").ifBlank { call.optString("caller_name", "") }
                            val rawUsername = call.optString("from_username", "").ifBlank { call.optString("caller_username", "") }
                            val fromKey = call.optString("from_key", "").ifBlank { rawUsername }
                            val (callerName, callerUsername) = resolveCallerIdentity(
                                context = context,
                                sessionUserKey = session.userKey,
                                fromKey = fromKey,
                                rawName = rawName,
                                rawUsername = rawUsername,
                            )
                            incomingCall = IncomingCallInfo(
                                fromKey = fromKey,
                                fromName = callerName,
                                room = room,
                                audioOnly = true,
                                fromUsername = callerUsername,
                            )
                        }
                    }
                }
            } catch (_: Exception) { }
            delay(1500)
        }
    }

    // Нажатие на push-уведомление (в т.ч. при холодном старте): открываем чат / поддержку / знакомства.
    LaunchedEffect(Unit) {
        PushRuntime.openChat.collect { target ->
            if (target != null) {
                chatOpen = ChatTarget(code = target.first, title = target.second)
                PushRuntime.openChat.value = null
            }
        }
    }
    LaunchedEffect(Unit) {
        PushRuntime.openSupport.collect { open ->
            if (open) {
                supportOpen = true
                PushRuntime.openSupport.value = false
            }
        }
    }
    LaunchedEffect(Unit) {
        PushRuntime.openDating.collect { open ->
            if (open) {
                selectedTab = 1
                PushRuntime.openDating.value = false
            }
        }
    }

    val chatTab = 0
    val datingTab = 1
    val aiTab = 2

    val tabs = buildList {
        add(TabSpec("Чаты", Icons.Rounded.Chat))
        add(
            TabSpec(
                "Знакомства",
                if (selectedTab == datingTab) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            )
        )
        add(TabSpec("ИИ-Напарник", Icons.Rounded.Groups))
        add(TabSpec("Настройки", Icons.Rounded.Settings))
    }

    // Корневой фон — мягкий #F4F6FA (не белый #FFFFFF), чтобы даже до отрисовки
    // дочернего экрана пользователь не видел пустой белый экран.
    Surface(modifier = Modifier.fillMaxSize(), color = Background) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Чистая непрозрачная iOS-анимация: только горизонтальный слайд на плотном
            // фоне #F4F6FA, без полупрозрачного fadeIn/Crossfade и наложения экранов.
            AnimatedContent(
                targetState = chatOpen,
                transitionSpec = {
                    if (targetState != null) {
                        slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                        ) togetherWith slideOutHorizontally(
                            targetOffsetX = { -it / 4 },
                            animationSpec = tween(260, easing = FastOutSlowInEasing),
                        )
                    } else {
                        slideInHorizontally(
                            initialOffsetX = { -it / 4 },
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                        ) togetherWith slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                        )
                    }
                },
                label = "chat-transition",
            ) { target ->
                if (target != null) {
                    MessageScreen(
                        session = session,
                        repository = repository,
                        target = target,
                        peerKey = target.peerKey,
                        peerUsername = target.peerUsername,
                        peerTitle = target.title,
                        peerAvatarUrl = target.peerAvatarUrl,
                        peerIsOnline = target.peerIsOnline,
                        peerLastSeenTs = target.peerLastSeenTs,
                        onClose = { chatOpen = null },
                        onOpenProfile = { profile = it },
                        channelAuthorMode = channelAuthorMode,
                        initialCallAudioOnly = pendingCallAudioOnly,
                        onInitialCallConsumed = { pendingCallAudioOnly = null },
                        onStartCall = { room, peerCode, title, avatarUrl, _ ->
                            callAnswered = false
                            activeCall = ActiveCallInfo(
                                title = title.ifBlank { "АльтСвязь" },
                                peerKey = peerCode,
                                room = room,
                                audioOnly = true,
                                isCaller = true,
                                avatarUrl = avatarUrl,
                            )
                        },
                        typingPeers = typingPeers,
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            // Нижние вкладки переключаются мгновенно и чисто, как в Telegram:
                            // без кроссфейда и наложения экранов друг на друга.
                            androidx.compose.runtime.key(accountNonce, selectedTab) {
                                when (selectedTab) {
                                    chatTab -> ChatsScreen(
                                        session = session,
                                        repository = repository,
                                        onOpenChat = { code, title, peer ->
                                            // «Избранное» открывается как личный чат с самим собой
                                            // по собственному userKey (как из Настроек и app.html).
                                            val targetCode = code.ifBlank { session.userKey }
                                            chatOpen = ChatTarget(
                                                code = targetCode,
                                                title = title,
                                                peerKey = peer?.userKey ?: "",
                                                peerUsername = peer?.username ?: "",
                                                peerAvatarUrl = peer?.avatarUrl ?: "",
                                                peerIsOnline = peer?.isOnline ?: false,
                                                peerLastSeenTs = peer?.lastSeenAt ?: 0L,
                                            )
                                        },
                                        onOpenSupport = { supportOpen = true },
                                        typingPeers = typingPeers,
                                    )
                                    datingTab -> DatingScreen(
                                        session = session,
                                        repository = repository,
                                        onOpenChat = { code, title ->
                                            chatOpen = ChatTarget(code = code, title = title)
                                        },
                                    )
                                    aiTab -> AiScreen(session = session, repository = repository)
                                    else -> SettingsScreen(
                                        session = session,
                                        repository = repository,
                                        onLogout = {
                                            scope.launch { try { repository.presenceOffline() } catch (_: Exception) { } }
                                            session.logout()
                                            ChatsMemoryCache.activePeople = emptyList()
                                            ChatsMemoryCache.loaded = false
                                            // saved_profiles сохраняются — на экране входа доступен «Быстрый вход»
                                            onboarded = false
                                            selectedTab = chatTab
                                            myProfileOpen = false
                                        },
                                        onOpenMyProfile = { myProfileOpen = true },
                                        onOpenEditProfile = { editProfileOpen = true },
                                        onOpenPrivacy = { privacyOpen = true },
                                        onOpenPro = { proOpen = true },
                                        onOpenSupport = { supportOpen = true },
                                        onOpenChat = { code, title ->
                                            chatOpen = ChatTarget(code = code, title = title)
                                        },
                                        onAccountSwitched = { onAccountSwitched() },
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                        NavigationBar(
                            containerColor = Paper,
                            tonalElevation = 0.dp,
                        ) {
                            tabs.forEachIndexed { index, spec ->
                                NavigationBarItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        // Мягкая пружина вкладки: выбранная чуть приподнимается.
                                        val tabScale by animateFloatAsState(
                                            targetValue = if (selectedTab == index) 1.08f else 1f,
                                            animationSpec = spring(dampingRatio = 0.75f),
                                            label = "tab-spring",
                                        )
                                        Icon(
                                            spec.icon,
                                            contentDescription = spec.label,
                                            tint = if (selectedTab == index) RoyalBlue else InkSecondary,
                                            modifier = Modifier.graphicsLayer {
                                                scaleX = tabScale
                                                scaleY = tabScale
                                            },
                                        )
                                    },
                                    label = {
                                        Text(
                                            spec.label,
                                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                            color = if (selectedTab == index) RoyalBlue else InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    colors = androidx.compose.material3.NavigationBarItemDefaults.colors(
                                        indicatorColor = Color.Transparent,
                                        selectedIconColor = RoyalBlue,
                                        unselectedIconColor = InkSecondary,
                                        selectedTextColor = RoyalBlue,
                                        unselectedTextColor = InkSecondary,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            // Защитный баннер о входе с нового устройства
            AnimatedVisibility(
                visible = loginBanner != null,
                enter = slideInVertically(tween(260)) { -it } + fadeIn(tween(220)),
                exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                val alert = loginBanner
                if (alert != null) {
                    Surface(
                        color = Color(0xFFFFF7E6),
                        shape = RoundedCornerShape(16.dp),
                        shadowElevation = 6.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Shield,
                                    contentDescription = null,
                                    tint = Color(0xFFB45309),
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Новый вход в аккаунт",
                                    color = InkMain,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${alert.device.ifBlank { "Устройство" }}" +
                                    (if (alert.city.isNotBlank()) " · ${alert.city}" else "") +
                                    (if (alert.os.isNotBlank()) " · ${alert.os}" else "") +
                                    ". Если это были не вы — смените пароль и завершите сеансы в Настройках.",
                                color = InkMain.copy(alpha = 0.82f),
                                fontSize = 13.sp,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { privacyOpen = true }) {
                                    Text("Сеансы", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(onClick = { loginBanner = null }) {
                                    Text("Это я", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            NestedSlideScreen(visible = profile != null, label = "profile-transition") {
                val p = profile
                if (p != null) {
                    ChatProfileScreen(
                        profile = p,
                        onClose = { profile = null },
                        session = session,
                        onChannelAuthorModeChanged = { channelAuthorMode = it },
                        repository = repository,
                        onOpenChat = { code, title ->
                            profile = null
                            chatOpen = ChatTarget(code = code, title = title)
                        },
                        onStartCall = { audioOnly ->
                            profile = null
                            if (p.chatId.isNotBlank()) {
                                pendingCallAudioOnly = audioOnly
                                chatOpen = ChatTarget(code = p.chatId, title = p.title)
                            }
                        },
                    )
                }
            }
            NestedSlideScreen(visible = privacyOpen, label = "privacy-transition") {
                PrivacySecurityScreen(
                    session = session,
                    repository = repository,
                    onClose = { privacyOpen = false },
                    onDeleted = {
                        scope.launch { repository.offline() }
                        session.logout()
                        privacyOpen = false
                        ageOk = false
                        onboarded = false
                        selectedTab = chatTab
                    },
                )
            }
            NestedSlideScreen(visible = proOpen, label = "pro-transition") {
                ProSubscriptionScreen(
                    session = session,
                    repository = repository,
                    onClose = { proOpen = false },
                )
            }
            NestedSlideScreen(visible = supportOpen, label = "support-transition") {
                SupportScreen(
                    session = session,
                    repository = repository,
                    onClose = { supportOpen = false },
                )
            }
            // «Мой профиль» — плавный выезд справа с fadeIn и уезд вправо при закрытии.
            NestedSlideScreen(visible = myProfileOpen, label = "my-profile-transition") {
                MyProfileScreen(
                    session = session,
                    repository = repository,
                    onClose = { myProfileOpen = false },
                    onAddStory = { myProfileOpen = false },
                    onOpenEditProfile = { editProfileOpen = true },
                    refreshKey = profileRefreshKey,
                    onOpenSecurity = {
                        // Переход из капсулы «🛡️ Защита АльтСвязь: Включена» в настройки защиты:
                        // профиль остаётся под экраном, «Назад» из Безопасности возвращает в профиль.
                        privacyOpen = true
                    },
                )
            }
            NestedSlideScreen(visible = editProfileOpen, label = "edit-profile-transition") {
                EditProfileScreen(
                    session = session,
                    repository = repository,
                    onClose = { editProfileOpen = false },
                    onSaved = { profileRefreshKey++ },
                )
            }

            // Входящий звонок: всплывающий экран «Входящий звонок — Принять / Отклонить».
            val inc = incomingCall
            if (inc != null) {
                // Системный рингтон + вибрация для входящего аудио-/видеозвонка.
                // Звук немедленно останавливается при «Принять», «Отклонить» или отмене вызова.
                DisposableEffect(inc.room) {
                    val appCtx = context.applicationContext
                    var ringtone: Ringtone? = null
                    var vibrator: Vibrator? = null
                    try {
                        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                        ringtone = RingtoneManager.getRingtone(appCtx, uri)
                        try {
                            ringtone?.audioAttributes = AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        } catch (_: Throwable) { }
                        try { ringtone?.isLooping = true } catch (_: Throwable) { }
                        ringtone?.play()
                    } catch (_: Throwable) { }
                    try {
                        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            (appCtx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
                                ?: (appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
                        } else {
                            @Suppress("DEPRECATION")
                            appCtx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                        }
                        val pattern = longArrayOf(0L, 700L, 500L)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                        } else {
                            @Suppress("DEPRECATION")
                            vibrator?.vibrate(pattern, 0)
                        }
                    } catch (_: Throwable) { }
                    onDispose {
                        try { ringtone?.stop() } catch (_: Throwable) { }
                        try { vibrator?.cancel() } catch (_: Throwable) { }
                    }
                }
                AlertDialog(
                    onDismissRequest = { },
                    shape = RoundedCornerShape(22.dp),
                    containerColor = Paper,
                    title = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "📞 Входящий звонок",
                                color = InkMain,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                inc.fromName,
                                color = InkSecondary,
                                fontSize = 15.sp,
                                textAlign = TextAlign.Center,
                            )
                            if (inc.fromUsername.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "@${inc.fromUsername}",
                                    color = InkSecondary,
                                    fontSize = 13.sp,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    },
                    text = {
                        Text(
                            "Входящий звонок — Принять или Отклонить",
                            color = InkSecondary,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                val needed = arrayOf(android.Manifest.permission.RECORD_AUDIO)
                                // Если разрешения уже выданы, не ждём диалог — принимаем сразу,
                                // и callAnswer уходит на сервер немедленно.
                                val alreadyGranted = needed.all { perm ->
                                    context.checkSelfPermission(perm) == PackageManager.PERMISSION_GRANTED
                                }
                                if (alreadyGranted) {
                                    acceptIncomingCall(inc)
                                } else {
                                    pendingAcceptCall = inc
                                    callPermLauncher.launch(needed)
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        ) {
                            Text("Принять", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            val declined = inc
                            incomingCall = null
                            scope.launch {
                                try { repository.callReject(declined.fromKey, declined.room) } catch (_: Exception) { }
                            }
                        }) {
                            Text("Отклонить", color = Color(0xFFDC2626), fontWeight = FontWeight.SemiBold)
                        }
                    },
                )
            }

            // Активный звонок: нативный P2P WebRTC CallScreen (без Jitsi и WebView).
            val act = activeCall
            if (act != null) {
                CallScreen(
                    title = act.title,
                    roomId = act.room,
                    peerKey = act.peerKey,
                    audioOnly = true,
                    isVideo = false,
                    isCaller = act.isCaller,
                    answered = callAnswered,
                    avatarUrl = act.avatarUrl,
                    repository = repository,
                    onEnd = {
                        scope.launch {
                            try { repository.callEnd(act.peerKey, act.room) } catch (_: Exception) { }
                        }
                        activeCall = null
                        callAnswered = false
                    },
                    onDismiss = {
                        activeCall = null
                        callAnswered = false
                    },
                )
            }
        }
    }
}

private data class IncomingCallInfo(
    val fromKey: String,
    val fromName: String,
    val room: String,
    val audioOnly: Boolean,
    val fromUsername: String = "",
)

private data class ActiveCallInfo(
    val title: String,
    val peerKey: String,
    val room: String,
    val audioOnly: Boolean,
    val isCaller: Boolean,
    val avatarUrl: String = "",
)

/**
 * Вложенный экран (чат, профиль, безопасность, поддержка и т.п.):
 * чистая непрозрачная iOS-анимация — при открытии выезжает справа (250 мс),
 * при закрытии уезжает вправо (230 мс). Без fadeIn/Crossfade: два экрана
 * никогда не просвечивают друг сквозь друга, фон плотный #F4F6FA.
 */
@Composable
private fun NestedSlideScreen(
    visible: Boolean,
    label: String,
    content: @Composable () -> Unit,
) {
    AnimatedContent(
        targetState = visible,
        transitionSpec = {
            if (targetState) {
                slideInHorizontally(
                    initialOffsetX = { it },
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                ) togetherWith slideOutHorizontally(
                    targetOffsetX = { -it / 4 },
                    animationSpec = tween(260, easing = FastOutSlowInEasing),
                )
            } else {
                slideInHorizontally(
                    initialOffsetX = { -it / 4 },
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                ) togetherWith slideOutHorizontally(
                    targetOffsetX = { it },
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                )
            }
        },
        label = label,
        // Фон только у видимого экрана: контейнер скрытой панели не должен
        // перекрывать основной интерфейс полноэкранной заливкой.
        modifier = Modifier.fillMaxSize(),
    ) { shown ->
        if (shown) {
            Box(modifier = Modifier.fillMaxSize().background(Color(0xFFF4F6FA))) {
                content()
            }
        }
    }
}

data class ChatTarget(
    val code: String,
    val title: String,
    /** Единый точный идентификатор собеседника из списка чатов / поиска. */
    val peerKey: String = "",
    val peerUsername: String = "",
    val peerAvatarUrl: String = "",
    val peerIsOnline: Boolean = false,
    val peerLastSeenTs: Long = 0L,
)

private data class TabSpec(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)

/**
 * Фирменный экран запуска «АльтСвязь»: показывается 450 мс поверх основного
 * интерфейса (который уже грузится под ним — без белого экрана и зависаний),
 * затем плавно растворяется.
 */
@Composable
fun AltSvyazSplashHost() {
    var visible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(450)
        visible = false
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(120)),
        exit = fadeOut(tween(260)),
        modifier = Modifier.fillMaxSize(),
    ) {
        AltSvyazSplash()
    }
}

/** Градиент #1A6DFF → #0D52D6, крупное объёмное белое облачко диалога с синей волной. */
@Composable
private fun AltSvyazSplash() {
    val logoScale = remember { Animatable(0.72f) }
    val logoAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch { logoScale.animateTo(1f, spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessLow)) }
        logoAlpha.animateTo(1f, tween(240))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1A6DFF), Color(0xFF0D52D6)))),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.graphicsLayer {
                scaleX = logoScale.value
                scaleY = logoScale.value
                this.alpha = logoAlpha.value
            },
        ) {
            BrandLogoCloud(modifier = Modifier.size(136.dp))
            Spacer(Modifier.height(18.dp))
            Text(
                "АльтСвязь",
                color = Color.White,
                fontSize = 32.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.5.sp,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Быстро. Защищённо. Рядом.",
                color = Color.White.copy(alpha = 0.82f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

/** Объёмное белое облачко диалога с фирменной синей волной внутри. */
@Composable
private fun BrandLogoCloud(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val radius = w * 0.30f
        val bubble = Path().apply {
            addRoundRect(
                RoundRect(
                    left = 0f,
                    top = h * 0.08f,
                    right = w,
                    bottom = h * 0.80f,
                    cornerRadius = CornerRadius(radius, radius),
                )
            )
            moveTo(w * 0.20f, h * 0.70f)
            lineTo(w * 0.10f, h * 0.99f)
            lineTo(w * 0.42f, h * 0.80f)
            close()
        }
        // Мягкая объёмная тень под облачком.
        translate(top = h * 0.035f) {
            drawPath(path = bubble, color = Color(0x33002B7A))
        }
        drawPath(path = bubble, color = Color.White)
        clipPath(bubble) {
            val wave = Path().apply {
                moveTo(0f, h * 0.58f)
                cubicTo(w * 0.22f, h * 0.44f, w * 0.40f, h * 0.72f, w * 0.60f, h * 0.60f)
                cubicTo(w * 0.76f, h * 0.50f, w * 0.90f, h * 0.62f, w, h * 0.53f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = wave, color = Color(0xFF1A6DFF))
            val waveDeep = Path().apply {
                moveTo(0f, h * 0.70f)
                cubicTo(w * 0.26f, h * 0.58f, w * 0.46f, h * 0.82f, w * 0.66f, h * 0.70f)
                cubicTo(w * 0.82f, h * 0.61f, w * 0.92f, h * 0.72f, w, h * 0.64f)
                lineTo(w, h)
                lineTo(0f, h)
                close()
            }
            drawPath(path = waveDeep, color = Color(0xFF0D52D6))
        }
    }
}
