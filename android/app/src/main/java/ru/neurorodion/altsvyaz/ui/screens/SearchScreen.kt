package ru.neurorodion.altsvyaz.ui.screens

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.Channel
import ru.neurorodion.altsvyaz.data.OfficialChannelInfo
import ru.neurorodion.altsvyaz.data.Person
import ru.neurorodion.altsvyaz.data.SearchChannel
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.AvatarViewerDialog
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

/** Подсветка совпавших букв запроса синим (#1A6DFF, Bold). */
private fun highlightMatch(text: String, query: String): AnnotatedString {
    val q = query.trim().removePrefix("@").trim()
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

/** Минимальная длина запроса для поиска людей и каналов. */
private const val SearchMinLen = 2

/**
 * Экран «Поиск» (АльтСвязь 2.0.6):
 *  • пустая строка — витрина «Популярные каналы» (официальный канал «АльтСвязь · Новости»
 *    с кнопкой «Подписаться» / «Открыть» прямо в карточке) + недавние контакты;
 *  • от 2 символов (без учёта регистра и символа @) — мгновенный серверный поиск
 *    GET /api/search?q=... по имени и @username, разделы «Каналы» и «Люди»
 *    с подсветкой совпавших букв синим #1A6DFF и переходом в диалог в 1 тап.
 */
@Composable
fun ChannelSearchScreen(
    session: Session,
    repository: NetworkRepository,
    onDismiss: () -> Unit,
    onOpenOfficial: (String) -> Unit,
    onOpenUserChannel: (Channel) -> Unit,
    onSubscriptionChanged: (Boolean) -> Unit = {},
    onOpenChat: (Person) -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var query by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var searching by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf("") }
    var official by remember { mutableStateOf<OfficialChannelInfo?>(null) }
    var channels by remember { mutableStateOf<List<SearchChannel>>(emptyList()) }
    var people by remember { mutableStateOf<List<Person>>(emptyList()) }
    var recent by remember { mutableStateOf<List<Person>>(emptyList()) }
    var recentLoading by remember { mutableStateOf(true) }
    // Просмотр аватарки на весь экран.
    var viewerFor by remember { mutableStateOf<Person?>(null) }
    var viewerOfficial by remember { mutableStateOf(false) }

    // Витрина при открытии: официальный канал + недавние контакты.
    LaunchedEffect(Unit) {
        try {
            val (st, ok) = repository.channelStatus()
            if (ok && st != null) {
                official = OfficialChannelInfo(
                    title = st.optJSONObject("channel")?.optString("title")?.ifBlank { "АльтСвязь · Новости" } ?: "АльтСвязь · Новости",
                    subtitle = st.optJSONObject("channel")?.optString("subtitle")?.ifBlank { "Официальный канал обновлений" } ?: "Официальный канал обновлений",
                    verified = true,
                    subscribed = st.optBoolean("subscribed", false),
                    subscribers = st.optInt("subscribers", 0),
                    isCreator = st.optJSONObject("channel")?.optBoolean("is_creator", false) ?: false,
                )
            }
        } catch (_: Exception) { }
        try {
            recent = repository.activePeople().take(8)
        } catch (_: Exception) { }
        recentLoading = false
    }

    // Поиск от 2 символов (без учёта регистра и @), дебаунс 250 мс, без клиентской фильтрации.
    LaunchedEffect(query) {
        val q = query.trim().removePrefix("@").trim()
        loadError = ""
        if (q.length < SearchMinLen) {
            people = emptyList()
            channels = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(250)
        try {
            val res = repository.searchAll(q)
            people = res.people
            channels = res.channels
            if (res.official != null) official = res.official
            loadError = ""
        } catch (_: Exception) {
            loadError = "Нет связи с сервером"
        }
        searching = false
    }

    fun toggleSubscribe() {
        val cur = official ?: return
        if (busy) return
        busy = true
        val wantUnsubscribe = cur.subscribed
        scope.launch {
            try {
                val (resp, ok) = repository.subscribeChannel(unsubscribe = wantUnsubscribe)
                if (ok) {
                    val newSub = resp?.optBoolean("subscribed", !wantUnsubscribe) ?: !wantUnsubscribe
                    val fallbackCount = cur.subscribers + if (newSub) 1 else -1
                    val count = resp?.optInt("subscribers", fallbackCount) ?: fallbackCount
                    official = cur.copy(subscribed = newSub, subscribers = count.coerceAtLeast(0))
                    onSubscriptionChanged(newSub)
                    Toast.makeText(
                        context,
                        if (newSub) "Вы подписались на «${cur.title}»" else "Подписка отменена",
                        Toast.LENGTH_SHORT,
                    ).show()
                } else {
                    Toast.makeText(context, "Не удалось изменить подписку", Toast.LENGTH_SHORT).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_SHORT).show()
            }
            busy = false
        }
    }

    val qRaw = query.trim()
    val q = qRaw.removePrefix("@").trim()
    val showShowcase = q.isEmpty()
    val tooShort = !showShowcase && q.length < SearchMinLen
    val off = official
    // Результаты сервера показываем как есть — без дополнительной клиентской фильтрации.
    val filteredChannels = if (q.isEmpty()) emptyList() else channels
    val filteredPeople = if (q.isEmpty()) emptyList() else people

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
                    Text("Люди, @username и каналы", style = AltType.Caption, color = InkSecondary)
                }
            }
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Имя, @username или канал…", style = AltType.Body, color = InkTertiary) },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp))
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Очистить", tint = InkTertiary, modifier = Modifier.size(18.dp))
                        }
                    }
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

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 12.dp, end = 12.dp, top = 6.dp, bottom = 8.dp),
            ) {
                if (searching && filteredPeople.isEmpty() && filteredChannels.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Paper),
                        contentPadding = PaddingValues(vertical = 4.dp),
                    ) {
                        // ================= ВИТРИНА (пустой запрос) =================
                        if (showShowcase) {
                            item(key = "showcase_channels_header") {
                                SectionHeader("Популярные каналы")
                            }
                            if (off != null) {
                                item(key = "official_channel_card") {
                                    OfficialChannelCard(
                                        official = off,
                                        busy = busy,
                                        onOpen = { onOpenOfficial(off.title) },
                                        onToggle = { toggleSubscribe() },
                                        onAvatar = { viewerOfficial = true },
                                    )
                                    RowDivider(channels.isNotEmpty())
                                }
                            } else {
                                item(key = "official_channel_loading") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        BrandAvatar(kind = BrandKind.CHANNEL, size = 54, modifier = Modifier.size(54.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("АльтСвязь · Новости", style = AltType.ItemTitle, color = InkMain)
                                            Text("Официальный канал обновлений", style = AltType.Caption, color = InkSecondary)
                                        }
                                    }
                                }
                            }
                            itemsIndexed(channels, key = { i, ch -> "showcase_ch_${ch.id}_$i" }) { index, ch ->
                                ChannelRow(ch, query = "", onClick = {
                                    if (ch.official) onOpenOfficial(ch.title)
                                    else onOpenUserChannel(ch.toChannel())
                                })
                                RowDivider(index < channels.lastIndex || !recentLoading && recent.isNotEmpty())
                            }
                            if (!recentLoading && recent.isNotEmpty()) {
                                item(key = "recent_header") { SectionHeader("Недавние контакты") }
                                itemsIndexed(recent, key = { i, p -> "recent_${p.userKey}_$i" }) { index, p ->
                                    PersonRow(
                                        person = p,
                                        query = "",
                                        onClick = { onOpenChat(p) },
                                        onAvatar = { viewerFor = p },
                                    )
                                    RowDivider(index < recent.lastIndex)
                                }
                            }
                            if (recentLoading) {
                                item(key = "recent_loading") {
                                    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                                        CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }

                        // ================= ПОДСКАЗКА «ВВЕДИТЕ ЕЩЁ» =================
                        if (tooShort) {
                            item(key = "too_short") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 30.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "Введите ещё ${SearchMinLen - q.length} символ(а) для поиска людей и каналов",
                                        style = AltType.Body,
                                        color = InkSecondary,
                                    )
                                }
                            }
                        }

                        // ================= РЕЗУЛЬТАТЫ ПОИСКА (от 2 символов) =================
                        if (!showShowcase && !tooShort) {
                            // ---- Каналы ----
                            if (filteredChannels.isNotEmpty()) {
                                item(key = "hdr_channels") { SectionHeader("Каналы") }
                                itemsIndexed(filteredChannels, key = { i, ch -> "res_ch_${ch.id}_$i" }) { index, ch ->
                                    if (ch.official) {
                                        OfficialChannelCard(
                                            official = OfficialChannelInfo(
                                                title = ch.title,
                                                subtitle = ch.description.ifBlank { "Официальный канал обновлений" },
                                                verified = true,
                                                subscribed = ch.subscribed,
                                                subscribers = ch.subscribers,
                                                isCreator = ch.isCreator,
                                            ),
                                            busy = busy,
                                            query = query,
                                            onOpen = { onOpenOfficial(ch.title) },
                                            onToggle = { toggleSubscribe() },
                                            onAvatar = { viewerOfficial = true },
                                        )
                                    } else {
                                        ChannelRow(
                                            ch = ch,
                                            query = query,
                                            onClick = { onOpenUserChannel(ch.toChannel()) },
                                        )
                                    }
                                    RowDivider(index < filteredChannels.lastIndex)
                                }
                            }
                            // ---- Люди ----
                            if (filteredPeople.isNotEmpty()) {
                                item(key = "hdr_people") { SectionHeader("Люди") }
                                itemsIndexed(filteredPeople, key = { i, u -> "res_person_${u.userKey}_$i" }) { index, u ->
                                    PersonRow(
                                        person = u,
                                        query = query,
                                        onClick = { onOpenChat(u) },
                                        onAvatar = { viewerFor = u },
                                    )
                                    RowDivider(index < filteredPeople.lastIndex)
                                }
                            }
                            if (filteredChannels.isEmpty() && filteredPeople.isEmpty() && !searching) {
                                item(key = "empty_results") {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 36.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(56.dp)
                                                .background(RoyalBlue.copy(alpha = 0.08f), CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(24.dp))
                                        }
                                        Spacer(Modifier.height(10.dp))
                                        Text(
                                            loadError.ifEmpty { "Ничего не найдено" },
                                            style = AltType.Body,
                                            color = InkSecondary,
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

    // Полноэкранный просмотр аватарки пользователя из результатов поиска.
    val vp = viewerFor
    if (vp != null) {
        AvatarViewerDialog(
            visible = true,
            name = vp.nick.ifEmpty { vp.username },
            username = vp.username,
            avatarUrl = vp.avatarUrl,
            seed = vp.nick.ifEmpty { vp.code },
            onDismiss = { viewerFor = null },
        )
    }
    if (viewerOfficial) {
        AvatarViewerDialog(
            visible = true,
            name = off?.title ?: "АльтСвязь · Новости",
            username = "",
            avatarUrl = "",
            seed = "altsvyaz-channel",
            isChannel = true,
            onDismiss = { viewerOfficial = false },
        )
    }
}

private fun SearchChannel.toChannel(): Channel = Channel(
    id = id.toLongOrNull() ?: 0L,
    title = title,
    description = description,
    ownerKey = ownerKey,
    createdAt = createdAt,
)

@Composable
private fun OfficialChannelCard(
    official: OfficialChannelInfo,
    busy: Boolean,
    query: String = "",
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onAvatar: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpen() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.clip(CircleShape).pressSpring { onAvatar() }) {
            BrandAvatar(kind = BrandKind.CHANNEL, size = 54, modifier = Modifier.size(54.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (query.isBlank()) androidx.compose.ui.text.AnnotatedString(official.title) else highlightMatch(official.title, query),
                    style = AltType.ItemTitle,
                    color = InkMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                VerifiedBadge(size = 16.dp, tint = RoyalBlue, modifier = Modifier.padding(start = 4.dp))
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
            } else if (official.subscribed) {
                Text("Вы подписаны", style = AltType.Meta, color = Color(0xFF1A6DFF))
            }
        }
        Spacer(Modifier.width(8.dp))
        if (official.isCreator) {
            TextButton(
                onClick = { onOpen() },
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text("Открыть", style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold), color = RoyalBlue, maxLines = 1)
            }
        } else if (!official.subscribed) {
            Button(
                onClick = { onToggle() },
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
        } else {
            Button(
                onClick = { onOpen() },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp),
            ) {
                Text(
                    "Открыть",
                    style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun ChannelRow(
    ch: SearchChannel,
    query: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarCircle(
            seed = ch.id.ifBlank { ch.title },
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
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun PersonRow(
    person: Person,
    query: String,
    onClick: () -> Unit,
    onAvatar: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.clip(CircleShape).pressSpring { onAvatar() }) {
            AvatarCircle(
                seed = person.nick.ifEmpty { person.code.ifEmpty { "?" } },
                size = 50,
                showOnline = person.isOnline,
                bitmap = remember(person.avatarUrl) { decodeBase64Image(person.avatarUrl) },
                modifier = Modifier.size(50.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    highlightMatch(person.nick.ifEmpty { person.username.ifEmpty { person.code } }, query),
                    style = AltType.ItemTitle,
                    color = InkMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (person.verified) {
                    VerifiedBadge(size = 16.dp, tint = RoyalBlue, modifier = Modifier.padding(start = 4.dp))
                }
            }
            val sub = buildString {
                if (person.username.isNotBlank()) append("@${person.username}")
                if (person.isOnline) {
                    if (isNotEmpty()) append(" · ")
                    append("в сети")
                }
            }
            if (sub.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (person.username.isNotBlank()) {
                        Text(
                            highlightMatch("@${person.username}", query),
                            style = AltType.Caption,
                            color = if (person.isOnline) Color(0xFF1A6DFF) else InkSecondary,
                            fontWeight = if (person.isOnline) FontWeight.Medium else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                    if (person.isOnline) {
                        if (person.username.isNotBlank()) {
                            Spacer(Modifier.width(4.dp))
                            Text("·", style = AltType.Caption, color = InkSecondary)
                            Spacer(Modifier.width(4.dp))
                        }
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
                            color = Color(0xFF1A6DFF),
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp))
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
