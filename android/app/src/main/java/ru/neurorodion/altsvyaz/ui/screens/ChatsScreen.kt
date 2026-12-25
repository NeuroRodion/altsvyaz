package ru.neurorodion.altsvyaz.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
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
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Person
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.data.Story
import ru.neurorodion.altsvyaz.net.Config
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.formatLastSeen
import ru.neurorodion.altsvyaz.ui.components.isRecentlyOnline
import ru.neurorodion.altsvyaz.ui.components.loadImageFromUri
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.Error
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** In-memory cache shared across ChatsScreen re-creations (e.g. after opening a conversation). */
object ChatsMemoryCache {
    var activePeople: List<Person> = emptyList()
    var catalog: List<Person> = emptyList()
    var channels: List<Channel> = emptyList()
    var loaded = false
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    session: Session,
    repository: NetworkRepository,
    onOpenChat: (code: String, title: String) -> Unit,
    onOpenSupport: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Истории на 24 часа
    var stories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var addStoryOpen by remember { mutableStateOf(false) }
    var newStoryB64 by remember { mutableStateOf("") }
    var newStoryCaption by remember { mutableStateOf("") }
    var newStoryPrivacy by remember { mutableStateOf("public") }
    var publishStoryBusy by remember { mutableStateOf(false) }
    var viewerStories by remember { mutableStateOf<List<Story>>(emptyList()) }
    var viewerIndex by remember { mutableStateOf(0) }

    val isCreatorUser = DeviceUtils.isCreator(session.username, session.displayName) || session.isCreator
    // Создатель: счётчик новых обращений в поддержку
    var supportUnread by remember { mutableStateOf(0) }

