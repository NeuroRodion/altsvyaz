package ru.neurorodion.altsvyaz.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.neurorodion.altsvyaz.DeviceUtils
import ru.neurorodion.altsvyaz.data.Channel
import ru.neurorodion.altsvyaz.data.CryptoManager
import ru.neurorodion.altsvyaz.data.LocalStore
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Person
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.data.Story
import ru.neurorodion.altsvyaz.data.cleanDisplayName
import ru.neurorodion.altsvyaz.data.safeMessageText
import ru.neurorodion.altsvyaz.ui.components.humanUsername
import ru.neurorodion.altsvyaz.net.Config
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.formatLastSeen
import ru.neurorodion.altsvyaz.ui.components.formatPresenceStatus
import ru.neurorodion.altsvyaz.ui.components.formatShortStatus
import ru.neurorodion.altsvyaz.ui.components.isRecentlyOnline
import ru.neurorodion.altsvyaz.ui.components.loadImageFromUri
import ru.neurorodion.altsvyaz.ui.components.pressSpring
import ru.neurorodion.altsvyaz.ui.components.TypingStatusRow
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.CardBorder
import ru.neurorodion.altsvyaz.ui.theme.Error
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg
import ru.neurorodion.altsvyaz.net.RealtimeClient
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** In-memory cache shared across ChatsScreen re-creations (e.g. after opening a conversation). */
object ChatsMemoryCache {
    var activePeople: List<Person> = emptyList()
    var catalog: List<Person> = emptyList()
    var channels: List<Channel> = emptyList()
    var channelSubscribed: Boolean = false
    var loaded = false
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    session: Session,
    repository: NetworkRepository,
    onOpenChat: (code: String, title: String, peer: Person?) -> Unit,
    onOpenSupport: () -> Unit = {},
    typingPeers: Map<String, Long> = emptyMap(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Истории других пользователей на 24 часа (без «Моя история +»).
    var stories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var viewerStories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var viewerIndex by remember { mutableStateOf(0) }

    val isCreatorUser = session.isCreator
    // Создатель: счётчик новых обращений в поддержку
    var supportUnread by remember { mutableStateOf(0) }
    // Официальный канал «АльтСвязь · Новости» появляется в списке чатов
    // только после того, как пользователь сам нажал «Подписаться».
    var officialSubscribed by remember { mutableStateOf(ChatsMemoryCache.channelSubscribed) }

    fun openStoryViewer(story: Story) {
        val list = stories
        if (list.isEmpty()) return
        viewerStories = list
        viewerIndex = list.indexOfFirst { it.id == story.id }.coerceAtLeast(0)
    }

    fun closeViewer() {
        viewerStories = emptyList()
    }

    var activePeople by remember { mutableStateOf(ChatsMemoryCache.activePeople) }
    var localPreviews by remember { mutableStateOf(emptyMap<String, String>()) }
    var catalog by remember { mutableStateOf(ChatsMemoryCache.catalog) }
    var channels by remember { mutableStateOf(ChatsMemoryCache.channels) }
    var selectedFilter by remember { mutableStateOf(0) } // 0=Все, 1=Личные, 2=Каналы
    var deleteMode by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf(setOf<String>()) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var channelCatalogOpen by remember { mutableStateOf(false) }
    var createSheetOpen by remember { mutableStateOf(false) }
    var channelPromptOpen by remember { mutableStateOf(false) }
    var channelTitle by remember { mutableStateOf("") }
    var channelDesc by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(!ChatsMemoryCache.loaded) }

    fun applyCache() {
        ChatsMemoryCache.activePeople = activePeople
        ChatsMemoryCache.catalog = catalog
        ChatsMemoryCache.channels = channels
        ChatsMemoryCache.channelSubscribed = officialSubscribed
        ChatsMemoryCache.loaded = true
        try { LocalStore.saveChats(context, session.userKey, activePeople) } catch (_: Exception) { }
    }

    suspend fun refresh() {
        // Список диалогов: GET /api/chats. Ошибка сети или пустой ответ НИКОГДА
        // не затирают существующие диалоги — всегда объединяем (merge) локально
        // кэшированные диалоги с серверными.
        val cached = try { LocalStore.loadChats(context, session.userKey) } catch (_: Exception) { emptyList() }
        val deletedPeers = try { LocalStore.loadDeletedPeers(context, session.userKey) } catch (_: Exception) { emptySet() }
        val base = if (cached.isNotEmpty()) cached else activePeople
        val remote = try { repository.chats() } catch (_: Exception) { emptyList() }
        val merged = try {
            LocalStore.mergeChats(base, remote, deletedPeers)
                .distinctBy { it.username.lowercase().ifBlank { it.userKey } }
        } catch (_: Exception) {
            base.filterNot { p -> LocalStore.peerIdentifiers(p).any { it in deletedPeers } }
        }
        if (merged.isNotEmpty() || (remote.isEmpty() && base.isEmpty() && activePeople.isEmpty())) {
            activePeople = merged
        }
        // Людей не показываем общим списком — только через поиск по запросу.
        catalog = emptyList()
        try {
            channels = repository.channels()
        } catch (_: Exception) { }
        try {
            stories = repository.stories()
        } catch (_: Exception) { }
        try {
            val (chObj, chOk) = repository.channelStatus()
            if (chOk) officialSubscribed = chObj?.optBoolean("subscribed", false) == true
        } catch (_: Exception) { }
        try {
            val (obj, _) = repository.supportMessages()
            supportUnread = obj?.optInt("unread_count", 0) ?: 0
        } catch (_: Exception) { }
        localPreviews = try { LocalStore.loadPreviews(context, session.userKey) } catch (_: Exception) { emptyMap() }
        loading = false
        applyCache()
    }

