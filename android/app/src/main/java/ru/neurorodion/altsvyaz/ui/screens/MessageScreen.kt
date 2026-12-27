package ru.neurorodion.altsvyaz.ui.screens

import android.content.Context
import android.net.Uri
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.draw.shadow
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.BorderStroke
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Reply
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.TextButton
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.neurorodion.altsvyaz.data.AntiScamGuard
import androidx.compose.material.icons.rounded.ContentCopy
import ru.neurorodion.altsvyaz.data.CryptoE2EE
import ru.neurorodion.altsvyaz.data.LocalStore
import ru.neurorodion.altsvyaz.data.Message
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.cleanDisplayName
import ru.neurorodion.altsvyaz.data.safeMessageText
import ru.neurorodion.altsvyaz.data.PrefsManager
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.AvatarViewerDialog
import ru.neurorodion.altsvyaz.net.RealtimeClient
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.TypingBubble
import ru.neurorodion.altsvyaz.ui.components.TypingDotsIndicator
import ru.neurorodion.altsvyaz.ui.components.E2eeFingerprintGrid
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.formatLastSeen
import ru.neurorodion.altsvyaz.ui.components.formatPresenceStatus
import ru.neurorodion.altsvyaz.ui.components.loadImageFromUri
import ru.neurorodion.altsvyaz.ui.ChatTarget
import ru.neurorodion.altsvyaz.DeviceUtils
import ru.neurorodion.altsvyaz.util.MessageSoundPlayer
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.BrandGradient
import ru.neurorodion.altsvyaz.ui.theme.CardBorder
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg
import java.io.File
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun MessageScreen(
    session: Session,
    repository: NetworkRepository,
    target: ChatTarget,
    peerKey: String = target.peerKey,
    peerUsername: String = target.peerUsername,
    peerTitle: String = target.title,
    peerAvatarUrl: String = target.peerAvatarUrl,
    peerIsOnline: Boolean = target.peerIsOnline,
    peerLastSeenTs: Long = target.peerLastSeenTs,
    onClose: () -> Unit,
    onOpenProfile: (ProfileData) -> Unit,
    channelAuthorMode: Boolean = session.channelAuthorMode,
    initialCallAudioOnly: Boolean? = null,
    onInitialCallConsumed: () -> Unit = {},
    typingPeers: Map<String, Long> = emptyMap(),
    /** Запуск нативного P2P WebRTC-звонка (экран звонка открывает MainApp). */
    onStartCall: (room: String, peerCode: String, title: String, avatarUrl: String, audioOnly: Boolean) -> Unit =
        { _, _, _, _, _ -> },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isChannel = target.code == "channel"
    val userChannelId = if (target.code.startsWith("userchannel:")) target.code.substringAfter("userchannel:").toLongOrNull() else null
    val isUserChannel = userChannelId != null
    // Чат с самим собой — «Избранное» (Заметки и файлы): открывается по своему userKey.
    val isSelf = !isChannel && !isUserChannel &&
        session.userKey.isNotBlank() && target.code == session.userKey
    val chatTitle = when {
        isSelf -> "Избранное"
        isChannel -> target.title.ifBlank { peerTitle }.ifBlank { "АльтСвязь · Новости" }
        isUserChannel -> cleanDisplayName(target.title.ifBlank { peerTitle }, "Канал")
        else -> cleanDisplayName(target.title.ifBlank { peerTitle }, "Пользователь")
    }
    val code = if (target.code.startsWith("userchannel:")) "" else target.code
    // Единый ключ локального кэша диалога (последние 50 сообщений + превью).
    val chatCacheKey = when {
        isChannel -> "channel"
        isUserChannel -> "userchannel:${userChannelId ?: 0L}"
        else -> LocalStore.dialogKey(code.ifBlank { target.code })
    }
    val cachedInit = remember(chatCacheKey, session.userKey) {
        try { LocalStore.loadMessages(context, session.userKey, chatCacheKey) } catch (_: Exception) { emptyList() }
    }
    fun Message.toUiMessage() = UiMessage(
        id = id,
        text = safeMessageText(text),
        mine = mine,
        nick = cleanDisplayName(senderNick, ""),
        created = created,
        attachmentB64 = attachmentB64,
        attachmentType = attachmentType,
        durationMs = durationMs,
        ttlSec = ttlSec,
        expiresAt = expiresAt,
        reaction = reaction,
        reactionBy = reactionBy,
    )
    // Единый нормализатор идентификатора собеседника: без @, в нижнем регистре.
    fun normPeerId(raw: String?): String = (raw ?: "").trim().removePrefix("@").trim().lowercase()

    // Какой чат сейчас открыт на экране — чтобы фоновая доставка не дублировала
    // уведомление по сообщению, которое пользователь и так читает.
    DisposableEffect(code) {
        if (code.isNotEmpty()) ru.neurorodion.altsvyaz.push.PushRuntime.activeChatCode = code
        onDispose {
            if (ru.neurorodion.altsvyaz.push.PushRuntime.activeChatCode == code) {
                ru.neurorodion.altsvyaz.push.PushRuntime.activeChatCode = null
            }
        }
    }

    val isOfficialChannel = isChannel
    // Владелец официального канала «АльтСвязь · Новости» (создатель приложения).
    // Не подписывается сам на себя и видит список подписчиков.
    val isOwner = session.isCreator || DeviceUtils.isCreator(session.username, session.displayName)
    // Публиковать посты в «АльтСвязь · Новости» может создатель (Родион / Родя / ник rod…)
    // либо любой пользователь с включённым «Режимом автора канала» в профиле канала.
    val canPostOfficial = isOfficialChannel && (
        isOwner ||
            channelAuthorMode ||
            session.channelAuthorMode
        )

    // Мгновенное открытие: кэшированные сообщения показываются на первом кадре (0 мс)
    // без спиннера, свежие с сервера тихо подгружаются в фоне.
    var messages by remember(chatCacheKey) { mutableStateOf(cachedInit.map { it.toUiMessage() }) }
    // Оптимистично добавленные исходящие сообщения (мгновенная отправка до ответа сервера).
    // Не затираются фоновым опросом /api/dm, пока сервер не подтвердил отправку.
    var pendingOptimistic by remember { mutableStateOf<List<UiMessage>>(emptyList()) }
    // Меню долгого нажатия на сообщение: действия «Ответить» / «Скопировать текст» / «Удалить».
    var actionMsg by remember { mutableStateOf<UiMessage?>(null) }
    // Шаг выбора удаления: «Удалить для всех» / «Удалить только у себя».
    var deleteChoiceFor by remember { mutableStateOf<UiMessage?>(null) }
    // Ответ на сообщение: цитата над строкой ввода.
    var replyTarget by remember { mutableStateOf<UiMessage?>(null) }
    // Владелец пользовательского канала (право «Удалить для всех» на его посты).
    var userChannelOwnerKey by remember { mutableStateOf("") }
    val actionSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val clipboardManager = LocalClipboardManager.current
    // Начальные значения — полный объект собеседника из списка чатов / поиска,
    // чтобы фото, ● в сети и «печатает...» были верными с первого кадра.
    var peerOnline by remember { mutableStateOf(peerIsOnline) }
    var peerOnlineLabel by remember { mutableStateOf("") }
    var peerGender by remember { mutableStateOf("") }
    // «печатает...» изолировано: состояние читает только шапка чата (ChatPeerStatusLine),
    // поэтому смена индикатора не перестраивает экран и не очищает список messages.
    val peerTypingState = remember { mutableStateOf(false) }
    val peerTypingTickState = remember { mutableStateOf(0) }
    fun markPeerTyping() {
        peerTypingState.value = true
        peerTypingTickState.value += 1
    }
    var peerBattery by remember { mutableStateOf(-1) }
    var peerLastSeen by remember { mutableStateOf(peerLastSeenTs) }
    var peerAvatarUrl by remember { mutableStateOf(peerAvatarUrl) }
    var peerVerified by remember { mutableStateOf(false) }
    var peerPublicKey by remember { mutableStateOf("") }
    var peerUserKey by remember { mutableStateOf(peerKey) }
    var peerUsername by remember { mutableStateOf(peerUsername.trim().removePrefix("@")) }
    var peerKeyWarning by remember { mutableStateOf(false) }
    // Собеседник определяется по ЛЮБОМУ идентификатору: peerKey (user_key/code)
    // ИЛИ @username без @ в нижнем регистре.
    val peerUsernameInitial = normPeerId(peerUsername)
    fun isPeerIdentifier(vararg candidates: String): Boolean {
        val keys = LinkedHashSet<String>()
        listOf(code, peerUserKey, peerKey, target.peerKey, target.code).forEach { raw ->
            val n = normPeerId(raw)
            if (n.isNotEmpty()) {
                keys.add(n)
                keys.add("@$n")
            }
        }
        val names = LinkedHashSet<String>()
        listOf(peerUsername, peerUsernameInitial, target.peerUsername).forEach { raw ->
            val n = normPeerId(raw)
            if (n.isNotEmpty()) names.add(n)
        }
        return candidates.any { raw ->
            val n = normPeerId(raw)
            if (n.isEmpty()) false else n in keys || n in names || "@$n" in keys
        }
    }
    // Мгновенный индикатор «печатает...» из общего WebSocket-состояния MainApp:
    // ключ собеседника ищем и по peerKey, и по username без @ в нижнем регистре.
    // Как только собеседник удалён из typingPeers (пришёл typing_stop/new_message) —
    // индикатор гаснет в тот же кадр на Main.immediate.
    LaunchedEffect(typingPeers, peerUserKey, peerUsername, code, peerKey) {
        if (isChannel || isUserChannel || isSelf) return@LaunchedEffect
        val nowMs = System.currentTimeMillis()
        val myKeys = listOf(code, peerUserKey, peerKey, target.peerKey, target.code, peerUsername, target.peerUsername)
            .map { normPeerId(it) }
            .filter { it.isNotEmpty() }
            .toSet()
        val active = typingPeers.any { (k, until) ->
            until > nowMs && normPeerId(k) in myKeys
        }
        withContext(Dispatchers.Main.immediate) {
            if (active) markPeerTyping()
            else if (peerTypingState.value) peerTypingState.value = false
        }
    }
    var e2eeCardOpen by remember { mutableStateOf(false) }
    // «Щит от мошенников»: локальный анализ входящих от незнакомцев (после расшифровки).
    val antiScamPeerId = code
    var scamVerdict by remember { mutableStateOf<AntiScamGuard.Verdict?>(null) }
    var scamBlocked by remember(antiScamPeerId) {
        mutableStateOf(antiScamPeerId.isNotBlank() && AntiScamGuard.isBlocked(context, antiScamPeerId))
    }
    var input by remember { mutableStateOf("") }
    var loading by remember(chatCacheKey) { mutableStateOf(cachedInit.isEmpty()) }
    var lastSoundMsgId by remember { mutableStateOf(-1L) }
    val chatIdForMute = target.code

    // Мгновенный индикатор «печатает...» по открытому WebSocket:
    // первая буква → отправка за 0 мс, далее повтор каждые 1200 мс,
    // очистка поля или отправка сообщения → сразу typing_stop.
    var lastTypingSentAtMs by remember { mutableStateOf(0L) }
    fun canSendTypingNow(): Boolean =
        !isChannel && !isUserChannel && !isSelf && code.isNotEmpty()
    fun sendTypingEvent(type: String) {
        if (!canSendTypingNow()) return
        try {
            val targetKey = peerKey.ifBlank { peerUserKey.ifBlank { code } }
            val targetUsername = peerUsername.trim().removePrefix("@")
            val sent = RealtimeClient.sendJson(org.json.JSONObject().apply {
                put("type", type)
                put("to", targetKey)
                put("to_username", targetUsername)
            })
            if (type == "typing") lastTypingSentAtMs = System.currentTimeMillis()
            // HTTP-резерв только при разрыве WebSocket — чтобы индикатор не пропал.
            if (!sent && type == "typing") {
                scope.launch {
                    try { repository.sendTyping(targetKey) } catch (_: Exception) { }
                    if (targetUsername.isNotBlank()) {
                        try { repository.sendTyping(targetUsername) } catch (_: Exception) { }
                    }
                }
            }
        } catch (_: Exception) { }
    }
    fun sendTypingNow() = sendTypingEvent("typing")
    fun sendTypingStop() = sendTypingEvent("typing_stop")

    // Фото-вложение
    var pendingImageB64 by remember { mutableStateOf("") }

    // ИИ-помощник над строкой ввода: 3 умных ответа + улучшение текста (вежливо / с юмором / кратко)
    var aiMenuOpen by remember { mutableStateOf(false) }
    var aiBusy by remember { mutableStateOf(false) }
    var aiSuggestBusy by remember { mutableStateOf(false) }
    var aiSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var aiError by remember { mutableStateOf("") }

    // Сгорающие сообщения: 0 — выкл., 10 — 10 сек, 60 — 1 минута.
    var ttlSec by remember { mutableStateOf(0) }
    // Живой тик для обратного отсчёта в пузырях сгорающих сообщений и автоудаления.
    var nowSec by remember { mutableStateOf(System.currentTimeMillis() / 1000.0) }
    // Усиленный щит от мошенников (тумблер в Настройках).
    var antiScamEnabled by remember { mutableStateOf(session.antiScamEnabled) }

    // Голосовая запись
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableStateOf(0) }
    var recordDotAlpha by remember { mutableStateOf(1f) }
    var recorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var recordingFile by remember { mutableStateOf<File?>(null) }

    // Режим записи: "voice" (🎤 Голосовое) ↔ "video_note" (📹 Видеокружочек)
    var recordMode by remember { mutableStateOf("voice") }
    var videoDialogOpen by remember { mutableStateOf(false) }

    // Уведомления канала (только читатели официального канала)
    var notificationsOn by remember { mutableStateOf(true) }
    // Подписка на официальный канал: только по явному нажатию «Подписаться».
    var channelSubscribed by remember { mutableStateOf(false) }
    var channelSubBusy by remember { mutableStateOf(false) }
    // Полноэкранный просмотр аватарки из шапки диалога.
    var avatarViewerOpen by remember { mutableStateOf(false) }

    // Живой счётчик участников сообщества / подписчиков канала
    var roomTotal by remember { mutableStateOf(0) }
    var roomOnline by remember { mutableStateOf(0) }
    LaunchedEffect(target.code) {
        if (isChannel) {
            // Открытие канала НЕ подписывает автоматически: показываем кнопку «Подписаться».
            try {
                val (st, ok) = repository.channelStatus()
                if (ok) {
                    channelSubscribed = st?.optBoolean("subscribed", false) == true
                    val subs = st?.optInt("subscribers", 0) ?: 0
                    if (subs > 0) roomTotal = subs
                }
            } catch (_: Exception) { }
            while (true) {
                try {
                    val (rm, ok) = repository.roomMembers("channel")
                    if (ok && rm != null) {
                        roomTotal = rm.totalCount
                        roomOnline = rm.onlineCount
                    }
                } catch (_: Exception) { }
                delay(2500)
            }
        }
    }

    fun toggleChannelSubscription() {
        if (channelSubBusy) return
        channelSubBusy = true
        val wantUnsubscribe = channelSubscribed
        scope.launch {
            try {
                val (resp, ok) = repository.subscribeChannel(unsubscribe = wantUnsubscribe)
                if (ok) {
                    channelSubscribed = resp?.optBoolean("subscribed", !wantUnsubscribe) ?: !wantUnsubscribe
                    val subs = resp?.optInt("subscribers", roomTotal) ?: roomTotal
                    if (subs > 0) roomTotal = subs
                    ChatsMemoryCache.channelSubscribed = channelSubscribed
                    Toast.makeText(
                        context,
                        if (channelSubscribed) "Вы подписались на «АльтСвязь · Новости»" else "Подписка отменена",
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    Toast.makeText(context, "Не удалось изменить подписку", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
            }
            channelSubBusy = false
        }
    }

    // Расшифровка текста личного сообщения: сырой шифротекст никогда не показываем.
    fun decryptForDisplay(raw: String, pk: String): String =
        ru.neurorodion.altsvyaz.data.CryptoManager.decryptForDisplay(
            context, session.userKey, pk, raw,
        )

    // Если публичный ключ собеседника только что обновился (переустановка/новый
    // телефон), локальная расшифровка не сойдётся по тегу GCM — автоматически
    // запрашиваем свежий ключ с GET /api/user/profile и расшифровываем заново.
    var peerKeyRefreshBusy by remember { mutableStateOf(false) }
    suspend fun refreshPeerPublicKey(): String {
        if (peerKeyRefreshBusy) return peerPublicKey
        peerKeyRefreshBusy = true
        return try {
            val lookupKey = peerUserKey.ifBlank { code }
            val prof = repository.userProfile(
                userKey = lookupKey,
                username = peerUsername,
            )
            val fresh = prof?.optString("public_key", "")?.trim().orEmpty()
            if (fresh.isNotBlank() && fresh != peerPublicKey) {
                val pid = peerUserKey.ifBlank { code }
                if (!isSelf && pid.isNotBlank()) {
                    if (CryptoE2EE.isPeerKeyChanged(context, pid, fresh)) {
                        peerKeyWarning = true
                    } else {
                        CryptoE2EE.rememberPeerKey(context, pid, fresh)
                    }
                }
                peerPublicKey = fresh
            }
            fresh
        } catch (_: Exception) {
            ""
        } finally {
            peerKeyRefreshBusy = false
        }
    }

    // Расшифровка входящего с автоматическим обновлением ключа собеседника:
    // проверка тега GCM происходит локально (CryptoManager), при неудаче —
    // один запрос свежего public_key с /api/user/profile и повторная расшифровка.
    suspend fun decryptIncoming(raw: String, keyHint: String = peerPublicKey): String {
        if (raw.isBlank()) return ""
        if (!ru.neurorodion.altsvyaz.data.CryptoManager.isEncrypted(raw)) return raw
        val key = keyHint.ifBlank { peerPublicKey }
        val first = if (key.isNotBlank()) {
            decryptForDisplay(raw, key)
        } else {
            ru.neurorodion.altsvyaz.data.CryptoManager.LOCKED_PLACEHOLDER
        }
        if (first != ru.neurorodion.altsvyaz.data.CryptoManager.LOCKED_PLACEHOLDER) return first
        val fresh = refreshPeerPublicKey()
        if (fresh.isBlank() || fresh == key) return first
        return decryptForDisplay(raw, fresh)
    }

    suspend fun loadUnpaused() {
        try {
            when {
                isChannel -> {
                    val (posts, _) = repository.channelPosts()
                    // Стартовый контент канала, если постов ещё меньше двух.
                    val starter = listOf(
                        UiMessage(
                            id = -101L,
                            text = "🚀 Добро пожаловать в АльтСвязь! Быстрый и защищённый мессенджер без привязки к номеру телефона: личные диалоги, голосовые и видеокружочки, аудио- и видеозвонки, а также встроенный ИИ-Напарник.",
                            mine = false,
                            nick = "АльтСвязь · Новости",
                            created = "",
                        ),
                        UiMessage(
                            id = -102L,
                            text = "🔒 Сквозное шифрование E2EE: ваши личные переписки защищены шифрованием ECDH + AES-256-GCM прямо на устройствах — доступ к тексту есть только у вас и собеседника.",
                            mine = false,
                            nick = "АльтСвязь · Новости",
                            created = "",
                        ),
                        UiMessage(
                            id = -103L,
                            text = "💡 Полезные советы: делитесь своим @username или QR-кодом из раздела «Настройки», чтобы друзья находили вас за секунду.",
                            mine = false,
                            nick = "АльтСвязь · Новости",
                            created = "",
                        ),
                    )
                    messages = if (posts.size < 2) starter else posts.map {
                        UiMessage(
                            id = it.id,
                            text = safeMessageText(it.text),
                            mine = false,
                            nick = "АльтСвязь · Новости",
                            created = "",
                            attachmentB64 = it.attachmentB64,
                            attachmentType = it.attachmentType,
                        )
                    }
                    loading = false
                }
                isUserChannel -> {
                    val ch = repository.channels().firstOrNull { it.id == userChannelId }
                    userChannelOwnerKey = ch?.ownerKey ?: ""
                    messages = ch?.posts?.map { UiMessage(it.id, safeMessageText(it.text), false, ch.title, "") } ?: emptyList()
                    loading = false
                }
                else -> {
                    // Таймаут защищает «Избранное» и личные чаты от бесконечного спиннера
                    // при медленном ответе сервера — экран всё равно откроется.
                    val (msgs, peer) = try {
                        kotlinx.coroutines.withTimeoutOrNull(8000) { repository.dmMessages(code) }
                            ?: (emptyList<Message>() to null)
                    } catch (_: Exception) {
                        emptyList<Message>() to null
                    }
                    // E2EE: гарантируем публикацию собственного ключа; peer_public_key
                    // подтягивается из ответа /api/dm.
                    try { repository.publishOwnKey(context) } catch (_: Exception) { }
                    val maxId = msgs.maxOfOrNull { it.id } ?: 0L
                    if (lastSoundMsgId > 0 && msgs.any { !it.mine && it.id > lastSoundMsgId }) {
                        MessageSoundPlayer.playIncoming(context, session, chatIdForMute)
                    }
                    if (lastSoundMsgId < 0) lastSoundMsgId = maxId else if (maxId > lastSoundMsgId) lastSoundMsgId = maxId
                    val pk = (peer?.get("public_key") as? String)?.ifBlank { peerPublicKey } ?: peerPublicKey
                    if (pk.isNotBlank()) peerPublicKey = pk
                    messages = msgs.map {
                        UiMessage(
                            it.id,
                            safeMessageText(decryptIncoming(it.text, pk)),
                            it.mine,
                            cleanDisplayName(it.senderNick, ""),
                            it.created,
                            it.attachmentB64,
                            it.attachmentType,
                            it.durationMs,
                            it.ttlSec,
                            it.expiresAt,
                            it.reaction,
                            it.reactionBy,
                        )
                    } + pendingOptimistic
                    if (peer != null) {
                        peerOnline = peer["is_online"] as? Boolean ?: false
                        peerOnlineLabel = peer["online_label"] as? String ?: ""
                        peerGender = (peer["gender"] as? String) ?: ""
                        if ((peer["peer_typing"] as? Boolean) == true || (peer["is_typing"] as? Boolean) == true) {
                            markPeerTyping()
                        }
                        peerBattery = peer["battery_pct"] as? Int ?: -1
                        // Единый числовой UTC timestamp в секундах: last_seen_ts, иначе last_seen_at.
                        peerLastSeen = (peer["last_seen_ts"] as? Number)?.toLong()?.takeIf { it > 0L }
                            ?: (peer["last_seen_at"] as? Number)?.toLong() ?: 0L
                        // Пустой ответ сервера не затирает фото/username/ключ,
                        // уже переданные из списка чатов или поиска.
                        val av = peer["avatar_url"] as? String ?: ""
                        if (av.isNotBlank()) peerAvatarUrl = av
                        peerVerified = (peer["verified"] as? Boolean ?: false) || (peer["is_verified"] as? Boolean ?: false)
                        peerPublicKey = (peer["public_key"] as? String) ?: ""
                        val uk = peer["user_key"] as? String ?: ""
                        if (uk.isNotBlank()) peerUserKey = uk
                        val un = (peer["username"] as? String ?: "").trim().removePrefix("@")
                        if (un.isNotBlank()) peerUsername = un
                    }
                    if (isSelf) {
                        peerUserKey = session.userKey
                        peerUsername = session.username
                    }
                    // TOFU (trusted_peer_keys): предупреждаем о смене ключа собеседника
                    if (!isSelf && peerPublicKey.isNotBlank()) {
                        val pid = peerUserKey.ifBlank { code }
                        if (CryptoE2EE.isPeerKeyChanged(context, pid, peerPublicKey)) {
                            peerKeyWarning = true
                        } else {
                            CryptoE2EE.rememberPeerKey(context, pid, peerPublicKey)
                        }
                    }
                    loading = false
                }
            }
        } catch (_: Exception) { loading = false }
    }

    fun sendMessage(
        text: String,
        imageB64: String = "",
        audioB64: String = "",
        durationMs: Int = 0,
        videoB64: String = "",
    ) {
        if (scamBlocked && !isChannel && !isUserChannel && !isSelf) return
        val trimmed = text.trim()
        if (trimmed.isBlank() && imageB64.isEmpty() && audioB64.isEmpty() && videoB64.isEmpty()) return
        // Сообщение отправлено — мгновенно снимаем «печатает...» у собеседника.
        sendTypingStop()
        val attachType = when {
            imageB64.isNotEmpty() -> "image"
            audioB64.isNotEmpty() -> "audio"
            videoB64.isNotEmpty() -> "video_note"
            else -> "text"
        }
        val attachmentB64 = when {
            imageB64.isNotEmpty() -> imageB64
            audioB64.isNotEmpty() -> audioB64
            videoB64.isNotEmpty() -> videoB64
            else -> ""
        }
        // Оптимистичная мгновенная вставка отправленного сообщения (без ожидания сервера).
        var optimisticId: Long? = null
        if (!isChannel && !isUserChannel && (trimmed.isNotBlank() || attachmentB64.isNotEmpty())) {
            val newId = -(System.currentTimeMillis() % 1_000_000_000L) - 1L
            optimisticId = newId
            val optimistic = UiMessage(
                id = newId,
                text = trimmed,
                mine = true,
                nick = session.displayName.ifBlank { session.username }.ifBlank { "Я" },
                created = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US).format(java.util.Date()),
                attachmentB64 = attachmentB64,
                attachmentType = attachType,
                durationMs = durationMs,
            )
            pendingOptimistic = pendingOptimistic + optimistic
            messages = messages + optimistic
        }
        fun dropOptimistic(id: Long?) {
            if (id == null) return
            pendingOptimistic = pendingOptimistic.filterNot { it.id == id }
            messages = messages.filterNot { it.id == id }
        }
        scope.launch {
            try {
                when {
                    isChannel -> {
                        val (resp, ok) = repository.sendChannelPost(trimmed, attachmentB64, attachType, durationMs)
                        if (!ok) {
                            val err = resp?.optString("error", "")?.ifBlank { null } ?: "Не удалось опубликовать пост"
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        } else {
                            delay(120)
                            loadUnpaused()
                        }
                    }
                    isUserChannel -> {
                        repository.sendChannelPost(trimmed)
                        delay(120)
                        loadUnpaused()
                    }
                    else -> {
                        // E2EE 100% личных сообщений (бесплатно для всех): текст шифруется
                        // на телефоне ключом собеседника ДО отправки — сервер хранит только шифротекст.
                        var pk = peerPublicKey
                        if (pk.isBlank()) {
                            // Первая попытка: публикуем свой ключ и подтягиваем свежий peer_public_key.
                            try { repository.publishOwnKey(context) } catch (_: Exception) { }
                            try {
                                val (_, peer2) = repository.dmMessages(code)
                                pk = (peer2?.get("public_key") as? String)?.trim() ?: ""
                                if (pk.isNotBlank()) peerPublicKey = pk
                            } catch (_: Exception) { }
                            if (pk.isBlank()) {
                                // Резерв: публичный ключ отдаёт и карточка пользователя.
                                try {
                                    val prof = repository.userProfile(
                                        userKey = peerUserKey,
                                        username = peerUsername,
                                    )
                                    pk = prof?.optString("public_key", "")?.trim() ?: ""
                                    if (pk.isNotBlank()) peerPublicKey = pk
                                } catch (_: Exception) { }
                            }
                        }
                        val wireText: String = when {
                            trimmed.isBlank() -> ""
                            ru.neurorodion.altsvyaz.data.CryptoManager.isEncrypted(trimmed) -> trimmed
                            else -> {
                                val enc = if (pk.isNotBlank()) {
                                    ru.neurorodion.altsvyaz.data.CryptoManager.encrypt(
                                        context, session.userKey, pk, trimmed,
                                    )
                                } else null
                                if (enc == null) {
                                    // Не отправляем личный текст открытым: ждём, пока собеседник
                                    // опубликует ключ (он публикуется автоматически при открытии чата).
                                    dropOptimistic(optimisticId)
                                    Toast.makeText(
                                        context,
                                        "Собеседник ещё не подключил шифрование. Попросите его открыть чат.",
                                        Toast.LENGTH_LONG,
                                    ).show()
                                    return@launch
                                }
                                enc
                            }
                        }
                        // Сгорающее сообщение: таймер применяется только к текстовым личным сообщениям.
                        val msgTtl = if (!isChannel && !isUserChannel && trimmed.isNotBlank()) ttlSec else 0
                        val (resp, ok) = repository.sendDm(code, wireText, attachmentB64, attachType, durationMs, msgTtl)
                        if (!ok) {
                            dropOptimistic(optimisticId)
                            val err = resp?.optString("error", "")?.ifBlank { null } ?: "Не удалось отправить сообщение"
                            Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                        } else {
                            if (msgTtl > 0) ttlSec = 0
                            val serverMsg = resp?.optJSONObject("message")
                            val realId = serverMsg?.optLong("id", 0L) ?: 0L
                            pendingOptimistic = pendingOptimistic.filterNot { it.id == optimisticId }
                            if (optimisticId != null && realId > 0L && serverMsg != null) {
                                val real = UiMessage(
                                    id = realId,
                                    text = decryptForDisplay(serverMsg.optString("text", wireText), pk),
                                    mine = true,
                                    nick = serverMsg.optString("sender_nick", session.displayName.ifBlank { session.username }),
                                    created = serverMsg.optString("created", ""),
                                    attachmentB64 = attachmentB64,
                                    attachmentType = attachType,
                                    durationMs = durationMs,
                                    ttlSec = msgTtl,
                                    expiresAt = serverMsg.optDouble("expires_at", 0.0),
                                )
                                messages = (messages.filterNot { it.id == optimisticId } + real).sortedBy { it.id }
                            } else {
                                dropOptimistic(optimisticId)
                                loadUnpaused()
                            }
                        }
                    }
                }
                if (!isChannel && !isUserChannel) {
                    MessageSoundPlayer.playOutgoing(context, session, chatIdForMute)
                }
            } catch (_: Exception) {
                dropOptimistic(optimisticId)
            }
        }
    }

    // ---------- Галерея (PickVisualMedia) ----------
    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val b64 = withContext(Dispatchers.IO) {
                        loadImageFromUri(context, uri)?.let { bmp ->
                            val maxDim = 720
                            val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat())
                            val resized = if (scale < 1f) {
                                android.graphics.Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
                            } else bmp
                            val out = java.io.ByteArrayOutputStream()
                            resized.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                            out.toByteArray().let { bytes ->
                                android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                            }
                        }
                    }
                    if (b64 != null && b64.isNotEmpty()) {
                        pendingImageB64 = b64
                    } else {
                        Toast.makeText(context, "Не удалось загрузить фото", Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(context, "Не удалось загрузить фото", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    // ---------- Голосовая запись (MediaRecorder) ----------
    fun startRecordingActual() {
        if (isUserChannel || (isOfficialChannel && !canPostOfficial)) return
        val file = File(context.cacheDir, "voice_${System.currentTimeMillis()}.m4a")
        recordingFile = file
        recordSeconds = 0
        recorder = null
        try {
            val rec = android.media.MediaRecorder()
            rec.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(file.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            isRecording = true
            scope.launch {
                while (isRecording) {
                    delay(1000)
                    recordSeconds++
                }
            }
            scope.launch {
                while (isRecording) {
                    recordDotAlpha = 1f
                    delay(450)
                    recordDotAlpha = 0.35f
                    delay(450)
                }
            }
        } catch (e: Exception) {
            Toast.makeText(context, "Запись голоса недоступна", Toast.LENGTH_LONG).show()
            recordingFile = null
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) startRecordingActual()
        else Toast.makeText(context, "Нужно разрешение на микрофон", Toast.LENGTH_LONG).show()
    }

    fun startRecording() {
        if (isUserChannel || (isOfficialChannel && !canPostOfficial)) return
        micPermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
    }

    // ---------- Видеокружочки (до 30 сек) ----------
    val videoPermissionLauncher = rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
    ) { perms ->
        val granted = perms[android.Manifest.permission.CAMERA] == true &&
            perms[android.Manifest.permission.RECORD_AUDIO] == true
        if (granted) {
            videoDialogOpen = true
        } else {
            Toast.makeText(context, "Нужны разрешения на камеру и микрофон", Toast.LENGTH_LONG).show()
        }
    }

    fun startVideoNote() {
        if (isUserChannel || (isOfficialChannel && !canPostOfficial)) return
        videoPermissionLauncher.launch(
            arrayOf(android.Manifest.permission.CAMERA, android.Manifest.permission.RECORD_AUDIO)
        )
    }

    // ---------- Аудио-/видеозвонок 1-на-1 (нативный P2P WebRTC через наш сервер) ----------
    var pendingCallAudioOnly by remember { mutableStateOf(true) }
    // Комната, к которой нужно присоединиться по нажатию на баббл приглашения.
    var pendingJoinRoom by remember { mutableStateOf("") }
    val isPersonalChat = !isChannel && !isUserChannel

    val callPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { perms ->
        val micOk = perms[android.Manifest.permission.RECORD_AUDIO] == true
        if (micOk) {
            val joinRoom = pendingJoinRoom
            pendingJoinRoom = ""
            val audioOnly = true
            val room = joinRoom.ifBlank {
                "AltSvyaz_" + java.util.UUID.randomUUID().toString().replace("-", "").take(12)
            }
            if (!isSelf) {
                // Обязательный сигнал входящего аудиозвонка собеседнику: POST /api/calls/invite.
                val callPeerKey = peerUserKey.ifBlank { code }
                val callPeerUsername = peerUsername.trim().removePrefix("@")
                scope.launch {
                    try {
                        repository.callInvite(
                            peer = code,
                            room = room,
                            audioOnly = true,
                            peerUsername = callPeerUsername,
                            peerKey = callPeerKey,
                            roomId = room,
                            callType = "audio",
                        )
                    } catch (_: Exception) { }
                }
                // Компактный баббл звонка в переписке: «📞 Аудиозвонок · время».
                sendMessage(callInviteText(true, room))
                // Открываем нативный экран звонка поверх приложения.
                onStartCall(room, callPeerKey, chatTitle, peerAvatarUrl, true)
            }
        } else {
            pendingJoinRoom = ""
            Toast.makeText(
                context,
                "Нужно разрешение на микрофон",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    fun startCall(audioOnly: Boolean) {
        if (!isPersonalChat || isSelf) return
        pendingJoinRoom = ""
        pendingCallAudioOnly = true
        callPermissionLauncher.launch(arrayOf(android.Manifest.permission.RECORD_AUDIO))
    }

    fun joinCallInvite(audioOnly: Boolean, room: String) {
        if (room.isBlank()) return
        pendingJoinRoom = room
        pendingCallAudioOnly = true
        callPermissionLauncher.launch(arrayOf(android.Manifest.permission.RECORD_AUDIO))
    }

    // Звонок, инициированный из профиля собеседника: только аудиорежим.
    LaunchedEffect(initialCallAudioOnly) {
        if (initialCallAudioOnly != null) {
            onInitialCallConsumed()
            if (isPersonalChat) startCall(true)
        }
    }

    fun stopRecordingAndSend() {
        isRecording = false
        val rec = recorder
        val file = recordingFile
        recorder = null
        recordingFile = null
        try { rec?.stop() } catch (_: Exception) { }
        try { rec?.release() } catch (_: Exception) { }
        val seconds = recordSeconds
        if (file != null && file.exists() && file.length() > 0 && seconds >= 1) {
            try {
                val b64 = android.util.Base64.encodeToString(file.readBytes(), android.util.Base64.NO_WRAP)
                try { file.delete() } catch (_: Exception) { }
                sendMessage("", "", b64, seconds * 1000)
            } catch (_: Exception) {
                try { file.delete() } catch (_: Exception) { }
            }
        } else {
            try { file?.delete() } catch (_: Exception) { }
            recordingFile = null
        }
    }

    fun cancelRecording() {
        isRecording = false
        val rec = recorder
        val file = recordingFile
        recorder = null
        recordingFile = null
        try { rec?.stop() } catch (_: Exception) { }
        try { rec?.release() } catch (_: Exception) { }
        try { file?.delete() } catch (_: Exception) { }
    }

    // ---------- ИИ-помощник в чате (/api/ai) ----------
    fun buildTranscript(): String = messages
        .filter { it.text.isNotBlank() || it.attachmentType != "text" }
        .takeLast(16)
        .joinToString("\n") { m ->
            val who = if (m.mine) "Я" else m.nick.ifBlank { target.title }
            val body = if (m.attachmentType == "image" && m.text.isBlank()) "[фото]"
                else if (m.attachmentType == "audio" && m.text.isBlank()) "[голосовое сообщение]"
                else if (m.attachmentType == "video_note" && m.text.isBlank()) "[видеосообщение]"
                else m.text
            "$who: $body"
        }

    // 3 готовых умных ответа по последним сообщениям диалога.
    fun loadAiSuggestions() {
        if (aiSuggestBusy) return
        val transcript = buildTranscript()
        if (transcript.isBlank()) {
            aiSuggestions = emptyList()
            aiError = "В чате пока нет сообщений"
            return
        }
        aiSuggestBusy = true
        aiError = ""
        aiSuggestions = emptyList()
        scope.launch {
            try {
                val (resp, ok) = repository.aiAssist("suggest3", transcript)
                val parsed = mutableListOf<String>()
                val arr = resp?.optJSONArray("variants")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val t = arr.optString(i, "").trim()
                        if (t.isNotEmpty() && t !in parsed) parsed.add(t)
                    }
                }
                if (parsed.isEmpty()) {
                    val result = resp?.optString("result", "")?.trim() ?: ""
                    if (result.isNotBlank()) {
                        result.split("\n").map { it.trim().trimStart('1', '2', '3', '.', ')', '-', ' ') }
                            .filter { it.isNotBlank() }.distinct().take(3).forEach { parsed.add(it) }
                    }
                }
                if (ok && parsed.isNotEmpty()) {
                    aiSuggestions = parsed.take(3)
                } else {
                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "ИИ не ответил"
                    aiError = err
                }
            } catch (_: Exception) {
                aiError = "ИИ недоступен"
            }
            aiSuggestBusy = false
        }
    }

    // Улучшение набранного текста в 1 тап: вежливо / с юмором / кратко.
    fun runAiImprove(style: String) {
        if (aiBusy) return
        val payload = input.trim()
        if (payload.isBlank()) {
            Toast.makeText(context, "Сначала напишите текст сообщения", Toast.LENGTH_SHORT).show()
            return
        }
        aiBusy = true
        aiError = ""
        scope.launch {
            try {
                val (resp, ok) = repository.aiAssist("improve", payload, style = style)
                val result = resp?.optString("result", "")?.trim() ?: ""
                if (ok && result.isNotBlank()) {
                    input = result
                    aiMenuOpen = false
                    val styleLabel = when (style) {
                        "polite" -> "вежливо"
                        "humor" -> "с юмором"
                        "short" -> "кратко"
                        else -> "готово"
                    }
                    Toast.makeText(context, "Текст улучшен ($styleLabel) — проверьте в поле ввода", Toast.LENGTH_SHORT).show()
                } else {
                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "ИИ не ответил"
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "ИИ недоступен", Toast.LENGTH_SHORT).show()
            }
            aiBusy = false
        }
    }

    fun runAiAction(action: String) {
        if (aiBusy) return
        val transcript = buildTranscript()
        val payload = when (action) {
            "improve" -> input.trim()
            else -> transcript
        }
        if (payload.isBlank()) {
            Toast.makeText(
                context,
                if (action == "improve") "Сначала напишите текст сообщения" else "В чате пока нет сообщений",
                Toast.LENGTH_SHORT,
            ).show()
            return
        }
        aiMenuOpen = false
        aiBusy = true
        scope.launch {
            try {
                val (resp, ok) = repository.aiAssist(action, payload)
                val result = resp?.optString("result", "")?.trim() ?: ""
                if (ok && result.isNotBlank()) {
                    input = result
                    Toast.makeText(context, "Готово — проверьте текст в поле ввода", Toast.LENGTH_SHORT).show()
                } else {
                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "ИИ не ответил"
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "ИИ недоступен", Toast.LENGTH_SHORT).show()
            }
            aiBusy = false
        }
    }

    // Живой тик статуса присутствия — пересчёт «был(а) X мин назад» от текущего
    // времени устройства по единому formatPresenceStatus.
    var presenceTick by remember { mutableStateOf(0L) }

    // Свежий last_seen_ts сразу при открытии переписки и далее каждые 5 секунд:
    // статус в шапке чата всегда совпадает с профилем собеседника и списком чатов.
    LaunchedEffect(code, isChannel, isUserChannel, isSelf) {
        if (isChannel || isUserChannel || isSelf || code.isBlank()) return@LaunchedEffect
        while (true) {
            try {
                val (_, peer) = repository.dmMessages(code)
                if (peer != null) {
                    peerOnline = peer["is_online"] as? Boolean ?: false
                    peerGender = (peer["gender"] as? String) ?: peerGender
                    if ((peer["peer_typing"] as? Boolean) == true || (peer["is_typing"] as? Boolean) == true) {
                        markPeerTyping()
                    }
                    val ts = (peer["last_seen_ts"] as? Number)?.toLong()?.takeIf { it > 0L }
                        ?: (peer["last_seen_at"] as? Number)?.toLong()
                    if (ts != null && ts > 0L) peerLastSeen = ts
                    // Фото и @username подтягиваем из статуса, если они ещё не заданы.
                    val av = peer["avatar_url"] as? String ?: ""
                    if (av.isNotBlank()) peerAvatarUrl = av
                    val uk = peer["user_key"] as? String ?: ""
                    if (uk.isNotBlank()) peerUserKey = uk
                    val un = (peer["username"] as? String ?: "").trim().removePrefix("@")
                    if (un.isNotBlank()) peerUsername = un
                }
            } catch (_: Exception) { }
            presenceTick++
            delay(5000)
        }
    }

    LaunchedEffect(Unit) {
        // E2EE: при открытии любого личного чата публикуем публичный ключ устройства
        // и подтягиваем актуальный peer_public_key собеседника (в loadUnpaused).
        if (!isChannel && !isUserChannel) {
            try { repository.publishOwnKey(context) } catch (_: Exception) { }
        }
        loadUnpaused()
        if (!isChannel && !isUserChannel && session.showBattery && code.isNotEmpty()) {
            scope.launch {
                try { repository.ping(DeviceUtils.batteryPct(context), code) } catch (_: Exception) { }
            }
        }
        var presenceTick = 0
        while (true) {
            // В личном диалоге опрашиваем чаще (3 сек), чтобы статус «в сети» и
            // «✍️ печатает...» (TTL 4 сек) были по-настоящему живыми.
            delay(if (isChannel || isUserChannel) 8000 else 3000)
            presenceTick++
            val inForeground = try {
                androidx.lifecycle.ProcessLifecycleOwner.get().lifecycle.currentState
                    .isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            } catch (_: Exception) { true }
            // Не держим статус «в сети», пока приложение свёрнуто.
            if (inForeground && presenceTick % 4 == 0) {
                try { repository.presencePing() } catch (_: Exception) { }
            }
            loadUnpaused()
            if (inForeground && !isChannel && !isUserChannel && session.showBattery && code.isNotEmpty() && presenceTick % 3 == 0) {
                try { repository.ping(DeviceUtils.batteryPct(context), code) } catch (_: Exception) { }
            }
        }
    }

    // Кэшируем последние 50 сообщений диалога и превью для списка чатов:
    // при следующем открытии чат показывается мгновенно (0 мс), без спиннера.
    LaunchedEffect(messages, loading, chatCacheKey) {
        if (loading) return@LaunchedEffect
        try {
            val positive = messages.filter { it.id > 0L }
            if (positive.isNotEmpty()) {
                LocalStore.saveMessages(
                    context,
                    session.userKey,
                    chatCacheKey,
                    positive.map {
                        Message(
                            id = it.id,
                            text = safeMessageText(it.text),
                            mine = it.mine,
                            senderNick = it.nick,
                            created = it.created,
                            attachmentB64 = it.attachmentB64,
                            attachmentType = it.attachmentType,
                            durationMs = it.durationMs,
                            ttlSec = it.ttlSec,
                            expiresAt = it.expiresAt,
                            reaction = it.reaction,
                            reactionBy = it.reactionBy,
                        )
                    },
                )
                val last = positive.last()
                val preview = when {
                    last.text.isNotBlank() -> last.text
                    last.attachmentType == "image" -> "📷 Фото"
                    last.attachmentType == "audio" -> "🎤 Голосовое сообщение"
                    last.attachmentType == "video_note" -> "⭕ Видеосообщение"
                    else -> ""
                }
                if (preview.isNotBlank()) LocalStore.savePreview(context, session.userKey, chatCacheKey, preview)
            }
        } catch (_: Exception) { }
    }

    // Имя текущей комнаты для серверных событий удаления (message_deleted).
    val realtimeRoom = when {
        isChannel -> "channel"
        isUserChannel -> "userchannel:${userChannelId ?: 0L}"
        else -> "dm"
    }
    // WebSocket: мгновенная доставка новых сообщений (<100 мс), статуса «печатает...»
    // и удаления сообщений (message_deleted) — баббл исчезает у обоих участников сразу.
    LaunchedEffect(target.code, isChannel, isUserChannel) {
        try {
            RealtimeClient.events.collect { ev ->
                when (ev.type) {
                    "message_deleted" -> {
                        val mid = ev.json.optLong("message_id", ev.json.optLong("id", 0L))
                        val evRoom = ev.json.optString("room", "")
                        if (mid > 0L && (evRoom.isBlank() || evRoom == realtimeRoom)) {
                            messages = messages.filterNot { it.id == mid }
                            if (replyTarget?.id == mid) replyTarget = null
                        }
                    }
                    "new_message", "message" -> {
                        if (isChannel || isUserChannel || code.isBlank()) return@collect
                        val m = ev.json.optJSONObject("message") ?: return@collect
                        val peerField = ev.json.optString("peer", "")
                        val senderKey = m.optString("user_key", "")
                        val senderUsername = m.optString("username", "")
                            .ifBlank { m.optString("sender_username", "") }
                            .ifBlank { ev.json.optString("from_username", "") }
                        val myKey = session.userKey
                        val mineMsg = senderKey == myKey
                        // Сравниваем собеседника по любому идентификатору: peerKey ИЛИ @username.
                        val relevant = if (mineMsg) {
                            isPeerIdentifier(peerField, code)
                        } else {
                            isPeerIdentifier(peerField, senderKey, senderUsername, m.optString("code", ""))
                        }
                        if (!relevant) return@collect
                        // Пришло сообщение — «печатает...» сразу снимаем в том же кадре
                        // на Main.immediate (индикатор исчезает < 16 мс).
                        if (!mineMsg) {
                            withContext(Dispatchers.Main.immediate) {
                                peerTypingState.value = false
                            }
                        }
                        val mid = m.optLong("id", 0L)
                        if (mid <= 0L || messages.any { it.id == mid }) return@collect
                        val mine = senderKey == myKey
                        val fresh = UiMessage(
                            id = mid,
                            text = safeMessageText(decryptIncoming(m.optString("text", ""))),
                            mine = mine,
                            nick = cleanDisplayName(m.optString("sender_nick", ""), ""),
                            created = m.optString("created", ""),
                            attachmentB64 = m.optString("attachment_b64", ""),
                            attachmentType = m.optString("attachment_type", "text").ifEmpty { "text" },
                            durationMs = m.optInt("duration_ms", 0),
                            ttlSec = m.optInt("ttl_sec", 0),
                            expiresAt = m.optDouble("expires_at", 0.0),
                            reaction = m.optString("reaction", ""),
                            reactionBy = m.optString("reaction_by", ""),
                        )
                        messages = (messages + fresh).sortedBy { it.id }
                        if (!mine) {
                            try { MessageSoundPlayer.playIncoming(context, session, chatIdForMute) } catch (_: Exception) { }
                        }
                    }
                    "typing" -> {
                        if (isChannel || isUserChannel) return@collect
                        val from = ev.json.optString("from", "")
                        val fromKey = ev.json.optString("from_key", from)
                        val fromUsername = ev.json.optString("from_username", "")
                        val fromCode = ev.json.optString("from_code", "")
                        val myKey = session.userKey
                        val myUsername = normPeerId(session.username)
                        val isSelfEvent = fromKey == myKey || from == myKey ||
                            (fromUsername.isNotBlank() && normPeerId(fromUsername) == myUsername)
                        if (!isSelfEvent && !isChannel &&
                            isPeerIdentifier(from, fromKey, fromUsername, fromCode)
                        ) {
                            // «печатает...» держится 4 секунды и не затирается опросом онлайна.
                            markPeerTyping()
                        }
                    }
                    "typing_stop" -> {
                        if (isChannel || isUserChannel) return@collect
                        val from = ev.json.optString("from", "")
                        val fromKey = ev.json.optString("from_key", from)
                        val fromUsername = ev.json.optString("from_username", "")
                        val fromCode = ev.json.optString("from_code", "")
                        val myKey = session.userKey
                        val myUsername = normPeerId(session.username)
                        val isSelfEvent = fromKey == myKey || from == myKey ||
                            (fromUsername.isNotBlank() && normPeerId(fromUsername) == myUsername)
                        if (!isSelfEvent &&
                            isPeerIdentifier(from, fromKey, fromUsername, fromCode)
                        ) {
                            withContext(Dispatchers.Main.immediate) {
                                peerTypingState.value = false
                            }
                        }
                    }
                }
            }
        } catch (_: Exception) { }
    }

    // Быстрый резервный синхрон новых сообщений открытого чата: раз в 1 секунду (since_id).
    LaunchedEffect(code, isChannel, isUserChannel) {
        if (isChannel || isUserChannel || code.isBlank()) return@LaunchedEffect
        while (true) {
            delay(1000)
            try {
                val since = messages.maxOfOrNull { it.id } ?: 0L
                if (since <= 0L) continue
                val fresh = repository.dmMessagesSince(code, since)
                if (fresh.isNotEmpty()) {
                    val existing = messages.map { it.id }.toSet()
                    val toAdd = mutableListOf<UiMessage>()
                    for (m in fresh) {
                        if (m.id in existing) continue
                        toAdd.add(
                            UiMessage(
                                id = m.id,
                                text = safeMessageText(decryptIncoming(m.text)),
                                mine = m.mine,
                                nick = cleanDisplayName(m.senderNick, ""),
                                created = m.created,
                                attachmentB64 = m.attachmentB64,
                                attachmentType = m.attachmentType,
                                durationMs = m.durationMs,
                                ttlSec = m.ttlSec,
                                expiresAt = m.expiresAt,
                                reaction = m.reaction,
                                reactionBy = m.reactionBy,
                            )
                        )
                    }
                    if (toAdd.isNotEmpty()) {
                        messages = (messages + toAdd).sortedBy { it.id }
                        if (toAdd.any { !it.mine }) {
                            try { MessageSoundPlayer.playIncoming(context, session, chatIdForMute) } catch (_: Exception) { }
                        }
                    }
                }
            } catch (_: Exception) { }
        }
    }

    // Живой индикатор «печатает...»: только через открытый WebSocket.
    // Первый сигнал уходит мгновенно из onValueChange (0 мс), здесь —
    // повтор каждые 1200 мс, пока поле непустое.
    LaunchedEffect(input.isNotBlank()) {
        if (input.isBlank() || !canSendTypingNow()) return@LaunchedEffect
        // Программная вставка текста (например, подсказка ИИ) тоже сигналит сразу.
        if (System.currentTimeMillis() - lastTypingSentAtMs > 200L) sendTypingNow()
        while (true) {
            delay(1200)
            sendTypingNow()
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            // Ушли из чата во время набора — сразу снимаем индикатор у собеседника.
            if (canSendTypingNow()) sendTypingStop()
        }
    }

    // «Усиленный щит от мошенников и фишинга» (тумблер в Настройках → Конфиденциальность
    // и безопасность): проверяем входящие ссылки и попытки выманить коды/деньги.
    // Работает локально и после E2EE-расшифровки — сервер и сеть не задействованы.
    LaunchedEffect(messages, isChannel, isUserChannel, isSelf, scamBlocked, antiScamEnabled) {
        if (!antiScamEnabled) {
            scamVerdict = null
            return@LaunchedEffect
        }
        if (scamVerdict != null || scamBlocked) return@LaunchedEffect
        if (isChannel || isUserChannel || isSelf) return@LaunchedEffect
        if (messages.isEmpty()) return@LaunchedEffect
        var combined = AntiScamGuard.Verdict()
        messages.filter { !it.mine && it.text.isNotBlank() }.takeLast(30).forEach { msg ->
            val v = AntiScamGuard.analyze(msg.text)
            if (v.suspicious) combined = combined.mergedWith(v)
        }
        if (combined.suspicious) scamVerdict = combined
    }

    // Сгорающие сообщения: живой обратный отсчёт + автоудаление с экрана после истечения TTL.
    // Сервер также удаляет такие сообщения из БД (GET /api/dm чистит истёкшие).
    LaunchedEffect(isChannel, isUserChannel) {
        if (isChannel || isUserChannel) return@LaunchedEffect
        while (true) {
            delay(500)
            val now = System.currentTimeMillis() / 1000.0
            nowSec = now
            val alive = messages.filter { it.expiresAt <= 0.0 || it.expiresAt > now }
            if (alive.size != messages.size) messages = alive
        }
    }

    // Реакции по двойному тапу: ❤️ → 🔥 → 👍 → 😂 → снять (оптимистично + синхронизация с сервером).
    fun reactTo(msg: UiMessage, emoji: String) {
        if (emoji.isBlank()) return
        val next = if (msg.reaction == emoji) "" else emoji
        messages = messages.map {
            if (it.id == msg.id) it.copy(reaction = next, reactionBy = if (next.isEmpty()) "" else session.userKey) else it
        }
        if (msg.id <= 0) return
        scope.launch {
            try {
                val (resp, ok) = repository.reactMessage(msg.id, emoji)
                if (ok && resp != null) {
                    val r = resp.optString("reaction", "")
                    val by = resp.optString("reaction_by", "")
                    messages = messages.map { if (it.id == msg.id) it.copy(reaction = r, reactionBy = by) else it }
                }
            } catch (_: Exception) { }
        }
    }

    // ---------- Действия с сообщением (долгое нажатие): ответ, копирование, удаление ----------
    val currentRoom: String = when {
        isChannel -> "channel"
        isUserChannel -> "userchannel:${userChannelId ?: 0L}"
        else -> "dm"
    }

    fun canDeleteForAll(msg: UiMessage): Boolean = when {
        // Официальный канал: пост вправе удалить владелец / автор канала.
        isChannel -> canPostOfficial || isOwner
        // Пользовательский канал: только его владелец.
        isUserChannel -> userChannelOwnerKey.isNotBlank() && userChannelOwnerKey == session.userKey
        // Личка / «Избранное»: только собственное сообщение.
        else -> msg.mine
    }

    fun copyMessageText(text: String) {
        try {
            clipboardManager.setText(AnnotatedString(text))
            Toast.makeText(context, "Текст скопирован", Toast.LENGTH_SHORT).show()
        } catch (_: Exception) { }
    }

    fun removeMessageLocally(msg: UiMessage) {
        messages = messages.filterNot { it.id == msg.id }
        if (replyTarget?.id == msg.id) replyTarget = null
    }

    fun deleteMessageFor(msg: UiMessage, deleteScope: String) {
        actionMsg = null
        deleteChoiceFor = null
        // Мгновенно убираем баббл из списка — без ожидания ответа сервера.
        removeMessageLocally(msg)
        // Стартовые посты канала и оптимистичные отправления (id <= 0) — только локально.
        if (msg.id <= 0L) return
        scope.launch {
            try {
                val (resp, ok) = repository.deleteMessage(
                    messageId = msg.id,
                    scope = deleteScope,
                    room = currentRoom,
                    peer = if (isChannel || isUserChannel) "" else code,
                )
                if (!ok) {
                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "Не удалось удалить сообщение"
                    Toast.makeText(context, err, Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
            }
        }
    }

    /** Текст с цитатой, если пользователь выбрал «Ответить». */
    fun withReply(text: String): String {
        val r = replyTarget ?: return text
        val quote = r.text.trim().replace('\n', ' ').take(120)
        val author = r.nick.ifBlank { if (r.mine) "Вы" else "Собеседник" }
        return "↪ Ответ $author: «$quote»\n$text"
    }

    BackHandler(enabled = true) { onClose() }

    // ---------- Профиль ----------
    fun openProfile() {
        val statusText = when {
            isChannel || isUserChannel -> ""
            peerTypingState.value -> "печатает..."
            else -> formatPresenceStatus(peerOnline, peerLastSeen, peerGender)
        }
        // Человеческий @username с сервера; технический PA-XXXX не показываем.
        val humanPeer = ru.neurorodion.altsvyaz.ui.components.humanUsername(peerUsername)
        val isRealCreator = !isChannel && !isUserChannel && DeviceUtils.isCreator(humanPeer)
        val data = ProfileData(
            title = target.title,
            subtitle = when {
                isChannel -> "Канал"
                isUserChannel -> "Канал"
                humanPeer.isNotBlank() -> "@$humanPeer"
                else -> ""
            },
            isChannel = isChannel || isUserChannel,
            official = isChannel,
            seed = target.title,
            bitmap = if (!isChannel && !isUserChannel) decodeBase64Image(peerAvatarUrl) else null,
            status = statusText,
            description = if (isChannel) "Официальный канал обновлений" else "",
            creator = !isSelf && isRealCreator,
            // У «Избранного» синей галочки нет: она остаётся у «Поддержки»,
            // канала «АльтСвязь · Новости» и верифицированных людей.
            verified = !isSelf && (isChannel || peerVerified || isRealCreator),
            owner = isChannel && isOwner,
            chatId = target.code,
            membersCount = roomTotal,
            onlineCount = roomOnline,
            e2ee = !isChannel && !isUserChannel && peerPublicKey.isNotBlank(),
            e2eeFingerprint = if (!isChannel && !isUserChannel && peerPublicKey.isNotBlank()) {
                CryptoE2EE.fingerprint(context, session.userKey, peerPublicKey)
            } else "",
            e2eeSymbols = if (!isChannel && !isUserChannel && peerPublicKey.isNotBlank()) {
                CryptoE2EE.verificationSymbols(context, session.userKey, peerPublicKey)
            } else emptyList(),
            username = if (isChannel || isUserChannel) "" else humanPeer,
            isOnline = !isChannel && !isUserChannel && peerOnline,
            lastSeenAt = if (isChannel || isUserChannel) 0L else peerLastSeen,
        )
        onOpenProfile(data)
    }

    // Строгий инженерный экран E2EE: моноширинный отпечаток, копирование и параметры защиты.
    if (e2eeCardOpen) {
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        val fp = remember(peerPublicKey, session.userKey) {
            CryptoE2EE.fingerprint(context, session.userKey, peerPublicKey)
        }
        val symbols = remember(peerPublicKey, session.userKey) {
            CryptoE2EE.verificationSymbols(context, session.userKey, peerPublicKey)
        }
        val fpRaw = fp.uppercase().replace(" ", "").replace("-", "")
        val fpGroups = if (fpRaw.isBlank()) "—" else fpRaw.chunked(4).take(4).joinToString(" ")
        androidx.compose.ui.window.Dialog(onDismissRequest = { e2eeCardOpen = false }) {
            Surface(
                color = Paper,
                shape = RoundedCornerShape(22.dp),
                shadowElevation = 8.dp,
                border = BorderStroke(0.6.dp, CardBorder),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(RoyalBlue.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Шифрование E2EE",
                                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                                color = InkMain,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                if (fp.isBlank()) "Ожидание ключа собеседника" else "Включено · ECDH P-256 + AES-256-GCM",
                                style = AltType.Caption,
                                color = if (fp.isBlank()) Color(0xFFB45309) else Color(0xFF16A34A),
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    E2eeFingerprintGrid(fingerprint = fp, symbols = symbols)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "ОТПЕЧАТОК КЛЮЧЕЙ ПАРЫ",
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                        letterSpacing = 0.8.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            fpGroups,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 17.sp,
                            color = InkMain,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(fpRaw))
                                Toast.makeText(context, "Отпечаток скопирован", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Скопировать отпечаток", tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        }
                    }
                    if (symbols.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Символы проверки: " + symbols.joinToString("  "),
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Протокол", "ECDH P-256 + AES-256-GCM")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Резервная копия", "PBKDF2-SHA256")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Антифрод-фильтр", if (session.antiScamEnabled) "Включён" else "Выключен")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Код-пароль на вход", if (session.pinEnabled) "Включён" else "Выключен")
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (fp.isBlank()) "Ключ собеседника ещё не получен."
                        else "Сверьте отпечаток с собеседником по другому каналу связи.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    TextButton(onClick = { e2eeCardOpen = false }, modifier = Modifier.align(Alignment.End)) {
                        Text("Закрыть", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // Круглый видоискатель для записи видеокружочка (до 30 сек).
    if (videoDialogOpen) {
        VideoNoteRecorderDialog(
            onCancel = { videoDialogOpen = false },
            onFinished = { file, secs ->
                videoDialogOpen = false
                scope.launch {
                    try {
                        val bytes = withContext(Dispatchers.IO) { file.readBytes() }
                        try { file.delete() } catch (_: Exception) { }
                        if (bytes.isNotEmpty()) {
                            val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
                            if (b64.length > 3900000) {
                                Toast.makeText(context, "Видео слишком большое — попробуйте короче", Toast.LENGTH_LONG).show()
                            } else {
                                sendMessage("", durationMs = secs * 1000, videoB64 = b64)
                            }
                        }
                    } catch (_: Exception) {
                        Toast.makeText(context, "Не удалось отправить видеосообщение", Toast.LENGTH_SHORT).show()
                    }
                }
            },
        )
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Paper).statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onClose) {
                        Icon(
                            Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Назад",
                            tint = InkMain,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { openProfile() }
                            .padding(end = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Чистая шапка: круглая аватарка; тап по шапке открывает профиль собеседника.
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { openProfile() },
                        ) {
                            if (isChannel) {
                                BrandAvatar(kind = BrandKind.CHANNEL, size = 40, modifier = Modifier.size(40.dp))
                            } else {
                                AvatarCircle(
                                    seed = chatTitle,
                                    size = 40,
                                    isChannel = isUserChannel,
                                    showOnline = peerOnline && !isChannel && !isUserChannel && !isSelf,
                                    bitmap = decodeBase64Image(peerAvatarUrl),
                                    modifier = Modifier.size(40.dp),
                                )
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    chatTitle,
                                    style = AltType.ItemTitle.copy(fontSize = 17.sp),
                                    color = InkMain,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                            }
                            if (isChannel || isUserChannel) {
                                val roomSubtitle = when {
                                    isChannel && roomTotal > 0 -> "$roomTotal подписчиков"
                                    else -> "Канал"
                                }
                                Text(
                                    roomSubtitle,
                                    style = AltType.Caption,
                                    color = Color(0xFF64748B),
                                    maxLines = 1,
                                )
                            } else if (isSelf) {
                                Text(
                                    "Заметки и файлы",
                                    style = AltType.Caption,
                                    color = Color(0xFF64748B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                ChatPeerStatusLine(
                                    typing = peerTypingState,
                                    typingTick = peerTypingTickState,
                                    peerOnline = peerOnline,
                                    peerLastSeen = peerLastSeen,
                                    peerGender = peerGender,
                                    presenceTick = presenceTick,
                                    showLock = false,
                                )
                            }
                        }
                    }
                    if (isPersonalChat && !isSelf) {
                        IconButton(onClick = { startCall(true) }, modifier = Modifier.size(40.dp)) {
                            Icon(
                                Icons.Rounded.Call,
                                contentDescription = "Аудиозвонок",
                                tint = RoyalBlue,
                                modifier = Modifier.size(21.dp),
                            )
                        }
                    }
                }
                HorizontalDivider(color = Hairline, thickness = 0.5.dp)
            }
        },
        bottomBar = {
            if (scamBlocked && !isChannel && !isUserChannel && !isSelf) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Background)
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Surface(
                        color = Color(0xFFFEF2F2),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "🚫 Пользователь заблокирован",
                                style = AltType.Body,
                                color = Color(0xFF991B1B),
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = {
                                AntiScamGuard.unblock(context, antiScamPeerId)
                                scamBlocked = false
                                scamVerdict = null
                                Toast.makeText(context, "Пользователь разблокирован", Toast.LENGTH_SHORT).show()
                            }) {
                                Text("Разблокировать", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, style = AltType.Caption)
                            }
                        }
                    }
                }
            } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Background)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                if (isRecording) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(Color(0xFFEF4444).copy(alpha = recordDotAlpha), CircleShape),
                        )
                        Spacer(Modifier.size(10.dp))
                        Text(
                            formatSeconds(recordSeconds),
                            color = InkMain,
                            style = AltType.ItemTitle,
                        )
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = { cancelRecording() }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Отмена", tint = InkSecondary)
                        }
                        IconButton(onClick = { stopRecordingAndSend() }) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Отправить", tint = RoyalBlue)
                        }
                    }
                } else if (isOfficialChannel && !canPostOfficial && !isOwner) {
                    if (!channelSubscribed) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Button(
                                onClick = { toggleChannelSubscription() },
                                enabled = !channelSubBusy,
                                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                            ) {
                                if (channelSubBusy) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                } else {
                                    Text(
                                        "Подписаться на канал",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Официальный канал «АльтСвязь · Новости» · ${subscribersLabel(roomTotal)}",
                                style = AltType.Meta,
                                color = InkSecondary,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                if (notificationsOn) "Вы подписаны · уведомления включены"
                                else "Вы подписаны · уведомления выключены",
                                style = AltType.Caption,
                                color = InkSecondary,
                                modifier = Modifier.weight(1f),
                            )
                            Spacer(Modifier.width(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = { notificationsOn = !notificationsOn },
                                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                ) {
                                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(if (notificationsOn) "Включены" else "Выключены", color = Color.White, style = AltType.Caption, fontWeight = FontWeight.SemiBold)
                                }
                                Spacer(Modifier.width(4.dp))
                                TextButton(
                                    onClick = { toggleChannelSubscription() },
                                    enabled = !channelSubBusy,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        if (channelSubBusy) "…" else "Отписаться",
                                        style = AltType.Caption,
                                        color = RoyalBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    // ✨ ИИ-помощник: 3 готовых умных ответа + улучшение набранного текста в 1 тап.
                    if (aiMenuOpen) {
                        Surface(
                            color = Paper,
                            shadowElevation = 6.dp,
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.18f)),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "✨ ИИ-помощник",
                                        style = AltType.Body.copy(fontWeight = FontWeight.Bold),
                                        color = InkMain,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (aiBusy) {
                                        CircularProgressIndicator(color = RoyalBlue, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    }
                                    IconButton(
                                        onClick = { aiMenuOpen = false },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть ИИ-помощника", tint = InkTertiary, modifier = Modifier.size(18.dp))
                                    }
                                }
                                if (input.isNotBlank()) {
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "Улучшить мой текст в 1 тап:",
                                        style = AltType.Meta,
                                        color = InkSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        AiStyleChip("🙏 Вежливо", enabled = !aiBusy, modifier = Modifier.weight(1f)) { runAiImprove("polite") }
                                        AiStyleChip("😄 С юмором", enabled = !aiBusy, modifier = Modifier.weight(1f)) { runAiImprove("humor") }
                                        AiStyleChip("⚡ Кратко", enabled = !aiBusy, modifier = Modifier.weight(1f)) { runAiImprove("short") }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "Умные ответы",
                                        style = AltType.Meta,
                                        color = InkSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (aiSuggestBusy) {
                                        Text("ИИ думает…", style = AltType.Meta, color = InkTertiary)
                                    } else {
                                        Text(
                                            "Обновить",
                                            style = AltType.Meta.copy(fontWeight = FontWeight.SemiBold),
                                            color = RoyalBlue,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable(enabled = !aiSuggestBusy) { loadAiSuggestions() }
                                                .padding(horizontal = 6.dp, vertical = 3.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                when {
                                    aiSuggestBusy -> {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            CircularProgressIndicator(color = RoyalBlue, modifier = Modifier.size(15.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Анализирую последние сообщения…", style = AltType.Caption, color = InkSecondary)
                                        }
                                    }
                                    aiSuggestions.isNotEmpty() -> {
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            aiSuggestions.forEach { suggestion ->
                                                Surface(
                                                    color = RoyalBlue.copy(alpha = 0.07f),
                                                    shape = RoundedCornerShape(12.dp),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            input = suggestion
                                                            aiMenuOpen = false
                                                        },
                                                ) {
                                                    Text(
                                                        suggestion,
                                                        style = AltType.Caption,
                                                        color = InkMain,
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    else -> {
                                        Text(
                                            aiError.ifBlank { "Нажмите «Обновить», чтобы ИИ предложил 3 готовых ответа" },
                                            style = AltType.Caption,
                                            color = if (aiError.isNotBlank()) Color(0xFFDC2626) else InkTertiary,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable(enabled = !aiBusy) { runAiAction("recap") }
                                        .padding(vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text("📋", fontSize = 15.sp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        "Пересказать чат",
                                        style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                        color = InkMain,
                                    )
                                }
                            }
                        }
                    }
                    // Индикатор сгорающего сообщения: выбранный таймер 🔥 10с / 1м.
                    if (ttlSec > 0 && !isChannel && !isUserChannel) {
                        Surface(
                            color = Color(0xFFFFF3E8),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color(0xFFFF7A1A).copy(alpha = 0.45f)),
                            modifier = Modifier.padding(bottom = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 5.dp, bottom = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("🔥", fontSize = 14.sp)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Сообщение сгорит через ${if (ttlSec == 10) "10 секунд" else "1 минуту"}",
                                    style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color(0xFFB45309),
                                )
                                Text(
                                    "  Отключить",
                                    style = AltType.Caption.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFFEA580C),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { ttlSec = 0 }
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    if (pendingImageB64.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            val preview = remember(pendingImageB64) { decodeBase64Image(pendingImageB64) }
                            if (preview != null) {
                                Image(
                                    bitmap = preview.asImageBitmap(),
                                    contentDescription = "Прикреплённое фото",
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = { pendingImageB64 = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Убрать фото", tint = InkTertiary)
                            }
                        }
                    }
                    // Превью ответа на выбранное сообщение (цитата над строкой ввода).
                    val replyMsg = replyTarget
                    if (replyMsg != null) {
                        Surface(
                            color = RoyalBlue.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(3.dp)
                                        .height(32.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(RoyalBlue),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Ответ ${replyMsg.nick.ifBlank { if (replyMsg.mine) "себе" else "собеседнику" }}",
                                        style = AltType.Meta,
                                        color = RoyalBlue,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        replyMsg.text.replace('\n', ' ').ifBlank { "Вложение" },
                                        style = AltType.Caption,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(28.dp)) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = "Отменить ответ",
                                        tint = InkTertiary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                        }
                    }
                    // Плавающая капсула ввода сообщения 48.dp
                    val canAttach = !isUserChannel && (!isOfficialChannel || canPostOfficial)
                    val hasText = input.isNotBlank() || pendingImageB64.isNotEmpty()
                    Surface(
                        color = Paper,
                        shape = RoundedCornerShape(26.dp),
                        shadowElevation = 3.dp,
                        border = BorderStroke(0.6.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (canAttach) {
                                IconButton(
                                    onClick = { imagePicker.launch(buildImagePickerRequest()) },
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    Icon(Icons.Rounded.AttachFile, contentDescription = "Прикрепить фото", tint = InkSecondary, modifier = Modifier.size(19.dp))
                                }
                                IconButton(
                                    onClick = {
                                        aiMenuOpen = !aiMenuOpen
                                        if (aiMenuOpen) loadAiSuggestions()
                                    },
                                    enabled = !aiBusy,
                                    modifier = Modifier.size(32.dp),
                                ) {
                                    if (aiBusy) {
                                        CircularProgressIndicator(color = RoyalBlue, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                    } else {
                                        Icon(Icons.Rounded.AutoAwesome, contentDescription = "ИИ-помощник ✨", tint = RoyalBlue, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                            // 🔥 Сгорающее сообщение (только личные чаты): 0 → 10с → 1м → 0.
                            if (!isChannel && !isUserChannel) {
                                val ttlLabel = when (ttlSec) { 10 -> "10с"; 60 -> "1м"; else -> "" }
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(if (ttlSec > 0) Color(0xFFFFE8D6) else Color.Transparent)
                                        .clickable {
                                            ttlSec = when (ttlSec) { 0 -> 10; 10 -> 60; else -> 0 }
                                            val hint = when (ttlSec) {
                                                10 -> "🔥 Сгорающее сообщение: 10 секунд"
                                                60 -> "🔥 Сгорающее сообщение: 1 минута"
                                                else -> "Сгорающие сообщения выключены"
                                            }
                                            Toast.makeText(context, hint, Toast.LENGTH_SHORT).show()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            "🔥",
                                            fontSize = if (ttlSec > 0) 13.sp else 16.sp,
                                        )
                                        if (ttlLabel.isNotEmpty()) {
                                            Text(
                                                ttlLabel,
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFFEA580C),
                                                lineHeight = 9.sp,
                                            )
                                        }
                                    }
                                }
                            }
                            Box(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                                BasicTextField(
                                    value = input,
                                    onValueChange = { next ->
                                        val wasBlank = input.isBlank()
                                        val nowBlank = next.isBlank()
                                        input = next
                                        if (canSendTypingNow()) {
                                            if (wasBlank && !nowBlank) {
                                                // Первая буква — отправляем typing за 0 мс.
                                                sendTypingNow()
                                            } else if (!wasBlank && nowBlank) {
                                                // Поле очищено — сразу typing_stop.
                                                sendTypingStop()
                                            }
                                        }
                                    },
                                    textStyle = AltType.Body.copy(color = InkMain),
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                )
                                if (input.isBlank()) {
                                    Text(
                                        if (isOfficialChannel) "Написать пост..." else "Сообщение...",
                                        color = InkTertiary,
                                        style = AltType.Body,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                            // Круглая кнопка 38.dp: Mic/Videocam при пустом поле → Send при вводе текста
                            Crossfade(
                                targetState = if (hasText) "send" else if (recordMode == "video_note") "video" else "mic",
                                animationSpec = tween(150),
                                label = "send-button",
                            ) { mode ->
                                if (mode == "send") {
                                     Box(
                                         modifier = Modifier
                                             .size(38.dp)
                                             .clip(CircleShape)
                                             .background(Brush.linearGradient(BrandGradient))
                                             .clickable {
                                                val text = input
                                                val photo = pendingImageB64
                                                pendingImageB64 = ""
                                                sendTypingStop()
                                                sendMessage(withReply(text), photo)
                                                replyTarget = null
                                                input = ""
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Отправить", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                } else if (canAttach) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(RoyalBlue)
                                            .combinedClickable(
                                                onClick = {
                                                    if (mode == "video") startVideoNote() else startRecording()
                                                },
                                                onLongClick = {
                                                    recordMode = if (recordMode == "voice") "video_note" else "voice"
                                                    Toast.makeText(
                                                        context,
                                                        if (recordMode == "video_note") "Режим: видеокружочек" else "Режим: голосовое",
                                                        Toast.LENGTH_SHORT,
                                                    ).show()
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            if (mode == "video") Icons.Rounded.Videocam else Icons.Rounded.Mic,
                                            contentDescription = if (mode == "video") "Видеосообщение" else "Голосовое сообщение",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                } else {
                                    Box(Modifier.size(38.dp))
                                }
                            }
                        }
                    }
                }
            }
            }
        },
    ) { padding ->
        // Фон чата из «Настройки → Оформление → Оформление чатов» (применяется мгновенно).
        val chatBgTheme = PrefsManager.bgThemes.getOrElse(PrefsManager.bgTheme) { PrefsManager.bgThemes[0] }
        val chatBgPhoto = PrefsManager.bgPhotoPath
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            if (chatBgPhoto.isNotBlank()) {
                val bgBitmap = remember(chatBgPhoto) {
                    try { android.graphics.BitmapFactory.decodeFile(chatBgPhoto) } catch (_: Exception) { null }
                }
                if (bgBitmap != null) {
                    Image(
                        bitmap = bgBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Box(Modifier.fillMaxSize().background(chatPreviewBrush(chatBgTheme, "")))
                }
            } else {
                Box(Modifier.fillMaxSize().background(chatPreviewBrush(chatBgTheme, "")))
            }
            if (!loading && messages.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyStateCard()
                }
            } else {
                val listState = rememberLazyListState()
                LaunchedEffect(messages.size) {
                    if (messages.isNotEmpty()) {
                        listState.animateScrollToItem(messages.size - 1)
                    }
                }
                // Появился баббл «печатает...» — плавно подматываем ленту к низу
                // (snapshotFlow не читает состояние в композиции и не пересоздаёт список).
                LaunchedEffect(listState) {
                    snapshotFlow { peerTypingState.value }.collect { isTyping ->
                        if (isTyping) {
                            try {
                                val target = listState.layoutInfo.totalItemsCount - 1
                                if (target >= 0) listState.animateScrollToItem(target)
                            } catch (_: Exception) { }
                        }
                    }
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (loading) {
                        item {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = RoyalBlue)
                            }
                        }
                    } else {
                        // TOFU: предупреждение о смене ключа шифрования собеседника
                        if (peerKeyWarning && !isChannel && !isUserChannel && peerPublicKey.isNotBlank()) {
                            item(key = "peer-key-warning") {
                                Surface(
                                    color = Color(0xFFFEF2F2),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            "⚠️ Ключ шифрования собеседника изменился",
                                            style = AltType.Caption,
                                            color = Color(0xFFB91C1C),
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "Новый отпечаток: ${CryptoE2EE.fingerprint(context, session.userKey, peerPublicKey)}. " +
                                                "Если собеседник не менял устройство, не доверяйте новому ключу.",
                                            style = AltType.Meta,
                                            color = Color(0xFF7F1D1D),
                                        )
                                        Spacer(Modifier.height(8.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    CryptoE2EE.trustPeerKey(
                                                        context,
                                                        peerUserKey.ifBlank { code },
                                                        peerPublicKey,
                                                    )
                                                    peerKeyWarning = false
                                                },
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                            ) {
                                                Text("Принять новый ключ", color = Color.White, style = AltType.Caption, fontWeight = FontWeight.SemiBold)
                                            }
                                            TextButton(onClick = { peerKeyWarning = false }) {
                                                Text("Не доверять", color = Color(0xFF7F1D1D), style = AltType.Caption)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        items(messages, key = { it.id }) { msg ->
                            val appear = remember(msg.id) {
                                MutableTransitionState(false).apply { targetState = true }
                            }
                            AnimatedVisibility(
                                visibleState = appear,
                                enter = fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 6 },
                            ) {
                                Bubble(
                                    msg = msg,
                                    nowSec = nowSec,
                                    onReact = { emoji -> reactTo(msg, emoji) },
                                    onJoinCall = { audio, room -> joinCallInvite(audio, room) },
                                    onLongPress = { actionMsg = msg },
                                )
                            }
                        }
                        // Компактный белый баббл с тремя прыгающими точками внизу ленты:
                        // плавно выезжает при вводе и мгновенно исчезает при сообщении / typing_stop.
                        if (!isChannel && !isUserChannel) {
                            item(key = "typing-bubble") {
                                TypingBubbleItem(typingState = peerTypingState)
                            }
                        }
                        // «Щит от мошенников»: яркое предупреждение о подозрительном сообщении
                        // от незнакомца + кнопка локальной блокировки.
                        val activeScam = scamVerdict
                        if (!isChannel && !isUserChannel && !isSelf) {
                            if (scamBlocked) {
                                item(key = "scam-blocked-banner") {
                                    Surface(
                                        color = Color(0xFFFEF2F2),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, Color(0xFFDC2626).copy(alpha = 0.35f)),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                "🚫 Пользователь заблокирован. Вы не получаете от него сообщения.",
                                                style = AltType.Caption,
                                                color = Color(0xFF991B1B),
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            TextButton(onClick = {
                                                AntiScamGuard.unblock(context, antiScamPeerId)
                                                scamBlocked = false
                                                scamVerdict = null
                                                Toast.makeText(context, "Пользователь разблокирован", Toast.LENGTH_SHORT).show()
                                            }) {
                                                Text("Разблокировать", color = Color(0xFFDC2626), style = AltType.Caption, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            } else if (activeScam != null && activeScam.suspicious) {
                                item(key = "scam-guard-banner") {
                                    Surface(
                                        color = Color(0xFFFFEBEB),
                                        shape = RoundedCornerShape(16.dp),
                                        border = BorderStroke(1.5.dp, Color(0xFFDC2626)),
                                        shadowElevation = 3.dp,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
                                            Text(
                                                "🚨 Внимание: похоже на мошенников! Никому не передавайте коды и деньги",
                                                style = AltType.Body,
                                                color = Color(0xFF991B1B),
                                                fontWeight = FontWeight.ExtraBold,
                                            )
                                            if (activeScam.summary.isNotBlank()) {
                                                Spacer(Modifier.height(5.dp))
                                                Text(
                                                    "Признаки: ${activeScam.summary}",
                                                    style = AltType.Meta,
                                                    color = Color(0xFFB91C1C),
                                                    fontWeight = FontWeight.Medium,
                                                )
                                            }
                                            Spacer(Modifier.height(10.dp))
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                Button(
                                                    onClick = {
                                                        AntiScamGuard.block(context, antiScamPeerId)
                                                        scamBlocked = true
                                                        Toast.makeText(context, "Пользователь заблокирован", Toast.LENGTH_SHORT).show()
                                                    },
                                                    shape = RoundedCornerShape(12.dp),
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                                ) {
                                                    Text("Заблокировать", color = Color.White, fontWeight = FontWeight.Bold, style = AltType.Caption)
                                                }
                                                TextButton(onClick = { scamVerdict = null }) {
                                                    Text("Это не мошенник", color = Color(0xFF7F1D1D), style = AltType.Caption)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        // Антифрод: предупреждение в новом личном чате, где первым пишет собеседник
                        // (у меня ещё нет ни одного исходящего сообщения).
                        if (!isChannel && !isUserChannel && scamVerdict == null && !scamBlocked &&
                            messages.isNotEmpty() && messages.none { it.mine }
                        ) {
                            item(key = "scam-warning-banner") {
                                Surface(
                                    color = Color(0xFFFFF7E6),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f)),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        "🛡️ Никому не сообщайте коды из SMS, пароли и данные банковских карт — официальная поддержка АльтСвязь никогда их не запрашивает",
                                        style = AltType.Caption,
                                        color = Color(0xFF92400E),
                                        fontWeight = FontWeight.Medium,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 9.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    // Меню действий по долгому нажатию на сообщение: «Ответить» / «Скопировать текст» / «Удалить».
    val sheetMsg = actionMsg
    if (sheetMsg != null) {
        val closeActionSheet: () -> Unit = {
            scope.launch {
                try { actionSheetState.hide() } catch (_: Exception) { }
                actionMsg = null
                deleteChoiceFor = null
            }
        }
        ModalBottomSheet(
            onDismissRequest = {
                actionMsg = null
                deleteChoiceFor = null
            },
            sheetState = actionSheetState,
            containerColor = Paper,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            val deletingMsg = deleteChoiceFor
            if (deletingMsg == null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                ) {
                    Text(
                        if (sheetMsg.mine) "Ваше сообщение" else "Сообщение",
                        style = AltType.Meta,
                        color = InkTertiary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        sheetMsg.text.trim().replace('\n', ' ')
                            .ifBlank { if (sheetMsg.attachmentType != "text") "Вложение" else "Сообщение" },
                        style = AltType.Body,
                        color = InkSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Hairline.copy(alpha = 0.7f))
                    MessageActionItem(
                        icon = Icons.Rounded.Reply,
                        label = "Ответить",
                        tint = InkMain,
                    ) {
                        replyTarget = sheetMsg
                        closeActionSheet()
                    }
                    HorizontalDivider(color = Hairline.copy(alpha = 0.7f))
                    MessageActionItem(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Скопировать текст",
                        tint = InkMain,
                    ) {
                        copyMessageText(sheetMsg.text)
                        closeActionSheet()
                    }
                    HorizontalDivider(color = Hairline.copy(alpha = 0.7f))
                    MessageActionItem(
                        icon = Icons.Rounded.Delete,
                        label = "Удалить",
                        tint = Color(0xFFDC2626),
                    ) {
                        deleteChoiceFor = sheetMsg
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, bottom = 28.dp),
                ) {
                    Text(
                        "Удалить сообщение?",
                        style = AltType.Body.copy(fontWeight = FontWeight.Bold),
                        color = InkMain,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        deletingMsg.text.trim().replace('\n', ' ')
                            .ifBlank { if (deletingMsg.attachmentType != "text") "Вложение" else "Сообщение" },
                        style = AltType.Caption,
                        color = InkTertiary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(16.dp))
                    if (canDeleteForAll(deletingMsg)) {
                        // «Удалить для всех»: своё сообщение в личке или пост владельца канала.
                        Surface(
                            color = Color(0xFFDC2626),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { deleteMessageFor(deletingMsg, "all") },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.Delete,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Удалить для всех",
                                    color = Color.White,
                                    style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    // «Удалить только у себя»: скрывает сообщение лишь для текущего пользователя.
                    Surface(
                        color = SearchBg,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { deleteMessageFor(deletingMsg, "self") },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                tint = InkMain,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Удалить только у себя",
                                color = InkMain,
                                style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(
                        onClick = { deleteChoiceFor = null },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Отмена", color = InkSecondary, style = AltType.Body)
                    }
                }
            }
        }
    }

    // Полноэкранный просмотр аватарки из шапки диалога (тёмный фон #090D16, zoom 1f..4f).
    AvatarViewerDialog(
        visible = avatarViewerOpen,
        name = chatTitle,
        username = if (isSelf) session.username else peerUsername,
        avatarUrl = if (isChannel) "" else peerAvatarUrl,
        seed = if (isChannel) "altsvyaz-channel" else chatTitle,
        isChannel = isChannel,
        onDismiss = { avatarViewerOpen = false },
    )
}

/** Строка меню действий с сообщением в Material 3-шторке (долгое нажатие на баббл). */
@Composable
private fun MessageActionItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = InkMain,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            label,
            style = AltType.Body,
            color = tint,
            fontWeight = FontWeight.Medium,
        )
    }
}

// Рисует водяной знак с непрозрачностью alpha (иконки чата/звезды/облака/замка)
@Composable
private fun AiMenuItem(emoji: String, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(emoji, style = androidx.compose.material3.MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.size(10.dp))
        Text(
            label,
            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = InkMain,
        )
    }
}

@Composable
private fun EmptyStateCard() {
    Surface(
        color = Color.White,
        shadowElevation = 6.dp,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth(0.86f).padding(24.dp),
    ) {
        Column(
            modifier = Modifier.padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(RoyalBlue.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.ChatBubbleOutline,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                "Сообщений пока нет",
                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                color = InkMain,
                fontWeight = FontWeight.SemiBold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Отправьте сообщение, чтобы начать беседу",
                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                color = InkSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 21.sp,
            )
        }
    }
}

private fun buildImagePickerRequest(): androidx.activity.result.PickVisualMediaRequest {
    return androidx.activity.result.PickVisualMediaRequest.Builder()
        .setMediaType(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.SingleMimeType("image/*"))
        .build()
}

private data class UiMessage(
    val id: Long,
    val text: String,
    val mine: Boolean,
    val nick: String,
    val created: String,
    val attachmentB64: String = "",
    val attachmentType: String = "text",
    val durationMs: Int = 0,
    val ttlSec: Int = 0,
    val expiresAt: Double = 0.0,
    val reaction: String = "",
    val reactionBy: String = "",
)

private val ReactionCycle = listOf("❤️", "🔥", "👍", "😂")

/** Следующая реакция для двойного тапа: ❤️ → 🔥 → 👍 → 😂 → снять. */
private fun nextReaction(current: String): String {
    if (current.isBlank()) return ReactionCycle.first()
    val idx = ReactionCycle.indexOf(current)
    return if (idx >= 0 && idx + 1 < ReactionCycle.size) ReactionCycle[idx + 1] else ""
}

private fun formatSeconds(sec: Int): String {
    val m = sec / 60
    val s = sec % 60
    return String.format(Locale.getDefault(), "%02d:%02d", m, s)
}

private fun formatMs(ms: Int): String {
    val sec = ms / 1000
    return formatSeconds(sec)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(
    msg: UiMessage,
    nowSec: Double,
    onReact: (String) -> Unit,
    onJoinCall: (audioOnly: Boolean, room: String) -> Unit = { _, _ -> },
    onLongPress: () -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val mine = msg.mine
    var showCopy by remember(msg.id) { mutableStateOf(false) }
    val shape = if (mine) {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 4.dp, bottomStart = 20.dp)
    } else {
        RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 4.dp)
    }
    val timeText = messageTimeLabel(msg.created)
    val callInvite = remember(msg.text) { parseCallInvite(msg.text) }
    // Живой обратный отсчёт сгорающего сообщения.
    val hasTtl = msg.expiresAt > 0.0
    val remainingSec = if (hasTtl) kotlin.math.ceil((msg.expiresAt - nowSec).coerceAtLeast(0.0)).toInt() else 0
    val ttlLabel = when {
        !hasTtl -> ""
        remainingSec >= 60 -> "${remainingSec / 60}:${(remainingSec % 60).toString().padStart(2, '0')}"
        else -> "${remainingSec}с"
    }
    val copyBlock: @Composable () -> Unit = {
        if (showCopy && callInvite == null && (msg.text.isNotBlank() || msg.attachmentType == "text")) {
            Spacer(Modifier.height(6.dp))
            Surface(
                color = if (mine) Color.White.copy(alpha = 0.20f) else SearchBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.clickable {
                    try {
                        clipboard.setText(AnnotatedString(msg.text))
                        Toast.makeText(context, "Текст скопирован", Toast.LENGTH_SHORT).show()
                    } catch (_: Exception) { }
                },
            ) {
                Text(
                    "Скопировать",
                    color = if (mine) Color.White else RoyalBlue,
                    style = AltType.Meta,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                )
            }
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 290.dp)
                .then(
                    if (mine) {
                        val ownColor = Color(PrefsManager.bubbleColorArgb())
                        Modifier
                            .clip(shape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(ownColor, Color(
                                        android.graphics.Color.rgb(
                                            (ownColor.red * 255 * 0.86f).toInt().coerceIn(0, 255),
                                            (ownColor.green * 255 * 0.86f).toInt().coerceIn(0, 255),
                                            (ownColor.blue * 255 * 0.90f).toInt().coerceIn(0, 255),
                                        )
                                    )),
                                ),
                                shape,
                            )
                    } else {
                        Modifier
                            .shadow(2.dp, shape, clip = false, ambientColor = Color(0x220F172A), spotColor = Color(0x220F172A))
                            .clip(shape)
                            .background(Paper, shape)
                            .border(0.6.dp, CardBorder, shape)
                    },
                )
                .combinedClickable(
                    onClick = {
                        if (callInvite != null) {
                            onJoinCall(callInvite.first, callInvite.second)
                        } else {
                            showCopy = !showCopy
                        }
                    },
                    onDoubleClick = { onReact(nextReaction(msg.reaction)) },
                    onLongClick = { onLongPress() },
                ),
        ) {
            Column(modifier = Modifier.padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 6.dp)) {
                if (callInvite != null) {
                    CallInviteBubbleContent(mine = mine, audioOnly = callInvite.first, timeText = timeText)
                } else {
                    BubbleContent(msg, mine)
                    copyBlock()
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hasTtl) {
                        Text(
                            "🔥 $ttlLabel",
                            style = AltType.BubbleTime.copy(fontWeight = FontWeight.Bold),
                            color = if (mine) Color(0xFFFFE0B2) else Color(0xFFEA580C),
                        )
                        if (timeText.isNotEmpty()) Spacer(Modifier.width(6.dp))
                    }
                    if (callInvite == null && timeText.isNotEmpty()) {
                        Text(
                            timeText,
                            style = AltType.BubbleTime,
                            color = if (mine) Color.White.copy(alpha = 0.80f) else InkTertiary,
                        )
                    }
                }
            }
        }
        // Анимированная реакция под пузырём сообщения.
        AnimatedVisibility(
            visible = msg.reaction.isNotBlank(),
            enter = scaleIn(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioHighBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
                initialScale = 0.4f,
            ) + fadeIn(tween(140)),
            exit = scaleOut(tween(130), targetScale = 0.5f) + fadeOut(tween(110)),
        ) {
            Surface(
                color = Paper,
                shape = RoundedCornerShape(999.dp),
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.22f)),
                modifier = Modifier.padding(top = 3.dp),
            ) {
                Text(
                    msg.reaction,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                )
            }
        }
    }
}

/** Кнопка-чип стиля улучшения текста в ИИ-панели (вежливо / с юмором / кратко). */
@Composable
private fun AiStyleChip(
    label: String,
    enabled: Boolean = true,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        color = RoyalBlue.copy(alpha = if (enabled) 0.10f else 0.05f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = if (enabled) 0.22f else 0.10f)),
        modifier = modifier
            .height(38.dp)
            .clickable(enabled = enabled, onClick = onClick),
    ) {
        Box(Modifier.fillMaxSize().padding(horizontal = 2.dp), contentAlignment = Alignment.Center) {
            Text(
                label,
                style = AltType.Meta.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) RoyalBlue else InkTertiary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Время сообщения для правого нижнего угла пузыря (10.sp).
 *  Сервер отдаёт created/timestamp в UTC — переводим в локальный часовой пояс устройства. */
private fun messageTimeLabel(created: String): String {
    val raw = created.trim()
    if (raw.isEmpty()) return ""
    fun fallbackClock(): String {
        if (raw.matches(Regex("^\\d{1,2}:\\d{2}$"))) return raw
        return Regex("(\\d{1,2}:\\d{2})").find(raw)?.groupValues?.getOrNull(1)
            ?: (if (raw.length <= 5) raw else "")
    }
    return try {
        val utc = java.util.TimeZone.getTimeZone("UTC")
        var normalized = raw.replace(" ", "T")
            .replace(Regex("\\.\\d+"), "")
            .replace(Regex("(Z|[+-]\\d{2}:?\\d{2})$"), "")
        if (Regex("^\\d{1,2}:\\d{2}(:\\d{2})?$").matches(normalized)) {
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .apply { timeZone = utc }
                .format(java.util.Date())
            normalized = today + "T" + if (normalized.length == 5) "$normalized:00" else normalized
        }
        if (normalized.length > 19) normalized = normalized.substring(0, 19)
        val parsed = java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US)
            .apply {
                timeZone = utc
                isLenient = true
            }
            .parse(normalized) ?: return fallbackClock()
        java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
            .apply { timeZone = java.util.TimeZone.getDefault() }
            .format(parsed)
    } catch (_: Exception) {
        fallbackClock()
    }
}

// ===== Компактный системный баббл звонка =====
private const val CALL_INVITE_PREFIX = "[call]"

private fun callInviteText(audioOnly: Boolean, room: String): String =
    CALL_INVITE_PREFIX + (if (audioOnly) "audio" else "video") + ":" + room

private fun parseCallInvite(text: String): Pair<Boolean, String>? {
    val t = text.trim()
    if (t.startsWith(CALL_INVITE_PREFIX)) {
        val rest = t.removePrefix(CALL_INVITE_PREFIX)
        val kind = rest.substringBefore(":", "")
        val room = rest.substringAfter(":", "").trim()
        if (room.isNotEmpty()) return (kind == "audio") to room
    }
    return null
}

@Composable
private fun CallInviteBubbleContent(mine: Boolean, audioOnly: Boolean, timeText: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(vertical = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(if (mine) Color.White.copy(alpha = 0.22f) else RoyalBlue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Text("📞", fontSize = 18.sp)
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                "Аудиозвонок",
                style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                color = if (mine) Color.White else InkMain,
                maxLines = 1,
            )
            Text(
                if (timeText.isNotEmpty()) "Нажмите, чтобы присоединиться · $timeText"
                else "Нажмите, чтобы присоединиться",
                style = AltType.Meta,
                color = if (mine) Color.White.copy(alpha = 0.82f) else InkSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BubbleContent(msg: UiMessage, mine: Boolean) {
    if (!mine && msg.nick.isNotBlank()) {
        Text(
            msg.nick,
            style = AltType.Meta,
            color = InkSecondary,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(2.dp))
    }

    when {
        msg.attachmentType == "image" && msg.attachmentB64.isNotEmpty() -> {
            val bitmap = remember(msg.attachmentB64) { decodeBase64Image(msg.attachmentB64) }
            if (bitmap != null) {
                var fullscreen by remember { mutableStateOf(false) }
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "Фото",
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier
                        .width(220.dp)
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { fullscreen = true },
                )
                if (msg.text.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    SelectionContainer {
                        Text(
                            msg.text,
                            style = AltType.Body,
                            color = if (mine) Color.White else InkMain,
                        )
                    }
                }
                if (fullscreen) {
                    androidx.compose.ui.window.Dialog(
                        onDismissRequest = { fullscreen = false },
                        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color(0xEE000000))
                                .clickable { fullscreen = false },
                            contentAlignment = Alignment.Center,
                        ) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Фото",
                                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                            )
                            IconButton(
                                onClick = { fullscreen = false },
                                modifier = Modifier.align(Alignment.TopEnd).padding(12.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                            }
                        }
                    }
                }
            } else {
                SelectionContainer {
                    Text(
                        msg.text.ifEmpty { "Фото" },
                        style = AltType.Body,
                        color = if (mine) Color.White else InkMain,
                    )
                }
            }
        }
        msg.attachmentType == "video_note" && msg.attachmentB64.isNotEmpty() -> {
            VideoNoteBubble(msg = msg, mine = mine)
        }
        msg.attachmentType == "audio" && msg.attachmentB64.isNotEmpty() -> {
            AudioBubble(msg = msg, mine = mine)
        }
        else -> {
            SelectionContainer {
                Text(
                    msg.text,
                    style = AltType.Body,
                    color = if (mine) Color.White else InkMain,
                    lineHeight = 21.sp,
                )
            }
        }
    }
}

@Composable
private fun AudioBubble(msg: UiMessage, mine: Boolean) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val file = remember(msg.id, msg.attachmentB64) {
        runCatching {
            val bytes = android.util.Base64.decode(msg.attachmentB64, android.util.Base64.NO_WRAP)
            val f = File(context.cacheDir, "voice_msg_${msg.id}.m4a")
            f.writeBytes(bytes)
            f
        }.getOrNull()
    }

    var prepared by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var positionMs by remember { mutableStateOf(0) }
    var totalMs by remember { mutableStateOf(msg.durationMs) }
    var loadError by remember { mutableStateOf(false) }
    var barW by remember { mutableStateOf(1f) }
    val player = remember { android.media.MediaPlayer() }

    DisposableEffect(file) {
        onDispose {
            try { player.stop() } catch (_: Exception) { }
            try { player.release() } catch (_: Exception) { }
        }
    }

    LaunchedEffect(file) {
        if (file == null) { loadError = true; return@LaunchedEffect }
        try {
            player.setOnPreparedListener { p ->
                totalMs = p.duration.takeIf { it > 0 } ?: msg.durationMs
                prepared = true
            }
            player.setOnCompletionListener {
                isPlaying = false
                positionMs = 0
            }
            player.setDataSource(file.absolutePath)
            player.prepare()
        } catch (e: Exception) {
            loadError = true
        }
    }

    LaunchedEffect(isPlaying) {
        if (isPlaying) {
            while (isPlaying) {
                try { positionMs = player.currentPosition } catch (_: Exception) { }
                delay(200)
            }
        }
    }

    fun togglePlay() {
        if (!prepared || loadError || file == null) return
        if (isPlaying) {
            try { player.pause() } catch (_: Exception) { }
            isPlaying = false
            return
        }
        try {
            if (positionMs > (totalMs - 300)) { player.seekTo(0); positionMs = 0 }
            player.start()
            isPlaying = true
        } catch (_: Exception) { }
    }

    val colorWhite = Color.White
    val trackBg = if (mine) Color.White.copy(alpha = 0.35f) else Color(0xFFDBEAFE)
    val trackFill = if (mine) Color.White else RoyalBlue
    val textColor = if (mine) Color.White else InkMain
    val subTextColor = if (mine) Color.White.copy(alpha = 0.8f) else InkSecondary

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = { togglePlay() }) {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Пауза" else "Слушать",
                tint = if (mine) Color.White else RoyalBlue,
                modifier = Modifier.size(26.dp),
            )
        }
        Column(modifier = Modifier.weight(1f).padding(end = 2.dp)) {
            val fraction = if (totalMs > 0) (positionMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .onGloballyPositioned { barW = it.size.width.toFloat().coerceAtLeast(1f) }
                    .pointerInput(Unit) {
                        detectTapGestures { off ->
                            if (!prepared) return@detectTapGestures
                            val w = barW
                            val fraction = (off.x / w).coerceIn(0f, 1f)
                            val targetMs = (fraction * totalMs).toInt()
                            try { player.seekTo(targetMs); positionMs = targetMs } catch (_: Exception) { }
                        }
                    },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .background(trackBg, RoundedCornerShape(3.dp)),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction)
                        .height(5.dp)
                        .background(trackFill, RoundedCornerShape(3.dp)),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    formatMs(positionMs),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = subTextColor,
                )
                Text(
                    formatMs(totalMs),
                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                    color = subTextColor,
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Видеокружочки («видеосообщения» до 30 сек)
// ---------------------------------------------------------------------------

@Suppress("DEPRECATION")
private fun pickVideoCameraId(): Int {
    return try {
        val info = android.hardware.Camera.CameraInfo()
        var first = -1
        for (i in 0 until android.hardware.Camera.getNumberOfCameras()) {
            android.hardware.Camera.getCameraInfo(i, info)
            if (first < 0) first = i
            if (info.facing == android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT) return i
        }
        first
    } catch (_: Exception) {
        -1
    }
}

/** Аккуратный круглый видоискатель с таймером; запись до 30 сек, затем авто-отправка. */
@Suppress("DEPRECATION")
@Composable
private fun VideoNoteRecorderDialog(
    onCancel: () -> Unit,
    onFinished: (File, Int) -> Unit,
) {
    val context = LocalContext.current
    var recorder by remember { mutableStateOf<android.media.MediaRecorder?>(null) }
    var camera by remember { mutableStateOf<android.hardware.Camera?>(null) }
    var file by remember { mutableStateOf<File?>(null) }
    var seconds by remember { mutableStateOf(0) }
    var active by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf("") }
    val startedAt = remember { longArrayOf(0L) }

    fun releaseCameraAndRecorder() {
        active = false
        try { recorder?.stop() } catch (_: Exception) { }
        try { recorder?.reset() } catch (_: Exception) { }
        try { recorder?.release() } catch (_: Exception) { }
        recorder = null
        try { camera?.lock() } catch (_: Exception) { }
        try { camera?.stopPreview() } catch (_: Exception) { }
        try { camera?.release() } catch (_: Exception) { }
        camera = null
    }

    fun finishAndSend() {
        if (finished) return
        finished = true
        val secs = seconds.coerceAtLeast(1)
        val f = file
        releaseCameraAndRecorder()
        if (f != null && f.exists() && f.length() > 0) onFinished(f, secs) else onCancel()
    }

    fun cancelAll() {
        if (finished) return
        finished = true
        val f = file
        releaseCameraAndRecorder()
        try { f?.delete() } catch (_: Exception) { }
        onCancel()
    }

    fun startRecorder(texture: android.graphics.SurfaceTexture) {
        if (active || finished) return
        try {
            val camId = pickVideoCameraId()
            if (camId < 0) {
                errorText = "Камера недоступна"
                return
            }
            val cam = android.hardware.Camera.open(camId)
            val info = android.hardware.Camera.CameraInfo()
            android.hardware.Camera.getCameraInfo(camId, info)
            val isFront = info.facing == android.hardware.Camera.CameraInfo.CAMERA_FACING_FRONT
            camera = cam
            cam.setDisplayOrientation(90)
            cam.setPreviewTexture(texture)
            cam.startPreview()
            cam.unlock()

            val f = File(context.cacheDir, "videonote_${System.currentTimeMillis()}.mp4")
            file = f
            val rec = android.media.MediaRecorder()
            rec.setCamera(cam)
            rec.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
            rec.setVideoSource(android.media.MediaRecorder.VideoSource.CAMERA)
            rec.setOutputFormat(android.media.MediaRecorder.OutputFormat.MPEG_4)
            rec.setVideoEncoder(android.media.MediaRecorder.VideoEncoder.H264)
            rec.setAudioEncoder(android.media.MediaRecorder.AudioEncoder.AAC)
            rec.setVideoEncodingBitRate(350000)
            rec.setAudioEncodingBitRate(64000)
            rec.setAudioSamplingRate(44100)
            try {
                val sizes = cam.parameters.supportedVideoSizes
                val best = sizes?.minByOrNull {
                    kotlin.math.abs(it.width - 480) + kotlin.math.abs(it.height - 480)
                }
                if (best != null) rec.setVideoSize(best.width, best.height)
            } catch (_: Exception) { }
            rec.setOrientationHint(if (isFront) 270 else 90)
            rec.setMaxDuration(30000)
            rec.setOutputFile(f.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            startedAt[0] = android.os.SystemClock.elapsedRealtime()
            seconds = 0
            active = true
        } catch (_: Exception) {
            releaseCameraAndRecorder()
            errorText = "Не удалось запустить запись"
        }
    }

    LaunchedEffect(active) {
        if (active) {
            while (active) {
                delay(100)
                val elapsed = android.os.SystemClock.elapsedRealtime() - startedAt[0]
                seconds = (elapsed / 1000).toInt().coerceAtMost(30)
                if (elapsed >= 30000) {
                    finishAndSend()
                    break
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (!finished) {
                val f = file
                finished = true
                releaseCameraAndRecorder()
                try { f?.delete() } catch (_: Exception) { }
            }
        }
    }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = { cancelAll() },
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier.fillMaxSize().background(Color(0xCC000000)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(280.dp)
                        .clip(CircleShape)
                        .background(Color.Black)
                        .border(3.dp, Color.White.copy(alpha = 0.9f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (errorText.isBlank()) {
                        androidx.compose.ui.viewinterop.AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                android.view.TextureView(ctx).apply {
                                    surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                                        override fun onSurfaceTextureAvailable(
                                            surface: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) {
                                            startRecorder(surface)
                                        }

                                        override fun onSurfaceTextureSizeChanged(
                                            surface: android.graphics.SurfaceTexture,
                                            width: Int,
                                            height: Int,
                                        ) { }

                                        override fun onSurfaceTextureDestroyed(
                                            surface: android.graphics.SurfaceTexture,
                                        ): Boolean = true

                                        override fun onSurfaceTextureUpdated(
                                            surface: android.graphics.SurfaceTexture,
                                        ) { }
                                    }
                                }
                            },
                        )
                        // Таймер записи поверх видоискателя
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 26.dp)
                                .background(Color(0x77000000), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFFEF4444), CircleShape),
                                    )
                                    Spacer(Modifier.size(6.dp))
                                }
                                Text(
                                    formatSeconds(seconds),
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                                )
                            }
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📹", fontSize = 34.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                errorText,
                                color = Color.White,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text(
                    "Видеокружочек · до 30 секунд",
                    color = Color.White.copy(alpha = 0.85f),
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { cancelAll() },
                        modifier = Modifier
                            .size(56.dp)
                            .background(Color.White.copy(alpha = 0.18f), CircleShape),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Отмена", tint = Color.White)
                    }
                    Spacer(Modifier.width(28.dp))
                    IconButton(
                        onClick = {
                            if (errorText.isNotBlank()) cancelAll() else finishAndSend()
                        },
                        modifier = Modifier
                            .size(68.dp)
                            .background(if (errorText.isNotBlank()) Color(0xFF64748B) else Color(0xFFEF4444), CircleShape),
                    ) {
                        if (active) {
                            Icon(Icons.Rounded.Stop, contentDescription = "Остановить и отправить", tint = Color.White)
                        } else {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Завершить", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

/** Круглый превью-плеер видеокружочка (200.dp, CircleShape), воспроизведение по нажатию. */
@Composable
private fun VideoNoteBubble(msg: UiMessage, mine: Boolean) {
    val context = LocalContext.current
    val file = remember(msg.id, msg.attachmentB64) {
        runCatching {
            val bytes = android.util.Base64.decode(msg.attachmentB64, android.util.Base64.NO_WRAP)
            val f = File(context.cacheDir, "videonote_msg_${msg.id}.mp4")
            if (!f.exists() || f.length() != bytes.size.toLong()) f.writeBytes(bytes)
            f
        }.getOrNull()
    }
    var prepared by remember { mutableStateOf(false) }
    var playing by remember { mutableStateOf(false) }
    var player by remember { mutableStateOf<android.media.MediaPlayer?>(null) }
    var surface by remember { mutableStateOf<android.view.Surface?>(null) }
    var wantsPlay by remember { mutableStateOf(false) }

    fun attachPlayer() {
        if (player != null || file == null || surface == null) return
        try {
            val mp = android.media.MediaPlayer()
            mp.setDataSource(file.absolutePath)
            mp.setSurface(surface)
            mp.isLooping = false
            mp.setOnPreparedListener { p ->
                prepared = true
                try {
                    if (wantsPlay) {
                        wantsPlay = false
                        p.start()
                        playing = true
                    } else {
                        p.seekTo(30)
                    }
                } catch (_: Exception) { }
            }
            mp.setOnCompletionListener { p ->
                playing = false
                try { p.seekTo(30) } catch (_: Exception) { }
            }
            mp.setOnErrorListener { _, _, _ ->
                playing = false
                true
            }
            mp.prepareAsync()
            player = mp
        } catch (_: Exception) { }
    }

    DisposableEffect(file) {
        onDispose {
            try { player?.stop() } catch (_: Exception) { }
            try { player?.release() } catch (_: Exception) { }
            player = null
            try { surface?.release() } catch (_: Exception) { }
            surface = null
        }
    }

    fun togglePlay() {
        val mp = player
        if (mp == null) {
            wantsPlay = true
            attachPlayer()
            return
        }
        if (!prepared) {
            wantsPlay = true
            return
        }
        try {
            if (playing) {
                mp.pause()
                playing = false
            } else {
                if (mp.currentPosition >= mp.duration - 200) mp.seekTo(0)
                mp.start()
                playing = true
            }
        } catch (_: Exception) { }
    }

    Box(
        modifier = Modifier
            .size(200.dp)
            .clip(CircleShape)
            .background(Color.Black)
            .clickable { togglePlay() },
        contentAlignment = Alignment.Center,
    ) {
        if (file == null) {
            Text(
                "📹 Видеосообщение",
                color = Color.White,
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        } else {
            androidx.compose.ui.viewinterop.AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    android.view.TextureView(ctx).apply {
                        surfaceTextureListener = object : android.view.TextureView.SurfaceTextureListener {
                            override fun onSurfaceTextureAvailable(
                                st: android.graphics.SurfaceTexture,
                                width: Int,
                                height: Int,
                            ) {
                                surface = android.view.Surface(st)
                                attachPlayer()
                            }

                            override fun onSurfaceTextureSizeChanged(
                                st: android.graphics.SurfaceTexture,
                                width: Int,
                                height: Int,
                            ) { }

                            override fun onSurfaceTextureDestroyed(
                                st: android.graphics.SurfaceTexture,
                            ): Boolean = true

                            override fun onSurfaceTextureUpdated(
                                st: android.graphics.SurfaceTexture,
                            ) { }
                        }
                    }
                },
            )
        }
        if (!playing) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(Color(0x77000000), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.PlayArrow,
                    contentDescription = "Воспроизвести видеосообщение",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp),
                )
            }
        }
        if (msg.durationMs > 0) {
            Text(
                formatMs(msg.durationMs),
                color = Color.White,
                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 22.dp)
                    .background(Color(0x66000000), RoundedCornerShape(8.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
    }
}

/**
 * Строка статуса собеседника в шапке чата. Собственное состояние «печатает...»
 * читается и таймер живёт только здесь — смена индикатора не пересоздаёт список сообщений.
 */
/**
 * Элемент ленты сообщений: компактный белый баббл «печатает...» с тремя
 * прыгающими точками. Читает состояние изолированно внутри себя — переключение
 * индикатора не пересобирает весь экран и список сообщений.
 */
@Composable
private fun TypingBubbleItem(typingState: MutableState<Boolean>) {
    val visible = typingState.value
    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        TypingBubble(visible = visible)
    }
}

@Composable
private fun ChatPeerStatusLine(
    typing: MutableState<Boolean>,
    typingTick: MutableState<Int>,
    peerOnline: Boolean,
    peerLastSeen: Long,
    peerGender: String,
    presenceTick: Long,
    showLock: Boolean = false,
) {
    val isTyping = typing.value
    val tick = typingTick.value
    LaunchedEffect(isTyping, tick) {
        if (isTyping) {
            delay(4000)
            typing.value = false
        }
    }
    val status = remember(isTyping, peerOnline, peerLastSeen, peerGender, presenceTick) {
        if (isTyping) "печатает..." else formatPresenceStatus(peerOnline, peerLastSeen, peerGender)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isTyping) {
            // «печатает...» с плавными тремя синими точками под именем собеседника.
            TypingDotsIndicator(dotSize = 4.dp, bounce = 3.dp)
            Spacer(Modifier.width(4.dp))
            Text(
                "печатает...",
                style = AltType.Caption,
                color = Color(0xFF2563EB),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else if (peerOnline && status == "в сети") {
            Box(
                Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF22C55E)),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "в сети",
                style = AltType.Caption,
                color = Color(0xFF2563EB),
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        } else {
            Text(
                status,
                style = AltType.Caption,
                color = if (peerOnline) Color(0xFF2563EB) else Color(0xFF64748B),
                fontWeight = if (peerOnline) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        // Аккуратный мини-замочек E2EE рядом со статусом (личные диалоги).
        if (showLock) {
            Spacer(Modifier.width(5.dp))
            Box(
                modifier = Modifier
                    .size(15.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF2563EB).copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = "Сквозное шифрование E2EE",
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(9.dp),
                )
            }
        }
    }
}