    val storyPicker = rememberLauncherForActivityResult(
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
                            resized.compress(android.graphics.Bitmap.CompressFormat.JPEG, 62, out)
                            android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
                        }
                    }
                    if (b64 != null && b64.isNotEmpty()) {
                        newStoryB64 = b64
                        newStoryCaption = ""
                        newStoryPrivacy = "public"
                        addStoryOpen = true
                    } else {
                        Toast.makeText(context, "Не удалось загрузить фото", Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    Toast.makeText(context, "Не удалось загрузить фото", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun openStoryViewer(story: Story) {
        val list = stories
        if (list.isEmpty()) return
        viewerStories = list
        viewerIndex = list.indexOfFirst { it.id == story.id }.coerceAtLeast(0)
    }

    fun publishStory() {
        if (publishStoryBusy) return
        publishStoryBusy = true
        scope.launch {
            try {
                val (resp, ok) = repository.postStory(newStoryB64, newStoryCaption.trim(), newStoryPrivacy)
                if (ok) {
                    addStoryOpen = false
                    newStoryB64 = ""
                    newStoryCaption = ""
                    newStoryPrivacy = "public"
                    try { stories = repository.stories() } catch (_: Exception) { }
                    Toast.makeText(context, "История опубликована на 24 часа", Toast.LENGTH_SHORT).show()
                } else {
                    val err = resp?.optString("error", "")?.trim() ?: ""
                    Toast.makeText(context, err.ifBlank { "Не удалось опубликовать историю" }, Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                Toast.makeText(context, "Не удалось опубликовать историю", Toast.LENGTH_SHORT).show()
            }
            publishStoryBusy = false
        }
    }

    fun closeViewer() {
        viewerStories = emptyList()
    }

    var activePeople by remember { mutableStateOf(ChatsMemoryCache.activePeople) }
    var catalog by remember { mutableStateOf(ChatsMemoryCache.catalog) }
    var channels by remember { mutableStateOf(ChatsMemoryCache.channels) }
    var selectedFilter by remember { mutableStateOf(0) } // 0=Все, 1=Личные, 2=Каналы
    var deleteMode by remember { mutableStateOf(false) }
    var selectedKeys by remember { mutableStateOf(setOf<String>()) }
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var createSheetOpen by remember { mutableStateOf(false) }
    var channelPromptOpen by remember { mutableStateOf(false) }
    var channelTitle by remember { mutableStateOf("") }
    var channelDesc by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(!ChatsMemoryCache.loaded) }

    fun applyCache() {
        ChatsMemoryCache.activePeople = activePeople
        ChatsMemoryCache.catalog = catalog
        ChatsMemoryCache.channels = channels
        ChatsMemoryCache.loaded = true
    }

    suspend fun refresh() {
        try {
            activePeople = repository.activePeople()
                .distinctBy { it.username.lowercase().ifBlank { it.userKey } }
        } catch (_: Exception) { }
        try {
            catalog = repository.searchPeople("")
                .distinctBy { it.username.lowercase().ifBlank { it.userKey } }
        } catch (_: Exception) { }
        try {
            channels = repository.channels()
        } catch (_: Exception) { }
        try {
            stories = repository.stories()
        } catch (_: Exception) { }
        if (isCreatorUser) {
            try {
                val (obj, _) = repository.supportMessages()
                supportUnread = obj?.optInt("unread_count", 0) ?: 0
            } catch (_: Exception) { }
        }
        loading = false
        applyCache()
    }

    LaunchedEffect(Unit) {
        refresh()
        while (true) {
            delay(8000)
            refresh()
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

    val rows = mutableListOf<RowItem>()
    when (selectedFilter) {
        0 -> {
            if (isCreatorUser) rows.add(RowItem.SupportInbox)
            rows.add(RowItem.OfficialChannel)
            activePeople
                .distinctBy { it.username.lowercase().ifBlank { it.userKey } }
                .filter { isPersonVisible(it, searchQuery) }
                .forEach { rows.add(RowItem.PersonItem(it)) }
        }
        1 -> activePeople
            .distinctBy { it.username.lowercase().ifBlank { it.userKey } }
            .filter { isPersonVisible(it, searchQuery) }
            .forEach { rows.add(RowItem.PersonItem(it)) }
        2 -> {
            rows.add(RowItem.OfficialChannel)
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
        }
    }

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
            if (!deleteMode && selectedFilter == 0 && searchQuery.isBlank()) {
                StoriesRow(
                    stories = stories,
                    locked = false,
                    onAddStory = { storyPicker.launch(buildStoryPickerRequest()) },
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
                            .clip(RoundedCornerShape(16.dp))
                            .background(Paper),
                        contentPadding = PaddingValues(bottom = 4.dp),
                    ) {
                        itemsIndexed(rowsFiltered) { index, item ->
                            when (item) {
                                is RowItem.SupportInbox -> {
                                    SupportRow(unread = supportUnread, onClick = onOpenSupport)
                                }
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
                                    onClick = { onOpenChat("channel", "АльтСвязь · Новости") },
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
                                    onClick = { onOpenChat("userchannel:${item.channel.id}", item.channel.title) },
                                    onToggleSelect = {},
                                )
                                is RowItem.PersonItem -> {
                                    val p = item.person
                                    val name = p.nick.ifEmpty { p.code }
                                    val status = when {
                                        p.isTyping -> "печатает…"
                                        p.isOnline -> "в сети"
                                        p.onlineLabel.isNotEmpty() -> p.onlineLabel
                                        else -> formatLastSeen(false, p.lastSeenAt)
                                    }
                                    val creator = DeviceUtils.isCreator(p.username, name)
                                    ChatRow(
                                        title = name,
                                        subtitle = if (p.username.isNotBlank()) "@${p.username} · $status" else status,
                                        subtitleColor = if (p.isTyping) RoyalBlue else if (p.isOnline) OnlineGreen else InkSecondary,
                                        avatarSeed = name.ifEmpty { p.code },
                                        avatarUrl = p.avatarUrl,
                                        isChannel = false,
                                        showVerified = p.verified || creator,
                                        online = p.isOnline || isRecentlyOnline(p.isOnline, p.lastSeenAt),
                                        time = chatTime(p.lastSeenAt),
                                        selected = selectedKeys.contains(p.userKey),
                                        deleteMode = deleteMode,
                                        onClick = {
                                            if (deleteMode) {
                                                selectedKeys = if (selectedKeys.contains(p.userKey)) selectedKeys - p.userKey else selectedKeys + p.userKey
                                            } else {
                                                onOpenChat(p.code, name)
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

    if (searchOpen) {
        SearchOverlay(
            catalog = catalog,
            query = searchQuery,
            onQueryChange = { searchQuery = it },
            onDismiss = { searchOpen = false },
            onOpenChat = { code, title ->
                searchOpen = false
                onOpenChat(code, title)
            },
        )
    }

    // Диалог «Моя история»: фото + подпись + публикация (24ч)
    if (addStoryOpen) {
        val preview = remember(newStoryB64) { decodeBase64Image(newStoryB64) }
        Dialog(onDismissRequest = { if (!publishStoryBusy) { addStoryOpen = false; newStoryB64 = ""; newStoryPrivacy = "public" } }) {
            Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp)) {
                    Text(
                        "Новая история",
                        style = AltType.SectionTitle,
                        color = InkMain,
                    )
                    Spacer(Modifier.height(16.dp))
                    if (preview != null) {
                        Image(
                            bitmap = preview.asImageBitmap(),
                            contentDescription = "Превью истории",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(240.dp).clip(RoundedCornerShape(12.dp)),
                        )
                        Spacer(Modifier.height(12.dp))
                    }
                    OutlinedTextField(
                        value = newStoryCaption,
                        onValueChange = { if (it.length <= 280) newStoryCaption = it },
                        placeholder = { Text("Подпись к истории…", style = AltType.Body, color = InkTertiary) },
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
                    Text(
                        "Видимость истории",
                        style = AltType.Meta,
                        color = InkTertiary,
                        modifier = Modifier.padding(start = 2.dp, bottom = 8.dp),
                    )
                    StoryPrivacyRow(
                        icon = Icons.Rounded.Public,
                        title = "Видна всем",
                        subtitle = "Историю увидят все пользователи",
                        selected = newStoryPrivacy == "public",
                        onClick = { newStoryPrivacy = "public" },
                    )
                    Spacer(Modifier.height(8.dp))
                    StoryPrivacyRow(
                        icon = Icons.Rounded.Lock,
                        title = "Приватная история",
                        subtitle = "Только для моих контактов",
                        selected = newStoryPrivacy == "private",
                        onClick = { newStoryPrivacy = "private" },
                    )
                    Spacer(Modifier.height(16.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = { if (!publishStoryBusy) { addStoryOpen = false; newStoryB64 = ""; newStoryPrivacy = "public" } }) {
                            Text("Отмена", style = AltType.Body, color = InkSecondary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(
                            onClick = { publishStory() },
                            enabled = !publishStoryBusy && newStoryB64.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            if (publishStoryBusy) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Опубликовать", style = AltType.Body.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
                            }
                        }
                    }
                }
            }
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
            .clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = InkMain, modifier = Modifier.size(20.dp))
    }
}

private fun buildStoryPickerRequest(): PickVisualMediaRequest {
    return PickVisualMediaRequest.Builder()
        .setMediaType(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/*"))
        .build()
}

@Composable
private fun StoryPrivacyRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    locked: Boolean = false,
    onClick: () -> Unit,
) {
    Surface(
        color = if (selected) RoyalBlue.copy(alpha = 0.08f) else SearchBg,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = if (selected) RoyalBlue else InkSecondary, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = AltType.Body.copy(fontWeight = FontWeight.Medium), color = InkMain)
                Text(subtitle, style = AltType.Meta, color = InkSecondary)
            }
            if (selected) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SearchOverlay(
    catalog: List<Person>,
    query: String,
    onQueryChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onOpenChat: (code: String, title: String) -> Unit,
) {
    val q = query.trim().lowercase().removePrefix("@")
    val matched = if (q.isBlank()) catalog else catalog.filter { p ->
        p.nick.lowercase().contains(q) ||
            p.code.lowercase().contains(q) ||
            p.username.lowercase().contains(q)
    }
    val filtered = matched.filter { p ->
        val auto = p.nick.trim().startsWith("Пользователь-") && p.username.isBlank()
        if (!auto) return@filter true
        if (p.hasConversation) return@filter true
        // Показываем пустой авто-аккаунт, только если введён его точный тег/код.
        p.code.lowercase() == q || p.username.lowercase() == q || p.nick.lowercase() == q
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = true),
    ) {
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
                }
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text("Имя или @username…", style = AltType.Body, color = InkTertiary) },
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
                if (filtered.isEmpty()) {
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier.size(56.dp).background(SearchBg, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Search, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(24.dp))
                            }
                            Text("Никого не найдено", style = AltType.Body, color = InkSecondary, modifier = Modifier.padding(top = 12.dp))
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
                            itemsIndexed(filtered, key = { _, p -> p.userKey }) { index, p ->
                                val name = p.nick.ifEmpty { p.code }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onOpenChat(p.code, name) }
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
                                            if (p.verified || DeviceUtils.isCreator(p.username, name)) {
                                                Icon(
                                                    Icons.Rounded.Verified,
                                                    contentDescription = "Подтверждён",
                                                    tint = RoyalBlue,
                                                    modifier = Modifier.padding(start = 4.dp).size(16.dp),
                                                )
                                            }
                                        }
                                        val preview = when {
                                            p.isTyping -> "печатает…"
                                            p.isOnline -> "в сети"
                                            p.onlineLabel.isNotEmpty() -> p.onlineLabel
                                            else -> formatLastSeen(false, p.lastSeenAt)
                                        }
                                        Text(
                                            if (p.username.isNotBlank()) "@${p.username} · $preview" else preview,
                                            style = AltType.Caption,
                                            color = if (p.isOnline) OnlineGreen else InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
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
}

@Composable
private fun StoriesRow(
    stories: List<Story>,
    locked: Boolean,
    onAddStory: () -> Unit,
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
        // «Моя история +»
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(64.dp)) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .background(ringBrush, CircleShape)
                    .clickable { onAddStory() },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .background(Paper, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .background(RoyalBlue.copy(alpha = 0.10f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (locked) Icons.Rounded.Lock else Icons.Rounded.Add,
                            contentDescription = "Моя история",
                            tint = RoyalBlue,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(18.dp)
                            .background(RoyalBlue, CircleShape)
                            .border(2.dp, Paper, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (locked) Icons.Rounded.Lock else Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(10.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (locked) "Моя история" else "Моя история",
                style = AltType.Meta,
                color = if (locked) InkTertiary else InkMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
                    .clickable { onSelect(idx) }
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
private fun SupportRow(unread: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onClick() }.padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier.size(54.dp).background(RoyalBlue.copy(alpha = 0.10f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.Shield, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Поддержка", style = AltType.ItemTitle, color = InkMain, maxLines = 1)
                Spacer(Modifier.width(4.dp))
                ru.neurorodion.altsvyaz.ui.components.VerifiedBadge(size = 17.dp)
            }
            Text(
                if (unread > 0) "Новых обращений: $unread" else "Обращения пользователей",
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

@Composable
private fun ChatRow(
    title: String,
    subtitle: String,
    subtitleColor: Color = InkSecondary,
    avatarSeed: String,
    avatarUrl: String = "",
    isChannel: Boolean,
    showVerified: Boolean,
    brandKind: BrandKind? = null,
    online: Boolean,
    time: String = "",
    selected: Boolean,
    deleteMode: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
) {
    val bitmap = remember(avatarUrl) { decodeBase64Image(avatarUrl) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Paper)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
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
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = AltType.ItemTitle,
                    color = InkMain,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (showVerified) {
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = "Подтверждён",
                        tint = RoyalBlue,
                        modifier = Modifier.padding(start = 4.dp).size(16.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (time.isNotEmpty()) {
                    Spacer(Modifier.width(8.dp))
                    Text(time, style = AltType.Meta, color = InkTertiary, maxLines = 1)
                }
            }
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = AltType.Caption,
                color = subtitleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