    // Мгновенный локальный слой «печатает...» в списке чатов: обновляется
    // на Dispatchers.Main.immediate прямо из WebSocket, без ожидания тика.
    var liveTypingPeers by remember { mutableStateOf(typingPeers) }
    LaunchedEffect(typingPeers) { liveTypingPeers = typingPeers }

    // WebSocket: мгновенно обновляем список чатов при новом сообщении,
    // а также статус «печатает...» / его снятие.
    LaunchedEffect(Unit) {
        try {
            RealtimeClient.events.collect { ev ->
                when (ev.type) {
                    "typing" -> {
                        val fromRaw = ev.json.optString("from_key", ev.json.optString("from", "")).trim()
                        val fromKey = fromRaw.lowercase().removePrefix("@")
                        val fromUsername = ev.json.optString("from_username", "").trim().lowercase().removePrefix("@")
                        val peerId = ev.json.optString("id", ev.json.optString("from_id", "")).trim().lowercase()
                        val myUsername = session.username.trim().lowercase().removePrefix("@")
                        val until = System.currentTimeMillis() + 4000L
                        withContext(Dispatchers.Main.immediate) {
                            val updated = liveTypingPeers.toMutableMap()
                            if (fromRaw.isNotEmpty() && fromRaw != session.userKey) {
                                updated[fromRaw] = until
                                if (fromKey.isNotEmpty()) updated[fromKey] = until
                            }
                            if (fromUsername.isNotEmpty() && fromUsername != myUsername) {
                                updated[fromUsername] = until
                                updated["@$fromUsername"] = until
                            }
                            if (peerId.isNotEmpty()) updated[peerId] = until
                            liveTypingPeers = updated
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
                                val cleaned = liveTypingPeers.filterKeys {
                                    it.trim().lowercase().removePrefix("@") !in normStop
                                }
                                if (cleaned.size != liveTypingPeers.size) liveTypingPeers = cleaned
                            }
                        }
                    }
                    "new_message", "message" -> {
                        // Пришло новое сообщение — сразу убираем «печатает...» у отправителя.
                        try {
                            val m = ev.json.optJSONObject("message")
                            val senderKey = m?.optString("user_key", "")?.trim() ?: ""
                            val senderUsername = (m?.optString("username", "")?.trim() ?: "")
                                .ifBlank { m?.optString("sender_username", "")?.trim() ?: "" }
                                .ifBlank { ev.json.optString("from_username", "").trim() }
                                .lowercase().removePrefix("@")
                            val myKey = session.userKey
                            val myUsername = session.username.trim().lowercase().removePrefix("@")
                            val stopKeys = listOfNotNull(
                                senderKey.takeIf { it.isNotEmpty() },
                                senderKey.takeIf { it.isNotEmpty() }?.lowercase(),
                                senderUsername.takeIf { it.isNotEmpty() },
                                senderUsername.takeIf { it.isNotEmpty() }?.let { "@$it" },
                                ev.json.optString("from_key", ev.json.optString("from", "")).trim().takeIf { it.isNotEmpty() },
                                m?.optString("code", "")?.takeIf { it.isNotEmpty() },
                            ).toSet()
                            val normStop = stopKeys.map { it.trim().lowercase().removePrefix("@") }.toSet()
                            if (normStop.isNotEmpty()) {
                                withContext(Dispatchers.Main.immediate) {
                                    val cleaned = liveTypingPeers.filterKeys {
                                        it.trim().lowercase().removePrefix("@") !in normStop
                                    }
                                    if (cleaned.size != liveTypingPeers.size) liveTypingPeers = cleaned
                                }
                            }
                            // Новое входящее сообщение возвращает удалённый чат обратно в список:
                            // убираем собеседника из deletedPeers (только для входящих, не своих).
                            val incoming = senderKey.isNotBlank() && senderKey != myKey
                            if (incoming) {
                                val ids = mutableListOf<String>()
                                ids.add(senderKey)
                                m?.optString("username", "")?.takeIf { it.isNotBlank() }?.let { ids.add(it) }
                                m?.optString("sender_username", "")?.takeIf { it.isNotBlank() }?.let { ids.add(it) }
                                ev.json.optString("from_username", "").takeIf { it.isNotBlank() }?.let { ids.add(it) }
                                ev.json.optString("peer", "").takeIf { it.isNotBlank() }?.let { ids.add(it) }
                                ids.removeAll { it.trim().lowercase().removePrefix("@") == myUsername }
                                LocalStore.removeDeletedPeer(context, session.userKey, ids)
                            }
                        } catch (_: Exception) { }
                        refresh()
                    }
                }
            }
        } catch (_: Exception) { }
    }

    // Тик для индикатора «печатает...» (WS-метка живёт 4.5 секунды).
    var typingNow by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            typingNow = System.currentTimeMillis()
        }
    }

    // Живой тик присутствия: пересчитываем «был(а) X мин назад» от текущего времени
    // устройства каждые 5 секунд по единому formatPresenceStatus.
    var presenceTick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            presenceTick++
        }
    }

    LaunchedEffect(Unit) {
        refresh()
        while (true) {
            // Статусы собеседников обновляются каждые 3 секунды.
            delay(3000)
            refresh()
            presenceTick++
        }
    }

    val q = searchQuery.trim().lowercase()
    fun isAutoGenerated(p: Person): Boolean {
        val n = p.nick.trim()
        return n.startsWith("Пользователь-") && p.username.isBlank()
    }
    fun isExactTag(p: Person, query: String): Boolean {
        val qq = query.trim().lowercase().removePrefix("@")
        if (qq.isBlank()) return false
        return p.code.lowercase() == qq || p.username.lowercase() == qq || p.nick.lowercase() == qq
    }
    fun isPersonVisible(p: Person, query: String): Boolean {
        if (!isAutoGenerated(p)) return true
        if (p.hasConversation) return true
        return isExactTag(p, query)
    }

    // «АльтСвязь · Новости»: создатель видит канал всегда (в списке чатов и во вкладке
    // «Каналы»), обычные пользователи — только после самостоятельной подписки.
    val showOfficialChannel = isCreatorUser || officialSubscribed
    val rows = mutableListOf<RowItem>()
    when (selectedFilter) {
        0 -> {
            // «Поддержка» и «Избранное» — для всех. Официальный канал добавляется
            // создателю сразу, а остальным — только после подписки.
            rows.add(RowItem.SupportInbox)
            // Закреплённый чат «Избранное» — личный E2EE-чат с самим собой.
            rows.add(RowItem.Favorites)
            if (showOfficialChannel) rows.add(RowItem.OfficialChannel)
            // В списке чатов — только реальные переписки; новые люди находятся через поиск.
            activePeople
                .distinctBy { it.username.lowercase().ifBlank { it.userKey } }
                .filter { it.hasConversation && isPersonVisible(it, searchQuery) }
                .forEach { rows.add(RowItem.PersonItem(it)) }
        }
        1 -> {
            // Закреплённый чат «Избранное» во вкладке «Личные».
            rows.add(RowItem.Favorites)
            activePeople
                .distinctBy { it.username.lowercase().ifBlank { it.userKey } }
                .filter { it.hasConversation && isPersonVisible(it, searchQuery) }
                .forEach { rows.add(RowItem.PersonItem(it)) }
        }
        2 -> {
            // Вкладка «Каналы»: создатель видит официальный канал всегда,
            // подписчики — после подписки. Остальные каналы находятся через
            // отдельную кнопку «🔍 Поиск каналов».
            if (showOfficialChannel) rows.add(RowItem.OfficialChannel)
            channels.forEach { rows.add(RowItem.UserChannel(it)) }
        }
    }
    val rowsFiltered = if (q.isBlank()) rows else rows.filter { item ->
        when (item) {
            is RowItem.PersonItem -> item.person.nick.lowercase().contains(q) ||
                item.person.code.lowercase().contains(q) ||
                item.person.username.lowercase().contains(q)
            is RowItem.UserChannel -> item.channel.title.lowercase().contains(q)
            is RowItem.OfficialChannel -> "АльтСвязь · Новости".lowercase().contains(q)
            is RowItem.SupportInbox -> "поддержка обращения".contains(q)
            is RowItem.Favorites -> "избранное заметки фото и файлы".contains(q)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = Background,
        topBar = {
            Column(modifier = Modifier.fillMaxWidth().background(Background).statusBarsPadding()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (deleteMode) {
                        Text(
                            "${selectedKeys.size} выбрано",
                            style = AltType.ScreenTitle,
                            color = InkMain,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { deleteMode = false; selectedKeys = emptySet() }) {
                            Text("Отмена", style = AltType.Body.copy(fontWeight = FontWeight.SemiBold), color = RoyalBlue)
                        }
                    } else {
                        Text(
                            "Чаты",
                            style = AltType.ScreenTitle,
                            color = InkMain,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = { deleteMode = true; selectedKeys = emptySet() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        ) {
                            Text("Изм.", style = AltType.Caption.copy(fontWeight = FontWeight.Medium), color = RoyalBlue)
                        }
                        Spacer(Modifier.width(4.dp))
                        RoundHeaderButton(
                            icon = Icons.Rounded.Search,
                            contentDescription = "Поиск",
                            onClick = { searchOpen = true; searchQuery = "" },
                        )
                        Spacer(Modifier.width(8.dp))
                        RoundHeaderButton(
                            icon = Icons.Rounded.Edit,
                            contentDescription = "Создать",
                            onClick = { createSheetOpen = true },
                        )
                    }
                }
                // Отдельная заметная кнопка каталога каналов во вкладке «Каналы».
                if (!deleteMode && selectedFilter == 2) {
                    Button(
                        onClick = { channelCatalogOpen = true },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 6.dp)
                            .height(44.dp),
                    ) {
                        Text(
                            "🔍 Поиск каналов",
                            style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (deleteMode) {
                Surface(color = Paper, shadowElevation = 2.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = {
                            activePeople = activePeople.filterNot { selectedKeys.contains(it.userKey) }
                            selectedKeys = emptySet()
                            deleteMode = false
                            applyCache()
                        }) {
                            Text("Прочитать все", style = AltType.Body.copy(fontWeight = FontWeight.Medium), color = RoyalBlue)
                        }
                        TextButton(
                            onClick = {
                                if (selectedKeys.isNotEmpty()) {
                                    val removed = activePeople.filter { selectedKeys.contains(it.userKey) }
                                    val ids = removed.flatMap { LocalStore.peerIdentifiers(it) }
                                    LocalStore.addDeletedPeers(context, session.userKey, ids)
                                    activePeople = activePeople.filterNot { selectedKeys.contains(it.userKey) }
                                }
                                selectedKeys = emptySet()
                                deleteMode = false
                                applyCache()
                            },
                        ) {
                            Text("Удалить", style = AltType.Body.copy(fontWeight = FontWeight.Medium), color = Error)
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            if (!deleteMode && selectedFilter == 0 && searchQuery.isBlank() && stories.isNotEmpty()) {
                StoriesRow(
                    stories = stories,
                    onOpenStory = { openStoryViewer(it) },
                )
            }
            FilterCapsules(
                selected = selectedFilter,
                onSelect = { selectedFilter = it },
            )
            if (loading) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp)
                }
            } else if (rowsFiltered.isEmpty() && (selectedFilter == 1 || searchQuery.isBlank() && selectedFilter == 0)) {
                if (selectedFilter == 1) {
                    EmptyCompanionCard(onFind = { searchOpen = true; searchQuery = "" })
                } else {
                    EmptyStateBlock()
                }
            } else if (rowsFiltered.isEmpty()) {
                EmptyStateBlock()
            } else {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Paper),
                        contentPadding = PaddingValues(bottom = 4.dp),
                    ) {
                        itemsIndexed(rowsFiltered) { index, item ->
                            when (item) {
                                is RowItem.SupportInbox -> {
                                    SupportRow(unread = supportUnread, isCreator = isCreatorUser, onClick = onOpenSupport)
                                }
                                is RowItem.Favorites -> FavoritesRow(
                                    onClick = { onOpenChat(session.userKey, "Избранное", null) },
                                )
                                is RowItem.OfficialChannel -> ChatRow(
                                    title = "АльтСвязь · Новости",
                                    subtitle = "Официальный канал обновлений",
                                    avatarSeed = "altsvyaz-channel",
                                    isChannel = true,
                                    brandKind = BrandKind.CHANNEL,
                                    showVerified = true,
                                    online = false,
                                    selected = false,
                                    deleteMode = false,
                                    onClick = { onOpenChat("channel", "АльтСвязь · Новости", null) },
                                    onToggleSelect = {},
                                )
                                is RowItem.UserChannel -> ChatRow(
                                    title = item.channel.title,
                                    subtitle = "канал",
                                    avatarSeed = item.channel.id.toString(),
                                    isChannel = true,
                                    brandKind = null,
                                    showVerified = false,
                                    online = false,
                                    selected = false,
                                    deleteMode = false,
                                    onClick = { onOpenChat("userchannel:${item.channel.id}", item.channel.title, null) },
                                    onToggleSelect = {},
                                )
                                is RowItem.PersonItem -> {
                                    val p = item.person
                                    val humanNick = humanUsername(p.nick)
                                    val name = cleanDisplayName(
                                        humanNick.ifBlank { humanUsername(p.username) }.ifBlank { p.code },
                                        "Пользователь",
                                    )
                                    // «печатает...» приходит мгновенно по WebSocket (typingPeers, TTL 4 с)
                                    // и не затирается фоновым обновлением списка чатов.
                                    val nowMs = typingNow
                                    val peerTypingNow = p.isTyping || run {
                                        val peerKeys = listOf(
                                            p.userKey,
                                            p.code,
                                            p.username,
                                        ).map { it.trim().trimStart('@').lowercase() }
                                            .filter { it.isNotEmpty() }
                                            .toSet()
                                        liveTypingPeers.any { (k, until) ->
                                            until > nowMs && k.trim().trimStart('@').lowercase() in peerKeys
                                        }
                                    }
                                    // Превью последнего сообщения: серверное (расшифровываем E2EE)
                                    // или локально закэшированное из открытого диалога.
                                    val serverPreview = remember(p.lastMessage, p.publicKey, session.userKey) {
                                        val raw = p.lastMessage
                                        when {
                                            raw.isBlank() -> ""
                                            CryptoManager.isEncrypted(raw) ->
                                                CryptoManager.decryptForDisplay(context, session.userKey, p.publicKey, raw)
                                            else -> safeMessageText(raw)
                                        }
                                    }
                                    val localPreview = listOf(p.code, p.userKey, p.username, "@${p.username}")
                                        .filter { it.isNotBlank() }
                                        .firstNotNullOfOrNull { localPreviews[LocalStore.dialogKey(it)] }
                                        .orEmpty()
                                    val lastPreview = serverPreview.ifBlank { localPreview }
                                    val status = formatPresenceStatus(p.isOnline, p.lastSeenAt, p.gender)
                                    val isCreatorPerson = DeviceUtils.isCreator(p.username)
                                    ChatRow(
                                        title = name,
                                        subtitle = when {
                                            peerTypingNow -> "печатает..."
                                            lastPreview.isNotBlank() -> lastPreview
                                            else -> if (p.isOnline) "в сети" else status
                                        },
                                        subtitleColor = when {
                                            peerTypingNow || p.isOnline -> Color(0xFF1A6DFF)
                                            else -> Color(0xFF64748B)
                                        },
                                        subtitleWeight = if (peerTypingNow || p.isOnline) FontWeight.Medium else FontWeight.Normal,
                                        typing = peerTypingNow,
                                        avatarSeed = name.ifEmpty { p.code },
                                        avatarUrl = p.avatarUrl,
                                        isChannel = false,
                                        showVerified = p.verified || isCreatorPerson,
                                        online = p.isOnline,
                                        onlineDot = false,
                                        time = chatTime(p.lastSeenAt),
                                        unreadCount = p.unreadCount,
                                        selected = selectedKeys.contains(p.userKey),
                                        deleteMode = deleteMode,
                                        onClick = {
                                            if (deleteMode) {
                                                selectedKeys = if (selectedKeys.contains(p.userKey)) selectedKeys - p.userKey else selectedKeys + p.userKey
                                            } else {
                                                onOpenChat(p.code.ifBlank { p.userKey }, name, p)
                                            }
                                        },
                                        onToggleSelect = {
                                            selectedKeys = if (selectedKeys.contains(p.userKey)) selectedKeys - p.userKey else selectedKeys + p.userKey
                                        },
                                    )
                                }
                            }
                            if (index < rowsFiltered.lastIndex) {
                                HorizontalDivider(
                                    color = Hairline,
                                    thickness = 0.5.dp,
                                    modifier = Modifier.padding(start = 80.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (createSheetOpen) {
        ModalBottomSheet(
            onDismissRequest = { createSheetOpen = false },
            containerColor = Paper,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                Text("Создать", style = AltType.SectionTitle, color = InkMain, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
                SheetAction(icon = Icons.Rounded.EditNote, title = "Новый чат", subtitle = "Найти собеседника по @username") {
                    createSheetOpen = false
                    searchOpen = true
                    searchQuery = ""
                }
                HorizontalDivider(color = Hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 52.dp))
                SheetAction(icon = Icons.Rounded.Verified, title = "Создать канал", subtitle = "Официальный канал обновлений") {
                    createSheetOpen = false
                    channelPromptOpen = true
                }
            }
        }
    }

    if (channelPromptOpen) {
        Dialog(onDismissRequest = { channelPromptOpen = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.padding(horizontal = 24.dp)) {
                Column(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                    Text("Создать канал", style = AltType.SectionTitle, color = InkMain)
                    Spacer(Modifier.height(16.dp))
                    OutlinedTextField(
                        value = channelTitle,
                        onValueChange = { channelTitle = it },
                        placeholder = { Text("Название канала", style = AltType.Body, color = InkTertiary) },
                        textStyle = AltType.Body,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SearchBg,
                            unfocusedContainerColor = SearchBg,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = RoyalBlue,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = channelDesc,
                        onValueChange = { channelDesc = it },
                        placeholder = { Text("Описание (необязательно)", style = AltType.Body, color = InkTertiary) },
                        textStyle = AltType.Body,
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SearchBg,
                            unfocusedContainerColor = SearchBg,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = RoyalBlue,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { channelPromptOpen = false }) {
                            Text("Отмена", style = AltType.Body, color = InkSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val t = channelTitle.trim()
                                if (t.isEmpty()) return@Button
                                scope.launch {
                                    try {
                                        val (_, ok) = repository.createChannel(t, channelDesc.trim())
                                        if (ok) {
                                            channels = repository.channels()
                                            applyCache()
                                            channelPromptOpen = false
                                            channelTitle = ""
                                            channelDesc = ""
                                        }
                                    } catch (_: Exception) { }
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        ) { Text("Создать", style = AltType.Body.copy(fontWeight = FontWeight.SemiBold), color = Color.White) }
                    }
                }
            }
        }
    }

    // Поиск — плавный выезд справа (260 мс), назад — плавный уезд вправо (240 мс).
    AnimatedVisibility(
        visible = searchOpen,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = tween(260, easing = FastOutSlowInEasing),
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = tween(240, easing = FastOutSlowInEasing),
        ),
    ) {
        SearchOverlay(
            catalog = catalog,
            repository = repository,
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onDismiss = { searchOpen = false },
            onOpenChat = { code, title, peer ->
                searchOpen = false
                onOpenChat(code, title, peer)
            },
            onOpenChannelCatalog = {
                searchOpen = false
                channelCatalogOpen = true
            },
        )
    }

    // Каталог публичных каналов («🔍 Поиск каналов»): тот же плавный выезд справа.
    AnimatedVisibility(
        visible = channelCatalogOpen,
        enter = slideInHorizontally(
            initialOffsetX = { it },
            animationSpec = tween(260, easing = FastOutSlowInEasing),
        ),
        exit = slideOutHorizontally(
            targetOffsetX = { it },
            animationSpec = tween(240, easing = FastOutSlowInEasing),
        ),
    ) {
        ChannelSearchScreen(
            session = session,
            repository = repository,
            onDismiss = { channelCatalogOpen = false },
            onOpenOfficial = { title ->
                channelCatalogOpen = false
                onOpenChat("channel", title, null)
            },
            onOpenUserChannel = { ch ->
                channelCatalogOpen = false
                onOpenChat("userchannel:${ch.id}", ch.title, null)
            },
            onOpenChat = { p ->
                channelCatalogOpen = false
                onOpenChat(p.code.ifBlank { p.userKey }, p.nick.ifEmpty { p.username.ifEmpty { p.code } }, p)
            },
            onSubscriptionChanged = { subscribed ->
                officialSubscribed = subscribed
                applyCache()
            },
        )
    }
    }

    // Полноэкранный просмотрщик историй (5 секунд на историю)
    if (viewerStories.isNotEmpty()) {
        StoryViewer(
            stories = viewerStories,
            startIndex = viewerIndex,
            onClose = { closeViewer() },
        )
    }
}

/** Время последней активности в ленте чатов (11.sp Medium). */
private fun chatTime(epochSec: Long): String {
    if (epochSec <= 0) return ""
    val cal = Calendar.getInstance().apply { timeInMillis = epochSec * 1000L }
    val now = Calendar.getInstance()
    val sameDay = cal.get(Calendar.YEAR) == now.get(Calendar.YEAR) &&
        cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    return if (sameDay) {
        String.format(Locale.getDefault(), "%02d:%02d", cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    } else {
        SimpleDateFormat("dd.MM", Locale.getDefault()).format(cal.time)
    }
}

@Composable
private fun RoundHeaderButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(SearchBg)
            .pressSpring { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = InkMain, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun SearchOverlay(
    catalog: List<Person>,
    repository: NetworkRepository,
    query: String,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenChat: (code: String, title: String, peer: Person?) -> Unit,
    onOpenChannelCatalog: () -> Unit = {},
) {
    val q = query.trim().lowercase().removePrefix("@")
    // Поиск людей и каналов — от 2 символов, дебаунс 250 мс, без клиентской фильтрации.
    val tooShort = q.length == 1
    // Поиск людей и каналов только по введённому запросу — не показываем всех подряд.
    var liveResults by remember { mutableStateOf<List<Person>>(emptyList()) }
    var channelResults by remember { mutableStateOf<List<Channel>>(emptyList()) }
    // Официальный канал приходит с сервера только при совпадении запроса
    // («АльтСвязь», «Новости» и т.п.) — без жёстко прописанного списка.
    var officialChannel by remember { mutableStateOf<JSONObject?>(null) }
    var searching by remember { mutableStateOf(false) }
    // Живой тик статуса присутствия в результатах поиска — единый formatPresenceStatus.
    var presenceTick by remember { mutableStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(5000)
            presenceTick++
        }
    }
    LaunchedEffect(q) {
        if (q.isBlank() || q.length < 2) {
            liveResults = emptyList()
            channelResults = emptyList()
            officialChannel = null
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(250)
        try {
            val (people, channel) = repository.searchDirectory(q)
            liveResults = people
                .distinctBy { it.userKey.ifBlank { it.username.lowercase().ifBlank { it.code } } }
            officialChannel = channel
        } catch (_: Exception) { }
        try {
            channelResults = repository.channels(q)
        } catch (_: Exception) { }
        searching = false
    }
    val filtered = liveResults
    val officialTitle = officialChannel?.optString("title")?.takeIf { it.isNotBlank() }
        ?: "АльтСвязь · Новости"
    val officialSubscribed = officialChannel?.optBoolean("subscribed", false) == true
    Surface(color = Background, modifier = Modifier.fillMaxSize()) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад", tint = InkMain, modifier = Modifier.size(24.dp))
                    }
                    Text("Поиск", style = AltType.ScreenTitle, color = InkMain)
                    Spacer(Modifier.width(8.dp))
                    if (searching) {
                        CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    }
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Имя, @username или название канала…", style = AltType.Body, color = InkTertiary) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp)) },
                    textStyle = AltType.Body,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Paper,
                        unfocusedContainerColor = Paper,
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        cursorColor = RoyalBlue,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
                // Заметная кнопка каталога публичных каналов прямо в окне поиска.
                Button(
                    onClick = onOpenChannelCatalog,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                        .height(44.dp),
                ) {
                    Text(
                        "🔍 Поиск каналов",
                        style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                }
                val hasAnything = !tooShort && (officialChannel != null || channelResults.isNotEmpty() || filtered.isNotEmpty())
                if (q.isBlank() || tooShort || (filtered.isEmpty() && !hasAnything) || (searching && !hasAnything)) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier.size(56.dp).background(SearchBg, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(24.dp))
                            }
                            Text(
                                when {
                                    q.isBlank() -> "Введите имя, @username или название канала"
                                    tooShort -> "Введите минимум 2 символа для поиска"
                                    searching -> "Ищем…"
                                    else -> "Никого не найдено"
                                },
                                style = AltType.Body, color = InkSecondary, modifier = Modifier.padding(top = 12.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp),
                    ) {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(16.dp)).background(Paper),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            if (officialChannel != null) {
                                item(key = "official_channel") {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenChat("channel", officialTitle, null) }
                                            .padding(horizontal = 16.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        AvatarCircle(
                                            seed = "altsvyaz-channel",
                                            size = 54,
                                            isChannel = true,
                                            showOnline = false,
                                            bitmap = null,
                                            modifier = Modifier.size(54.dp),
                                        )
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    officialTitle,
                                                    style = AltType.ItemTitle,
                                                    color = InkMain,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false),
                                                )
                                                Icon(
                                                    Icons.Rounded.Verified,
                                                    contentDescription = "Официальный канал",
                                                    tint = RoyalBlue,
                                                    modifier = Modifier.padding(start = 4.dp).size(16.dp),
                                                )
                                            }
                                            Text(
                                                if (officialSubscribed) "Официальный канал · вы подписаны"
                                                else "Официальный канал · откройте и нажмите «Подписаться»",
                                                style = AltType.Caption,
                                                color = InkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    HorizontalDivider(color = Hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 80.dp))
                                }
                            }
                            itemsIndexed(channelResults, key = { index, ch -> "channel_${ch.id}_$index" }) { index, ch ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenChat("userchannel:${ch.id}", ch.title, null) }
                                        .padding(horizontal = 16.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AvatarCircle(
                                        seed = ch.id.toString(),
                                        size = 54,
                                        isChannel = true,
                                        showOnline = false,
                                        bitmap = null,
                                        modifier = Modifier.size(54.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            ch.title,
                                            style = AltType.ItemTitle,
                                            color = InkMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            if (ch.description.isNotBlank()) "Канал · ${ch.description}" else "Канал",
                                            style = AltType.Caption,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (index < channelResults.lastIndex || filtered.isNotEmpty()) {
                                    HorizontalDivider(color = Hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 80.dp))
                                }
                            }
                            itemsIndexed(filtered, key = { index, p -> "${p.userKey.ifBlank { p.code }}_$index" }) { index, p ->
                                val name = cleanDisplayName(
                                    humanUsername(p.nick).ifBlank { humanUsername(p.username) }.ifBlank { p.code },
                                    "Пользователь",
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenChat(p.code.ifBlank { p.userKey }, name, p) }
                                        .padding(horizontal = 16.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AvatarCircle(
                                        seed = name,
                                        size = 54,
                                        isChannel = false,
                                        showOnline = p.isOnline || isRecentlyOnline(p.isOnline, p.lastSeenAt),
                                        bitmap = remember(p.avatarUrl) { decodeBase64Image(p.avatarUrl) },
                                        modifier = Modifier.size(54.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                name,
                                                style = AltType.ItemTitle,
                                                color = InkMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            if (p.verified || DeviceUtils.isCreator(p.username)) {
                                                Icon(
                                                    Icons.Rounded.Verified,
                                                    contentDescription = "Подтверждён",
                                                    tint = RoyalBlue,
                                                    modifier = Modifier.padding(start = 4.dp).size(16.dp),
                                                )
                                            }
                                        }
                                        val preview = remember(p.isTyping, p.isOnline, p.lastSeenAt, p.gender, presenceTick) {
                                            if (p.isTyping) "✍️ печатает…"
                                            else formatPresenceStatus(p.isOnline, p.lastSeenAt, p.gender)
                                        }
                                        val previewOnline = p.isOnline && !p.isTyping && preview == "в сети"
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (p.username.isNotBlank()) {
                                                Text(
                                                    "@${p.username} · ",
                                                    style = AltType.Caption,
                                                    color = if (p.isTyping || p.isOnline) Color(0xFF1A6DFF) else Color(0xFF64748B),
                                                    fontWeight = if (p.isTyping || p.isOnline) FontWeight.Medium else FontWeight.Normal,
                                                    maxLines = 1,
                                                )
                                            }
                                            if (previewOnline) {
                                                Box(
                                                    Modifier
                                                        .size(7.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(0xFF22C55E)),
                                                )
                                                Spacer(Modifier.width(4.dp))
                                            }
                                            Text(
                                                preview,
                                                style = AltType.Caption,
                                                color = if (p.isTyping || p.isOnline) Color(0xFF1A6DFF) else Color(0xFF64748B),
                                                fontWeight = if (p.isTyping || p.isOnline) FontWeight.Medium else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                    val t = chatTime(p.lastSeenAt)
                                    if (t.isNotEmpty()) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(t, style = AltType.Meta, color = InkTertiary)
                                    }
                                }
                                if (index < filtered.lastIndex) {
                                    HorizontalDivider(
                                        color = Hairline,
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 80.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
}

@Composable
private fun StoriesRow(
    stories: List<Story>,
    onOpenStory: (Story) -> Unit,
) {
    val ringBrush = Brush.sweepGradient(
        listOf(
            Color(0xFF1A6DFF), Color(0xFF4D8DFF), Color(0xFF93B8FF),
            Color(0xFFEBF3FF), Color(0xFF0D55D8), Color(0xFF1A6DFF),
        ),
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Истории пользователей
        stories.forEach { story ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
                Box(
                    modifier = Modifier
                        .size(58.dp)
                        .background(ringBrush, CircleShape)
                        .padding(2.dp)
                        .clickable { onOpenStory(story) },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .background(Paper, CircleShape)
                            .padding(2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        val bmp = remember(story.imageB64) { decodeBase64Image(story.imageB64) }
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = story.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(50.dp).clip(CircleShape),
                            )
                        } else {
                            AvatarCircle(
                                seed = story.displayName.ifBlank { story.username },
                                size = 50,
                                bitmap = remember(story.avatarB64) { decodeBase64Image(story.avatarB64) },
                                modifier = Modifier.size(50.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    story.displayName.ifBlank { story.username }.ifBlank { "Аноним" },
                    style = AltType.Meta,
                    color = InkMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun StoryViewer(
    stories: List<Story>,
    startIndex: Int,
    onClose: () -> Unit,
) {
    var index by remember(stories) { mutableStateOf(startIndex.coerceIn(0, (stories.size - 1).coerceAtLeast(0))) }
    var progress by remember(index) { mutableStateOf(0f) }
    val story = stories.getOrNull(index) ?: return

    LaunchedEffect(index) {
        progress = 0f
        val steps = 100
        for (i in 1..steps) {
            delay(50)
            progress = i / steps.toFloat()
        }
        if (index < stories.lastIndex) index++ else onClose()
    }

    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(modifier = Modifier.fillMaxSize().background(Color(0xFF000000))) {
            val bmp = remember(story.imageB64) { decodeBase64Image(story.imageB64) }
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "История",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(modifier = Modifier.fillMaxSize().background(Color(0xFF111C33)), contentAlignment = Alignment.Center) {
                    Text("Нет изображения", style = AltType.Body, color = Color.White.copy(alpha = 0.7f))
                }
            }
            // Надпись сверху: имя/@username + закрыть
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 30.dp).align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AvatarCircle(
                    seed = story.displayName.ifBlank { story.username },
                    size = 36,
                    bitmap = remember(story.avatarB64) { decodeBase64Image(story.avatarB64) },
                    modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        story.displayName.ifBlank { story.username }.ifBlank { "Аноним" },
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        style = AltType.Caption,
                    )
                    if (story.username.isNotBlank()) {
                        Text("@${story.username}", color = Color.White.copy(alpha = 0.75f), style = AltType.Meta)
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                }
            }
            // Прогресс-бар историй
            Row(
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp).align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                stories.indices.forEach { i ->
                    val frac = when {
                        i < index -> 1f
                        i == index -> progress
                        else -> 0f
                    }
                    Box(modifier = Modifier.weight(1f).height(3.dp).background(Color.White.copy(alpha = 0.3f), RoundedCornerShape(2.dp))) {
                        Box(modifier = Modifier.fillMaxWidth(frac).height(3.dp).background(Color.White, RoundedCornerShape(2.dp)))
                    }
                }
            }
            // Подпись
            if (story.caption.isNotBlank()) {
                Text(
                    story.caption,
                    color = Color.White,
                    style = AltType.Body,
                    lineHeight = 21.sp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.45f))
                        .padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyStateBlock() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier.size(56.dp).background(SearchBg, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(24.dp))
            }
            Text(
                "Ничего не найдено",
                style = AltType.Body,
                color = InkSecondary,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
    }
}

@Composable
private fun EmptyCompanionCard(onFind: () -> Unit) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp),
        ) {
            Box(
                modifier = Modifier.size(56.dp).background(RoyalBlue.copy(alpha = 0.10f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(24.dp))
            }
            Text(
                "Пока нет активных чатов",
                style = AltType.SectionTitle,
                color = InkMain,
                modifier = Modifier.padding(top = 16.dp),
            )
            Text(
                "Найдите собеседника по имени или @username, чтобы начать общение.",
                style = AltType.Caption,
                color = InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp),
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onFind,
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text("Найти собеседника", style = AltType.Body.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
            }
        }
    }
}

private sealed class RowItem {
    object SupportInbox : RowItem()
    object Favorites : RowItem()
    object OfficialChannel : RowItem()
    data class UserChannel(val channel: Channel) : RowItem()
    data class PersonItem(val person: Person) : RowItem()
}

@Composable
private fun FilterCapsules(selected: Int, onSelect: (Int) -> Unit) {
    val filters = listOf("Все", "Личные", "Каналы")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        filters.forEachIndexed { idx, label ->
            val active = selected == idx
            Box(
                modifier = Modifier
                    .height(32.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (active) RoyalBlue.copy(alpha = 0.12f) else Color.Transparent)
                    .pressSpring { onSelect(idx) }
                    .padding(horizontal = 14.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = AltType.Caption.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (active) RoyalBlue else InkSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun SheetAction(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .background(RoyalBlue.copy(alpha = 0.10f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = AltType.Body.copy(fontWeight = FontWeight.Medium), color = InkMain)
            Text(subtitle, style = AltType.Caption, color = InkSecondary)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SupportRow(unread: Int, isCreator: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ru.neurorodion.altsvyaz.ui.components.SupportAvatar(size = 54, modifier = Modifier.size(54.dp))
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Поддержка", style = AltType.ItemTitle, color = InkMain, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                ru.neurorodion.altsvyaz.ui.components.VerifiedBadge(size = 17.dp)
            }
            Text(
                when {
                    unread > 0 -> "Новых обращений: $unread"
                    isCreator -> "Обращения пользователей"
                    else -> "Чат с поддержкой"
                },
                style = AltType.Caption,
                color = if (unread > 0) Error else InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (unread > 0) {
            Box(
                modifier = Modifier.background(Error, RoundedCornerShape(10.dp)).padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text("$unread", style = AltType.Meta, color = Color.White)
            }
        }
    }
}

/** Закреплённый чат «Избранное»: синяя круглая аватарка и белая иконка закладки. */
@Composable
private fun FavoritesRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Paper)
            .pressSpring { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(CircleShape)
                .background(RoyalBlue),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Rounded.Bookmark,
                contentDescription = "Избранное",
                tint = Color.White,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                "Избранное",
                style = AltType.ItemTitle,
                color = InkMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                "Заметки, фото и файлы",
                style = AltType.Caption,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun ChatRow(
    title: String,
    subtitle: String,
    subtitleColor: Color = InkSecondary,
    subtitleWeight: FontWeight = FontWeight.Normal,
    typing: Boolean = false,
    avatarSeed: String,
    avatarUrl: String = "",
    isChannel: Boolean,
    showVerified: Boolean,
    brandKind: BrandKind? = null,
    online: Boolean,
    onlineDot: Boolean = false,
    time: String = "",
    unreadCount: Int = 0,
    selected: Boolean,
    deleteMode: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
) {
    val bitmap = remember(avatarUrl) { decodeBase64Image(avatarUrl) }
    // Чистая строка списка чатов в стиле свежего Telegram: без рамок и обводок.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Paper)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (deleteMode && !isChannel) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (selected) RoyalBlue else Color.Transparent)
                    .border(1.5.dp, if (selected) RoyalBlue else Hairline, CircleShape)
                    .clickable { onToggleSelect() },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
            Spacer(Modifier.width(10.dp))
        }
        if (brandKind != null) {
            BrandAvatar(
                kind = brandKind,
                size = 54,
                modifier = Modifier.size(54.dp),
            )
        } else {
            AvatarCircle(
                seed = avatarSeed,
                size = 54,
                isChannel = isChannel,
                showOnline = online,
                bitmap = bitmap,
                modifier = Modifier.size(54.dp),
            )
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        title,
                        style = AltType.ItemTitle,
                        color = InkMain,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (showVerified) {
                        VerifiedBadge(
                            size = 16.dp,
                            tint = RoyalBlue,
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
                if (time.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(time, style = AltType.Meta, color = InkTertiary, maxLines = 1)
                }
            }
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(modifier = Modifier.weight(1f)) {
                    if (typing) {
                        // Собеседник печатает: анимированные три синие точки + «печатает...».
                        TypingStatusRow(
                            dotSize = 5.dp,
                            bounce = 3.dp,
                            textColor = Color(0xFF2563EB),
                        )
                    } else {
                        Text(
                            subtitle,
                            style = AltType.Caption,
                            color = subtitleColor,
                            fontWeight = subtitleWeight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (unreadCount > 0) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                            .background(RoyalBlue, CircleShape)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            if (unreadCount > 99) "99+" else "$unreadCount",
                            style = AltType.Meta,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
