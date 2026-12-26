package ru.neurorodion.altsvyaz.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.Channel
import ru.neurorodion.altsvyaz.data.Message
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.OfficialChannelInfo
import ru.neurorodion.altsvyaz.data.Person
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.pressSpring
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg

/** Правильное склонение «N подписчик / подписчика / подписчиков». */
internal fun subscribersLabel(count: Int): String {
    val n = count.coerceAtLeast(0)
    val mod100 = n % 100
    val mod10 = n % 10
    val word = when {
        mod100 in 11..14 -> "подписчиков"
        mod10 == 1 -> "подписчик"
        mod10 in 2..4 -> "подписчика"
        else -> "подписчиков"
    }
    return "$n $word"
}

/** Подсветка совпавших букв запроса синим (#1A6DFF, Bold), как в Truba. */
private fun highlightMatch(text: String, query: String): AnnotatedString {
    val q = query.trim()
    if (q.isEmpty()) return AnnotatedString(text)
    val lower = text.lowercase()
    val ql = q.lowercase()
    return buildAnnotatedString {
        var start = 0
        while (start < text.length) {
            val idx = lower.indexOf(ql, start)
            if (idx < 0) {
                append(text.substring(start))
                break
            }
            if (idx > start) append(text.substring(start, idx))
            withStyle(SpanStyle(color = Color(0xFF1A6DFF), fontWeight = FontWeight.Bold)) {
                append(text.substring(idx, idx + q.length))
            }
            start = idx + q.length
        }
    }
}

private val SearchTabs = listOf("Все", "Чаты", "Каналы", "Медиа")
private const val SearchTabAll = 0
private const val SearchTabChats = 1
private const val SearchTabChannels = 2
private const val SearchTabMedia = 3

/** Минимальная длина запроса для поиска новых пользователей по нику. */
private const val UserSearchMinLen = 4
/** Поиск по своим чатам и каналам работает сразу (с любой длины запроса). */

/**
 * Экран «Поиск» в стиле Truba:
 *  - вкладки-чипсы под полем: Все · Чаты · Каналы · Медиа;
 *  - совпавшие буквы запроса подсвечиваются синим (#1A6DFF, Bold);
 *  - свои чаты и каналы ищутся сразу, новые пользователи по нику — с 4 символов.
 */
