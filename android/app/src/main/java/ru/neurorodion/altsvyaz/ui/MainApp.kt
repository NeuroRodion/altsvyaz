package ru.neurorodion.altsvyaz.ui

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.LoginAlert
import ru.neurorodion.altsvyaz.push.AltSvyazPushService
import ru.neurorodion.altsvyaz.push.BootReceiver
import ru.neurorodion.altsvyaz.push.PushRuntime
import ru.neurorodion.altsvyaz.ui.components.rememberRepository
import ru.neurorodion.altsvyaz.ui.components.rememberSession
import ru.neurorodion.altsvyaz.ui.screens.AgeGateScreen
import ru.neurorodion.altsvyaz.ui.screens.AiScreen
import ru.neurorodion.altsvyaz.ui.screens.AuthScreen
import ru.neurorodion.altsvyaz.ui.screens.ChatProfileScreen
import ru.neurorodion.altsvyaz.ui.screens.ChatsMemoryCache
import ru.neurorodion.altsvyaz.ui.screens.ChatsScreen
import ru.neurorodion.altsvyaz.ui.screens.DatingScreen
import ru.neurorodion.altsvyaz.ui.screens.EditProfileScreen
import ru.neurorodion.altsvyaz.ui.screens.MessageScreen
import ru.neurorodion.altsvyaz.ui.screens.MyProfileScreen
import ru.neurorodion.altsvyaz.ui.screens.PrivacySecurityScreen
import ru.neurorodion.altsvyaz.ui.screens.ProfileData
import ru.neurorodion.altsvyaz.ui.screens.SettingsScreen
import ru.neurorodion.altsvyaz.ui.screens.SupportScreen
import ru.neurorodion.altsvyaz.ui.screens.UnderageBlockedScreen
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue

/** РџРѕРєР°Р·С‹РІР°РµС‚ push-СѓРІРµРґРѕРјР»РµРЅРёРµ Android Рѕ РІС…РѕРґРµ СЃ РЅРѕРІРѕРіРѕ СѓСЃС‚СЂРѕР№СЃС‚РІР°. */
private fun pushLoginAlert(context: Context, alert: LoginAlert) {
    try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channelId = "altsvyaz_login_alerts"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Р’С…РѕРґ РІ Р°РєРєР°СѓРЅС‚",
                NotificationManager.IMPORTANCE_HIGH,
            )
            channel.description = "РЈРІРµРґРѕРјР»РµРЅРёСЏ Рѕ РІС…РѕРґРµ СЃ РЅРѕРІС‹С… СѓСЃС‚СЂРѕР№СЃС‚РІ"
            manager.createNotificationChannel(channel)
        }
        val place = listOf(alert.city, alert.os).filter { it.isNotBlank() }.joinToString(", ")
        val text = buildString {
            append("РќРѕРІС‹Р№ РІС…РѕРґ: ")
            append(alert.device.ifBlank { "РЈСЃС‚СЂРѕР№СЃС‚РІРѕ" })
            if (place.isNotEmpty()) append(" В· ").append(place)
            append(". Р•СЃР»Рё СЌС‚Рѕ РЅРµ РІС‹ вЂ” Р·Р°РІРµСЂС€РёС‚Рµ СЃРµР°РЅСЃС‹ РІ РќР°СЃС‚СЂРѕР№РєР°С….")
        }
        val builder = androidx.core.app.NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("РђР»СЊС‚РЎРІСЏР·СЊ В· РќРѕРІС‹Р№ РІС…РѕРґ РІ Р°РєРєР°СѓРЅС‚")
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
    val restoredFromDisk = remember(session) { session.restoreSessionFromSaved() }

    var chatOpen by remember { mutableStateOf<ChatTarget?>(null) }
    var pendingCallAudioOnly by remember { mutableStateOf<Boolean?>(null) }
    var profile by remember { mutableStateOf<ProfileData?>(null) }
    var channelAuthorMode by remember { mutableStateOf(session.channelAuthorMode) }
    var myProfileOpen by remember { mutableStateOf(false) }
    var editProfileOpen by remember { mutableStateOf(false) }
    var profileRefreshKey by remember { mutableStateOf(0) }
    var privacyOpen by remember { mutableStateOf(false) }
    var supportOpen by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf(0) }
    var ageOk by remember { mutableStateOf(session.ageOk) }
    var underageBlocked by remember { mutableStateOf(session.isUnderageBlocked) }
    var onboarded by remember { mutableStateOf(session.onboarded || restoredFromDisk) }
    var loginBanner by remember { mutableStateOf<LoginAlert?>(null) }
    // РќРѕРјРµСЂ СЃРјРµРЅС‹ Р°РєРєР°СѓРЅС‚Р°: РјРіРЅРѕРІРµРЅРЅРѕ РїРµСЂРµСЃРѕР·РґР°С‘С‚ СЌРєСЂР°РЅС‹ СЃ РґР°РЅРЅС‹РјРё РЅРѕРІРѕРіРѕ РїСЂРѕС„РёР»СЏ.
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
    }

    // Р—Р°РїСЂРѕСЃ СЂР°Р·СЂРµС€РµРЅРёСЏ РЅР° СѓРІРµРґРѕРјР»РµРЅРёСЏ (Android 13+).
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

    // РћС‚СЃР»РµР¶РёРІР°РµРј ON_RESUME/ON_PAUSE РґР»СЏ С„РѕРЅРѕРІРѕРіРѕ presence-С†РёРєР»Р° В«РІ СЃРµС‚РёВ».
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var appResumed by remember { mutableStateOf(true) }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> appResumed = true
                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> appResumed = false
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

    // РљРѕСЂРѕС‚РєР°СЏ С„РёСЂРјРµРЅРЅР°СЏ Р·Р°СЃС‚Р°РІРєР° (0.7 СЃРµРє) РїСЂРё СЃС‚Р°СЂС‚Рµ РїСЂРёР»РѕР¶РµРЅРёСЏ
    var splashVisible by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) {
        delay(700)
        splashVisible = false
    }
    if (splashVisible) {
        ru.neurorodion.altsvyaz.ui.components.BrandSplashScreen()
        return
    }

    // Р–С‘СЃС‚РєР°СЏ Р±Р»РѕРєРёСЂРѕРІРєР° 18+: РїРµСЂРµРєСЂС‹РІР°РµС‚ РІРµСЃСЊ РґРѕСЃС‚СѓРї Рє С‡Р°С‚Р°Рј, Р·РІРѕРЅРєР°Рј Рё Р·РЅР°РєРѕРјСЃС‚РІР°Рј.
    if (underageBlocked || session.isUnderageBlocked) {
        UnderageBlockedScreen(onExit = { (context as? android.app.Activity)?.finish() })
        return
    }

    if (!ageOk) {
        AgeGateScreen(
            session = session,
            onPassed = { ageOk = true },
            onExit = { (context as? android.app.Activity)?.finish() },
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
                onboarded = true
            },
        )
        return
    }

    // РљРѕРґ-РїР°СЂРѕР»СЊ / Р±РёРѕРјРµС‚СЂРёСЏ РЅР° РІС…РѕРґ: РµСЃР»Рё РІРєР»СЋС‡С‘РЅ 4-Р·РЅР°С‡РЅС‹Р№ РџРРќ, РЅРµ РїСѓСЃРєР°РµРј Рє С‡Р°С‚Р°Рј РґРѕ СЂР°Р·Р±Р»РѕРєРёСЂРѕРІРєРё.
    var pinUnlocked by remember(session.username, onboarded) { mutableStateOf(!session.pinEnabled) }
    if (!pinUnlocked) {
        ru.neurorodion.altsvyaz.ui.components.PinLockScreen(
            session = session,
            onUnlocked = { pinUnlocked = true },
        )
        return
    }

    // E2EE: РїСЂРё СЃС‚Р°СЂС‚Рµ/РІС…РѕРґРµ РіРµРЅРµСЂРёСЂСѓРµРј РїР°СЂСѓ РєР»СЋС‡РµР№ ECDH P-256 (Р·Р°РєСЂС‹С‚С‹Р№ РєР»СЋС‡
    // РѕСЃС‚Р°С‘С‚СЃСЏ С‚РѕР»СЊРєРѕ РЅР° СѓСЃС‚СЂРѕР№СЃС‚РІРµ) Рё РїСѓР±Р»РёРєСѓРµРј РїСѓР±Р»РёС‡РЅС‹Р№ РєР»СЋС‡ РЅР° СЃРµСЂРІРµСЂ.
    LaunchedEffect(session.userKey, session.username, onboarded) {
        if (onboarded && session.username.isNotEmpty()) {
            try { session.persistCurrentSessionToDisk() } catch (_: Exception) { }
            try { repository.publishOwnKey(context) } catch (_: Exception) { }
        }
    }

    // РЎРёРЅС…СЂРѕРЅРёР·Р°С†РёСЏ РїСЂРѕС„РёР»СЏ Рё Р°РІР°С‚Р°СЂРєРё СЃ СЃРµСЂРІРµСЂРѕРј (GET /api/me) РїСЂРё РІС…РѕРґРµ:
    // РїСѓСЃС‚РѕР№ avatar_url СЃ СЃРµСЂРІРµСЂР° РЅРµ Р·Р°С‚РёСЂР°РµС‚ Р»РѕРєР°Р»СЊРЅРѕРµ С„РѕС‚Рѕ, Р° РґРѕРѕС‚РїСЂР°РІР»СЏРµС‚ РµРіРѕ.
    LaunchedEffect(onboarded, session.userKey, session.username) {
        if (onboarded && session.username.isNotEmpty()) {
            try { repository.syncMe() } catch (_: Exception) { }
        }
    }

    // РћРїРѕРІРµС‰РµРЅРёСЏ Рѕ РІС…РѕРґРµ СЃ РЅРѕРІРѕРіРѕ СѓСЃС‚СЂРѕР№СЃС‚РІР°: push + Р·Р°С‰РёС‚РЅС‹Р№ Р±Р°РЅРЅРµСЂ РІ РїСЂРёР»РѕР¶РµРЅРёРё.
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

    // Р–РёРІРѕР№ СЃС‚Р°С‚СѓСЃ В«РІ СЃРµС‚РёВ»: РїРѕРєР° РїСЂРёР»РѕР¶РµРЅРёРµ РЅР° СЌРєСЂР°РЅРµ (ON_RESUME) вЂ”
    // POST /api/users/heartbeat РєР°Р¶РґС‹Рµ 15 СЃРµРєСѓРЅРґ. РџСЂРё ON_STOP вЂ” POST /api/users/offline.
    LaunchedEffect(appResumed, session.userKey, session.username, accountNonce) {
        if (!appResumed || session.username.isEmpty()) return@LaunchedEffect
        while (appResumed) {
            try { repository.presencePing() } catch (_: Exception) { }
            delay(2500)
        }
    }

    // Р¤РѕРЅРѕРІР°СЏ РґРѕСЃС‚Р°РІРєР° push-СѓРІРµРґРѕРјР»РµРЅРёР№ Р±РµР· Google Play: Р·Р°РїСѓСЃРєР°РµРј СЃРµСЂРІРёСЃ РїРѕСЃР»Рµ
    // РІС…РѕРґР° Рё РѕСЃС‚Р°РЅР°РІР»РёРІР°РµРј РїСЂРё РІС‹С…РѕРґРµ РёР· Р°РєРєР°СѓРЅС‚Р°.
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

    // РќР°Р¶Р°С‚РёРµ РЅР° push-СѓРІРµРґРѕРјР»РµРЅРёРµ (РІ С‚.С‡. РїСЂРё С…РѕР»РѕРґРЅРѕРј СЃС‚Р°СЂС‚Рµ): РѕС‚РєСЂС‹РІР°РµРј С‡Р°С‚ / РїРѕРґРґРµСЂР¶РєСѓ / Р·РЅР°РєРѕРјСЃС‚РІР°.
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
        add(TabSpec("Р§Р°С‚С‹", Icons.Rounded.Chat))
        add(
            TabSpec(
                "Р—РЅР°РєРѕРјСЃС‚РІР°",
                if (selectedTab == datingTab) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            )
        )
        add(TabSpec("РР-РќР°РїР°СЂРЅРёРє", Icons.Rounded.Groups))
        add(TabSpec("РќР°СЃС‚СЂРѕР№РєРё", Icons.Rounded.Settings))
    }

    Surface(modifier = Modifier.fillMaxSize(), color = Paper) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Р§РёСЃС‚С‹Р№ iOS-РїРµСЂРµС…РѕРґ РІР»РѕР¶РµРЅРЅС‹С… СЌРєСЂР°РЅРѕРІ: С‚РѕР»СЊРєРѕ СЃР»Р°Р№Рґ, Р±РµР· РїРѕР»СѓРїСЂРѕР·СЂР°С‡РЅРѕРіРѕ РЅР°Р»РѕР¶РµРЅРёСЏ.
            AnimatedContent(
                targetState = chatOpen,
                transitionSpec = {
                    if (targetState != null) {
                        slideInHorizontally(
                            animationSpec = tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        ) { it } togetherWith slideOutHorizontally(
                            animationSpec = tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        ) { -it / 5 }
                    } else {
                        slideInHorizontally(
                            animationSpec = tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        ) { -it / 5 } togetherWith slideOutHorizontally(
                            animationSpec = tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                        ) { it }
                    }
                },
                label = "chat-transition",
            ) { target ->
                if (target != null) {
                    MessageScreen(
                        session = session,
                        repository = repository,
                        target = target,
                        onClose = { chatOpen = null },
                        onOpenProfile = { profile = it },
                        channelAuthorMode = channelAuthorMode,
                        initialCallAudioOnly = pendingCallAudioOnly,
                        onInitialCallConsumed = { pendingCallAudioOnly = null },
                    )
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            // РќРёР¶РЅРёРµ РІРєР»Р°РґРєРё РїРµСЂРµРєР»СЋС‡Р°СЋС‚СЃСЏ РјРіРЅРѕРІРµРЅРЅРѕ Рё С‡РёСЃС‚Рѕ, РєР°Рє РІ Telegram:
                            // Р±РµР· РєСЂРѕСЃСЃС„РµР№РґР° Рё РЅР°Р»РѕР¶РµРЅРёСЏ СЌРєСЂР°РЅРѕРІ РґСЂСѓРі РЅР° РґСЂСѓРіР°.
                            androidx.compose.runtime.key(accountNonce, selectedTab) {
                                when (selectedTab) {
                                    chatTab -> ChatsScreen(
                                        session = session,
                                        repository = repository,
                                        onOpenChat = { code, title ->
                                            // В«РР·Р±СЂР°РЅРЅРѕРµВ» РѕС‚РєСЂС‹РІР°РµС‚СЃСЏ РєР°Рє Р»РёС‡РЅС‹Р№ С‡Р°С‚ СЃ СЃР°РјРёРј СЃРѕР±РѕР№
                                            // РїРѕ СЃРѕР±СЃС‚РІРµРЅРЅРѕРјСѓ userKey (РєР°Рє РёР· РќР°СЃС‚СЂРѕРµРє Рё app.html).
                                            val targetCode = code.ifBlank { session.userKey }
                                            chatOpen = ChatTarget(code = targetCode, title = title)
                                        },
                                        onOpenSupport = { supportOpen = true },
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
                                            // saved_profiles СЃРѕС…СЂР°РЅСЏСЋС‚СЃСЏ вЂ” РЅР° СЌРєСЂР°РЅРµ РІС…РѕРґР° РґРѕСЃС‚СѓРїРµРЅ В«Р‘С‹СЃС‚СЂС‹Р№ РІС…РѕРґВ»
                                            onboarded = false
                                            selectedTab = chatTab
                                            myProfileOpen = false
                                        },
                                        onOpenMyProfile = { myProfileOpen = true },
                                        onOpenEditProfile = { editProfileOpen = true },
                                        onOpenPrivacy = { privacyOpen = true },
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
                                        Icon(
                                            spec.icon,
                                            contentDescription = spec.label,
                                            tint = if (selectedTab == index) RoyalBlue else InkSecondary,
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

            // Р—Р°С‰РёС‚РЅС‹Р№ Р±Р°РЅРЅРµСЂ Рѕ РІС…РѕРґРµ СЃ РЅРѕРІРѕРіРѕ СѓСЃС‚СЂРѕР№СЃС‚РІР°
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
                                    "РќРѕРІС‹Р№ РІС…РѕРґ РІ Р°РєРєР°СѓРЅС‚",
                                    color = InkMain,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${alert.device.ifBlank { "РЈСЃС‚СЂРѕР№СЃС‚РІРѕ" }}" +
                                    (if (alert.city.isNotBlank()) " В· ${alert.city}" else "") +
                                    (if (alert.os.isNotBlank()) " В· ${alert.os}" else "") +
                                    ". Р•СЃР»Рё СЌС‚Рѕ Р±С‹Р»Рё РЅРµ РІС‹ вЂ” СЃРјРµРЅРёС‚Рµ РїР°СЂРѕР»СЊ Рё Р·Р°РІРµСЂС€РёС‚Рµ СЃРµР°РЅСЃС‹ РІ РќР°СЃС‚СЂРѕР№РєР°С….",
                                color = InkMain.copy(alpha = 0.82f),
                                fontSize = 13.sp,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { privacyOpen = true }) {
                                    Text("РЎРµР°РЅСЃС‹", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                }
                                TextButton(onClick = { loginBanner = null }) {
                                    Text("Р­С‚Рѕ СЏ", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }

            if (profile != null) {
                ChatProfileScreen(
                    profile = profile!!,
                    onClose = { profile = null },
                    session = session,
                    onChannelAuthorModeChanged = { channelAuthorMode = it },
                    repository = repository,
                    onOpenChat = { code, title ->
                        profile = null
                        chatOpen = ChatTarget(code = code, title = title)
                    },
                    onStartCall = { audioOnly ->
                        val p = profile
                        profile = null
                        if (p != null && p.chatId.isNotBlank()) {
                            pendingCallAudioOnly = audioOnly
                            chatOpen = ChatTarget(code = p.chatId, title = p.title)
                        }
                    },
                )
            }
            if (privacyOpen) {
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
            if (supportOpen) {
                SupportScreen(
                    session = session,
                    repository = repository,
                    onClose = { supportOpen = false },
                )
            }
            // В«РњРѕР№ РїСЂРѕС„РёР»СЊВ» вЂ” С‡РёСЃС‚С‹Р№ iOS-СЃР»Р°Р№Рґ Р±РµР· РЅР°Р»РѕР¶РµРЅРёСЏ СЃР»РѕС‘РІ.
            AnimatedVisibility(
                visible = myProfileOpen,
                enter = slideInHorizontally(
                    animationSpec = tween(260, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                ) { it },
                exit = slideOutHorizontally(
                    animationSpec = tween(240, easing = androidx.compose.animation.core.FastOutSlowInEasing),
                ) { it },
            ) {
                MyProfileScreen(
                    session = session,
                    repository = repository,
                    onClose = { myProfileOpen = false },
                    onAddStory = { myProfileOpen = false },
                    onOpenEditProfile = { editProfileOpen = true },
                    refreshKey = profileRefreshKey,
                    onOpenSecurity = {
                        // РџРµСЂРµС…РѕРґ РёР· РєР°РїСЃСѓР»С‹ В«рџ›ЎпёЏ Р—Р°С‰РёС‚Р° РђР»СЊС‚РЎРІСЏР·СЊ: Р’РєР»СЋС‡РµРЅР°В» РІ РЅР°СЃС‚СЂРѕР№РєРё Р·Р°С‰РёС‚С‹.
                        myProfileOpen = false
                        privacyOpen = true
                    },
                )
            }
            if (editProfileOpen) {
                EditProfileScreen(
                    session = session,
                    repository = repository,
                    onClose = { editProfileOpen = false },
                    onSaved = { profileRefreshKey++ },
                )
            }
        }
    }
}

data class ChatTarget(val code: String, val title: String)

private data class TabSpec(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector)