@Composable
fun ChannelSearchScreen(
    session: Session,
    repository: NetworkRepository,
    onDismiss: () -> Unit,
    onOpenOfficial: (String) -> Unit,
    onOpenUserChannel: (Channel) -> Unit,
    onSubscriptionChanged: (Boolean) -> Unit = {},
    onOpenChat: (String, String) -> Unit = { _, _ -> },
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var tab by remember { mutableStateOf(SearchTabAll) }
    var loading by remember { mutableStateOf(true) }
    var official by remember { mutableStateOf(OfficialChannelInfo()) }
    var channels by remember { mutableStateOf<List<Channel>>(emptyList()) }
    var myPeople by remember { mutableStateOf<List<Person>>(emptyList()) }
    var foundUsers by remember { mutableStateOf<List<Person>>(emptyList()) }
    var mediaItems by remember { mutableStateOf<List<Pair<Person, Message>>>(emptyList()) }
    var mediaLoading by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf("") }

    suspend fun load() {
        try {
            val cat = repository.channelCatalog(query.trim())
            official = cat.official
            channels = cat.channels
            loadError = ""
        } catch (_: Exception) {
            loadError = "Не удалось загрузить каталог каналов"
        }
        loading = false
    }

    // Свои чаты загружаем один раз — поиск по ним работает сразу.
    LaunchedEffect(Unit) {
        try { myPeople = repository.activePeople() } catch (_: Exception) { }
    }

    LaunchedEffect(query) {
        delay(180)
        load()
        // Поиск новых пользователей по нику — только при длине запроса >= 4 символов.
        val q = query.trim()
        if (q.length >= UserSearchMinLen) {
            try {
                val (users, _) = repository.searchDirectory(q)
                foundUsers = users
            } catch (_: Exception) {
                foundUsers = emptyList()
            }
        } else {
            foundUsers = emptyList()
        }
    }

    // Медиа из своих переписок — подгружаем при открытии вкладки «Медиа» или вводе запроса.
    LaunchedEffect(tab, myPeople) {
        if ((tab == SearchTabMedia || tab == SearchTabAll) && mediaItems.isEmpty() && myPeople.isNotEmpty() && !mediaLoading) {
            mediaLoading = true
            try {
                val acc = mutableListOf<Pair<Person, Message>>()
                myPeople.filter { it.code.isNotBlank() }.take(10).forEach { p ->
                    try {
                        val (msgs, _) = repository.dmMessages(p.code)
                        msgs.filter { it.attachmentType == "image" || it.attachmentType == "video_note" }
                            .forEach { m -> acc.add(p to m) }
                    } catch (_: Exception) { }
                }
                mediaItems = acc
            } catch (_: Exception) { }
            mediaLoading = false
        }
    }

    fun toggleSubscribe() {
        if (busy) return
        busy = true
        val wantUnsubscribe = official.subscribed
        scope.launch {
            try {
                val (resp, ok) = repository.subscribeChannel(unsubscribe = wantUnsubscribe)
                if (ok) {
                    val newSub = resp?.optBoolean("subscribed", !wantUnsubscribe) ?: !wantUnsubscribe
                    val fallbackCount = official.subscribers + if (newSub) 1 else -1
                    val count = resp?.optInt("subscribers", fallbackCount) ?: fallbackCount
                    official = official.copy(
                        subscribed = newSub,
                        subscribers = count.coerceAtLeast(0),
                    )
                    onSubscriptionChanged(newSub)
                    Toast.makeText(
                        context,
                        if (newSub) "Вы подписались на «${official.title}»" else "Подписка отменена",
                        Toast.LENGTH_SHORT,
                    ).show()
                }
            } catch (_: Exception) { }
            busy = false
        }
    }

    val q = query.trim().lowercase()
    val officialMatches = q.isBlank() ||
        official.title.lowercase().contains(q) ||
        official.subtitle.lowercase().contains(q) ||
        "альтсвязь".contains(q) || "новости".contains(q)
    val filteredChannels = if (q.isBlank()) channels else channels.filter {
        it.title.lowercase().contains(q) || it.description.lowercase().contains(q)
    }
    // Свои чаты — поиск сразу, с любой длины запроса.
    val chatMatches = myPeople.filter { p ->
        q.isBlank() || p.nick.lowercase().contains(q) || p.username.lowercase().contains(q) || p.code.lowercase().contains(q)
    }
    val userMatches = foundUsers.filter { u ->
        q.length >= UserSearchMinLen &&
            (u.nick.lowercase().contains(q) || u.username.lowercase().contains(q)) &&
            chatMatches.none { it.userKey == u.userKey }
    }
    val mediaMatches = mediaItems.filter { (p, m) ->
        q.isBlank() || p.nick.lowercase().contains(q) || m.text.lowercase().contains(q)
    }
    val showChats = tab == SearchTabAll || tab == SearchTabChats
    val showChannels = tab == SearchTabAll || tab == SearchTabChannels
    val showMedia = (tab == SearchTabAll || tab == SearchTabMedia) && mediaMatches.isNotEmpty()

    Surface(color = Background, modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        tint = InkMain,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Поиск", style = AltType.ScreenTitle, color = InkMain)
                    Text("Чаты, каналы, люди и медиа", style = AltType.Caption, color = InkSecondary)
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск по чатам, каналам, @username…", style = AltType.Body, color = InkTertiary) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp))
                },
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

            // Вкладки-чипсы под полем поиска: Все · Чаты · Каналы · Медиа
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(8.dp),
            ) {
                SearchTabs.forEachIndexed { index, title ->
                    val selected = tab == index
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (selected) RoyalBlue else Paper)
                            .pressSpring { tab = index }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Text(
                            title,
                            fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) Color.White else InkSecondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            if (loading) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp)
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Paper),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        // ---- Чаты и пользователи ----
                        if (showChats && chatMatches.isNotEmpty()) {
                            item(key = "hdr_chats") { SectionHeader("Чаты") }
                            itemsIndexed(chatMatches, key = { i, p -> "chat_${p.userKey}_$i" }) { index, p ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenChat(p.code, p.nick.ifEmpty { p.username }) }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AvatarCircle(
                                        seed = p.nick.ifEmpty { p.code },
                                        size = 50,
                                        showOnline = p.isOnline,
                                        bitmap = remember(p.avatarUrl) { decodeBase64Image(p.avatarUrl) },
                                        modifier = Modifier.size(50.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                highlightMatch(p.nick.ifEmpty { p.code }, query),
                                                style = AltType.ItemTitle,
                                                color = InkMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            // У системного чата «Избранное» (свой профиль) галочки нет.
                                            if (p.verified && p.userKey != session.userKey) {
                                                VerifiedBadge(size = 16.dp, tint = RoyalBlue, modifier = Modifier.padding(start = 4.dp))
                                            }
                                        }
                                        val sub = buildString {
                                            if (p.username.isNotBlank()) append("@${p.username}")
                                            if (p.isOnline) { if (isNotEmpty()) append(" · "); append("в сети") }
                                        }
                                        if (sub.isNotBlank()) {
                                            Text(
                                                highlightMatch(sub, query),
                                                style = AltType.Caption,
                                                color = if (p.isOnline) Color(0xFF1A6DFF) else InkSecondary,
                                                fontWeight = if (p.isOnline) FontWeight.Medium else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                RowDivider(index < chatMatches.lastIndex)
                            }
                        }

                        if (showChats && userMatches.isNotEmpty()) {
                            item(key = "hdr_users") { SectionHeader("Пользователи") }
                            itemsIndexed(userMatches, key = { i, u -> "user_${u.userKey}_$i" }) { index, u ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenChat(u.code, u.nick.ifEmpty { u.username }) }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    AvatarCircle(
                                        seed = u.nick.ifEmpty { u.code },
                                        size = 50,
                                        showOnline = u.isOnline,
                                        bitmap = remember(u.avatarUrl) { decodeBase64Image(u.avatarUrl) },
                                        modifier = Modifier.size(50.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            highlightMatch(u.nick.ifEmpty { u.username }, query),
                                            style = AltType.ItemTitle,
                                            color = InkMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (u.username.isNotBlank()) {
                                            Text(
                                                highlightMatch("@${u.username}", query),
                                                style = AltType.Caption,
                                                color = InkSecondary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                                RowDivider(index < userMatches.lastIndex)
                            }
                        }

                        // ---- Каналы ----
                        if (showChannels && officialMatches) {
                            item(key = "official_channel_card") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenOfficial(official.title) }
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    BrandAvatar(
                                        kind = BrandKind.CHANNEL,
                                        size = 54,
                                        modifier = Modifier.size(54.dp),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                highlightMatch(official.title, query),
                                                style = AltType.ItemTitle,
                                                color = InkMain,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false),
                                            )
                                            VerifiedBadge(
                                                size = 16.dp,
                                                tint = RoyalBlue,
                                                modifier = Modifier.padding(start = 4.dp),
                                            )
                                        }
                                        Text(
                                            "Официальный канал · ${subscribersLabel(official.subscribers)}",
                                            style = AltType.Caption,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (official.isCreator) {
                                            Text("Вы — создатель канала", style = AltType.Meta, color = RoyalBlue)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    if (!official.subscribed && !official.isCreator) {
                                        Button(
                                            onClick = { toggleSubscribe() },
                                            enabled = !busy,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                                            modifier = Modifier.height(36.dp),
                                        ) {
                                            if (busy) {
                                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                            } else {
                                                Text(
                                                    "Подписаться",
                                                    style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                                    color = Color.White,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                        } else if (official.subscribed && !official.isCreator) {
                                            TextButton(
                                                onClick = { toggleSubscribe() },
                                                enabled = !busy,
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            ) {
                                                Text(
                                                    if (busy) "…" else "Отписаться",
                                                    style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
                                                    color = RoyalBlue,
                                                    maxLines = 1,
                                                )
                                            }
                                        }
                                }
                                RowDivider(filteredChannels.isNotEmpty())
                            }
                        }
                        if (showChannels) {
                            itemsIndexed(filteredChannels, key = { index, ch -> "catalog_channel_${ch.id}_$index" }) { index, ch ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenUserChannel(ch) }
                                        .padding(horizontal = 16.dp, vertical = 11.dp),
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
                                            highlightMatch(ch.title, query),
                                            style = AltType.ItemTitle,
                                            color = InkMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            if (ch.description.isNotBlank()) "Канал · ${ch.description}" else "Публичный канал",
                                            style = AltType.Caption,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Icon(
                                        Icons.Rounded.ChevronRight,
                                        contentDescription = null,
                                        tint = InkTertiary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                                RowDivider(index < filteredChannels.lastIndex)
                            }
                        }

                        // ---- Медиа ----
                        if (showMedia) {
                            item(key = "hdr_media") { SectionHeader("Медиа") }
                            itemsIndexed(mediaMatches, key = { i, pair -> "media_${pair.second.id}_$i" }) { index, pair ->
                                val (p, m) = pair
                                val bmp = remember(m.attachmentB64) { decodeBase64Image(m.attachmentB64) }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenChat(p.code, p.nick.ifEmpty { p.username }) }
                                        .padding(horizontal = 16.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SearchBg),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        if (bmp != null) {
                                            androidx.compose.foundation.Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = null,
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize(),
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            highlightMatch(p.nick.ifEmpty { p.username }, query),
                                            style = AltType.ItemTitle,
                                            color = InkMain,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            if (m.text.isNotBlank()) m.text else "Медиа из переписки",
                                            style = AltType.Caption,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                RowDivider(index < mediaMatches.lastIndex)
                            }
                        }

                        val nothing = (tab == SearchTabChannels && !officialMatches && filteredChannels.isEmpty()) ||
                            (tab == SearchTabChats && chatMatches.isEmpty() && userMatches.isEmpty()) ||
                            (tab == SearchTabMedia && mediaMatches.isEmpty()) ||
                            (tab == SearchTabAll && !officialMatches && filteredChannels.isEmpty() && chatMatches.isEmpty() && userMatches.isEmpty() && mediaMatches.isEmpty())
                        if (nothing) {
                            item(key = "catalog_empty") {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Box(
                                        modifier = Modifier.size(56.dp).background(SearchBg, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(24.dp))
                                    }
                                    Text(
                                        when {
                                            tab == SearchTabChats && query.trim().length in 1..3 ->
                                                "Для поиска новых пользователей введите минимум 4 символа"
                                            loadError.isNotEmpty() -> loadError
                                            else -> "Ничего не найдено"
                                        },
                                        style = AltType.Body,
                                        color = InkSecondary,
                                        modifier = Modifier.padding(top = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        title,
        style = AltType.SectionLabel,
        color = InkTertiary,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp),
    )
}

@Composable
private fun RowDivider(show: Boolean) {
    if (show) {
        HorizontalDivider(color = Hairline, thickness = 0.5.dp, modifier = Modifier.padding(start = 76.dp))
    }
}


