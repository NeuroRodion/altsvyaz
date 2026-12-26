package ru.neurorodion.altsvyaz.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import ru.neurorodion.altsvyaz.data.Message
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.formatShortStatus
import ru.neurorodion.altsvyaz.DeviceUtils

data class ProfileData(
    val title: String,
    val subtitle: String,
    val isChannel: Boolean,
    val official: Boolean,
    val seed: String,
    val bitmap: Bitmap?,
    val status: String,
    val description: String = "",
    val creator: Boolean = false,
    val verified: Boolean = false,
    val chatId: String = "",
    val membersCount: Int = 0,
    val onlineCount: Int = 0,
    val e2ee: Boolean = false,
    val e2eeFingerprint: String = "",
    val e2eeSymbols: List<String> = emptyList(),
    val username: String = "",
    val bio: String = "",
    val moodStatus: String = "",
    val interests: List<String> = emptyList(),
    val isOnline: Boolean = false,
    val lastSeenAt: Long = 0,
)

private val ProfileBg = Color(0xFFF4F6FA)
private val ProfileCard = Color(0xFFFFFFFF)
private val ProfileDivider = Color(0xFFE9EDF3)
private val StatusBlue = Color(0xFF1A6DFF)
private val StatusGrey = Color(0xFF64748B)
private val InkBlack = Color(0xFF0F172A)

private const val TabMedia = 0
private const val TabVoice = 1
private const val TabLinks = 2

private val TabIcons = listOf(
    Icons.Rounded.Image,
    Icons.Rounded.AudioFile,
    Icons.Rounded.Link,
)
private val TabEmptyTexts = listOf(
    "Пока нет фото и видео",
    "Пока нет голосовых сообщений",
    "Пока нет ссылок",
)

/**
 * «Профиль собеседника» / «Профиль канала» — строгий минимализм:
 * единый светлый фон #F4F6FA, круглая аватарка 96.dp по центру, крупное имя,
 * 4 белые карточки-кнопки и единый белый списочный блок с тонкими разделителями.
 * Вкладка «Подписчики» у канала отсутствует: посты публикуются от имени канала.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatProfileScreen(
    profile: ProfileData,
    onClose: () -> Unit,
    session: Session? = null,
    onChannelAuthorModeChanged: (Boolean) -> Unit = {},
    repository: NetworkRepository? = null,
    onOpenChat: (String, String) -> Unit = { _, _ -> },
    onStartCall: (Boolean) -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var selectedTab by remember { mutableStateOf(TabMedia) }
    val muteId = profile.chatId.ifBlank { profile.subtitle.removePrefix("@") }
    var muted by remember(muteId) { mutableStateOf(session?.isChatMuted(muteId) ?: false) }
    var e2eeSheetOpen by remember { mutableStateOf(false) }
    var mediaMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }
    var voiceMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }
    var linkMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }

    // «О себе», живой статус, интересы, статус присутствия (с учётом пола).
    var bio by remember(profile.chatId, profile.username) { mutableStateOf(profile.bio) }
    var mood by remember(profile.chatId, profile.username) { mutableStateOf(profile.moodStatus) }
    var interests by remember(profile.chatId, profile.username) { mutableStateOf(profile.interests) }
    var presenceOnline by remember(profile.chatId, profile.username) { mutableStateOf(profile.isOnline) }
    var presenceLastSeen by remember(profile.chatId, profile.username) { mutableStateOf(profile.lastSeenAt) }
    var presenceGender by remember(profile.chatId, profile.username) { mutableStateOf("") }
    var subscribersCount by remember(profile.title) { mutableStateOf(profile.membersCount) }

    LaunchedEffect(profile.chatId, profile.username, repository, profile.official, profile.isChannel) {
        if (repository == null || profile.official || profile.isChannel || profile.username.isBlank()) return@LaunchedEffect
        while (true) {
            try {
                val p = repository.userProfile(username = profile.username)
                if (p != null && p.optBoolean("ok", false)) {
                    val b = Json.get(p, "bio")
                    if (b.isNotBlank()) bio = b
                    val m = Json.get(p, "mood_status")
                    if (m.isNotBlank()) mood = m
                    val arr = p.optJSONArray("interests")
                    if (arr != null) {
                        val loaded = mutableListOf<String>()
                        for (i in 0 until arr.length()) {
                            val t = arr.optString(i, "").trim()
                            if (t.isNotEmpty()) loaded.add(t)
                        }
                        if (loaded.isNotEmpty()) interests = loaded
                    }
                    presenceOnline = p.optBoolean("is_online", false)
                    val ts = p.optDouble("last_seen_ts", 0.0).toLong()
                    presenceLastSeen = if (ts > 0) ts else p.optLong("last_seen_at", 0)
                    presenceGender = p.optString("gender", "")
                }
            } catch (_: Exception) { }
            // Живой статус обновляется каждые 3 секунды.
            delay(3000)
        }
    }

    // Счётчик подписчиков официального канала (без аккаунта создателя).
    LaunchedEffect(profile.official, repository) {
        if (profile.official && repository != null) {
            while (true) {
                try {
                    val (st, ok) = repository.channelStatus()
                    if (ok && st != null) {
                        val subs = st.optInt("subscribers", 0)
                        if (subs >= 0) subscribersCount = subs
                    }
                } catch (_: Exception) { }
                delay(15000)
            }
        }
    }

    // Общие вложения диалога: медиа, голосовые и ссылки из истории переписки.
    LaunchedEffect(profile.chatId, profile.official, profile.isChannel, repository) {
        if (repository != null && profile.chatId.isNotBlank() && !profile.official && !profile.isChannel) {
            try {
                val (msgs, _) = repository.dmMessages(profile.chatId)
                mediaMsgs = msgs.filter { it.attachmentType == "image" && it.attachmentB64.isNotEmpty() }
                voiceMsgs = msgs.filter { it.attachmentType == "audio" && it.attachmentB64.isNotEmpty() }
                linkMsgs = msgs.filter { it.text.contains("http://") || it.text.contains("https://") }
            } catch (_: Exception) { }
        }
    }

    val isPersonal = !profile.isChannel && !profile.official
    val canCall = isPersonal && profile.chatId.isNotBlank()
    val usernameLine = when {
        profile.official -> "Официальный канал"
        profile.isChannel -> if (subscribersCount > 0) "$subscribersCount подписчиков" else "Канал"
        else -> if (profile.username.isNotBlank()) "@${profile.username}" else profile.subtitle
    }
    val statusLine = when {
        profile.isChannel || profile.official -> ""
        presenceOnline -> "в сети"
        else -> formatShortStatus(false, presenceLastSeen, presenceGender)
    }

    Scaffold(containerColor = ProfileBg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ProfileBg)
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // Верхняя строка: только стрелка «Назад».
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 6.dp, end = 12.dp, top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onClose) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Назад",
                        tint = InkBlack,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // Центр: круглая аватарка 96.dp, крупное имя + синяя галочка, @username, статус.
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (profile.official) {
                    BrandAvatar(kind = BrandKind.CHANNEL, size = 96, modifier = Modifier.size(96.dp))
                } else {
                    AvatarCircle(
                        seed = profile.seed,
                        size = 96,
                        isChannel = profile.isChannel,
                        showOnline = isPersonal && presenceOnline,
                        bitmap = profile.bitmap,
                        modifier = Modifier.size(96.dp),
                    )
                }
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        profile.title,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        lineHeight = 28.sp,
                    )
                    if (profile.verified || profile.creator || profile.official || profile.isChannel) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge(size = 22.dp, tint = StatusBlue)
                    }
                }
                if (usernameLine.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        usernameLine,
                        fontSize = 15.sp,
                        color = StatusGrey,
                        fontWeight = FontWeight.Normal,
                    )
                }
                if (statusLine.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        statusLine,
                        fontSize = 14.sp,
                        color = if (presenceOnline) StatusBlue else StatusGrey,
                        fontWeight = if (presenceOnline) FontWeight.Medium else FontWeight.Normal,
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // 4 белые карточки-кнопки: Написать, Аудио, Видео, Звук.
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionCard(
                    icon = Icons.Rounded.ChatBubble,
                    label = "Написать",
                    enabled = isPersonal && profile.chatId.isNotBlank(),
                    onClick = { if (profile.chatId.isNotBlank()) onOpenChat(profile.chatId, profile.title) },
                    modifier = Modifier.weight(1f),
                )
                ActionCard(
                    icon = Icons.Rounded.Call,
                    label = "Аудио",
                    enabled = canCall,
                    onClick = { if (canCall) onStartCall(true) },
                    modifier = Modifier.weight(1f),
                )
                ActionCard(
                    icon = Icons.Rounded.Videocam,
                    label = "Видео",
                    enabled = canCall,
                    onClick = { if (canCall) onStartCall(false) },
                    modifier = Modifier.weight(1f),
                )
                ActionCard(
                    icon = if (muted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                    label = "Звук",
                    enabled = true,
                    muted = muted,
                    onClick = {
                        if (session != null && muteId.isNotBlank()) {
                            muted = !muted
                            session.toggleChatMute(muteId)
                        }
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))

            // Единый белый списочный блок (RoundedCornerShape(16.dp)) с тонкими разделителями 0.5.dp.
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ProfileCard),
            ) {
                if (isPersonal) {
                    ProfileListRow(
                        title = "О себе",
                        value = bio.ifBlank { "Пока ничего не рассказано" },
                        showChevron = false,
                    )
                    HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                    ProfileListRow(
                        title = "Живой статус",
                        value = mood.ifBlank { "Статус пока не указан" },
                        showChevron = false,
                    )
                    HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                    ProfileListRow(
                        title = "Интересы",
                        value = if (interests.isNotEmpty()) interests.joinToString(" · ") else "Интересы пока не выбраны",
                        showChevron = false,
                    )
                    HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                } else if (profile.description.isNotBlank()) {
                    ProfileListRow(
                        title = "О канале",
                        value = profile.description,
                        showChevron = false,
                    )
                    HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp, modifier = Modifier.padding(start = 16.dp))
                }
                ProfileListRow(
                    title = "Шифрование и безопасность",
                    value = if (profile.e2ee) "Сквозное шифрование E2EE" else "Защита АльтСвязь",
                    showChevron = true,
                    onClick = { e2eeSheetOpen = true },
                )
            }

            // Вложения переписки (только личный чат): Медиа / Голосовые / Ссылки.
            // Вкладки «Подписчики» у канала нет — посты публикуются от имени канала.
            if (isPersonal) {
                Spacer(Modifier.height(18.dp))
                ScrollTabRow(
                    labels = listOf("Медиа", "Голосовые", "Ссылки"),
                    icons = TabIcons,
                    selected = selectedTab,
                    onSelect = { selectedTab = it },
                )
                val currentList: List<Message> = when (selectedTab) {
                    TabMedia -> mediaMsgs
                    TabVoice -> voiceMsgs
                    else -> linkMsgs
                }
                if (currentList.isEmpty()) {
                    Text(
                        TabEmptyTexts.getOrNull(selectedTab) ?: "Пусто",
                        fontSize = 14.sp,
                        color = StatusGrey,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().height(320.dp),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(currentList, key = { it.id }) { msg ->
                            SurfaceCard {
                                if (selectedTab == TabMedia) {
                                    val bmp = remember(msg.attachmentB64) { decodeBase64Image(msg.attachmentB64) }
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "Фото из переписки",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(12.dp)),
                                        )
                                        Spacer(Modifier.height(6.dp))
                                    }
                                    if (msg.text.isNotBlank()) {
                                        Text(msg.text, fontSize = 14.sp, color = InkBlack, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(msg.created, fontSize = 11.sp, color = StatusGrey)
                                } else if (selectedTab == TabVoice) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                if (msg.durationMs > 0) "Голосовое · ${msg.durationMs / 1000} с" else "Голосовое сообщение",
                                                fontSize = 14.sp, color = InkBlack, fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(msg.created, fontSize = 11.sp, color = StatusGrey)
                                        }
                                    }
                                } else {
                                    Text(msg.text, fontSize = 14.sp, color = StatusBlue, maxLines = 4, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(2.dp))
                                    Text(msg.created, fontSize = 11.sp, color = StatusGrey)
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    // Плавная шторка снизу «Шифрование и безопасность» с отпечатком ключа.
    if (e2eeSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val fpRaw = profile.e2eeFingerprint.uppercase().replace(" ", "").replace("-", "")
        val fpGroups = if (fpRaw.isBlank()) "—" else fpRaw.chunked(4).take(4).joinToString(" ")
        ModalBottomSheet(
            onDismissRequest = { e2eeSheetOpen = false },
            sheetState = sheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(36.dp).background(Color(0xFFEBF3FF), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("Шифрование и безопасность", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = InkBlack)
                }
                Spacer(Modifier.height(16.dp))
                Text("ОТПЕЧАТОК КЛЮЧЕЙ ПАРЫ", fontSize = 11.sp, color = StatusGrey, letterSpacing = 0.8.sp)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        fpGroups,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 17.sp,
                        color = InkBlack,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(fpRaw))
                            Toast.makeText(context, "Отпечаток скопирован", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Скопировать отпечаток", tint = StatusBlue, modifier = Modifier.size(18.dp))
                    }
                }
                if (profile.e2eeSymbols.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Символы проверки: " + profile.e2eeSymbols.joinToString("  "), fontSize = 13.sp, color = StatusGrey)
                }
                Spacer(Modifier.height(12.dp))
                HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp)
                SecureParamRow("Протокол", "ECDH P-256 + AES-256-GCM")
                HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp)
                SecureParamRow("Резервная копия", "PBKDF2-SHA256")
                HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp)
                SecureParamRow("Антифрод-фильтр", if (session?.antiScamEnabled != false) "Включён" else "Выключен")
                HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp)
                SecureParamRow("Код-пароль на вход", if (session?.pinEnabled == true) "Включён" else "Выключен")
                Spacer(Modifier.height(12.dp))
                Text(
                    if (fpRaw.isBlank()) "Ключ собеседника ещё не получен — откройте чат позже."
                    else "Сверьте отпечаток с собеседником по другому каналу связи, чтобы исключить подмену ключей.",
                    fontSize = 13.sp,
                    color = StatusGrey,
                )
            }
        }
    }
}

/** Белая карточка-кнопка быстрого действия (Написать / Аудио / Видео / Звук). */
@Composable
private fun ActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(ProfileCard)
            .clickable(enabled = enabled) { onClick() }
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (!enabled) Color(0xFFCBD5E1) else if (muted) StatusGrey else StatusBlue,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            fontSize = 12.sp,
            color = if (!enabled) Color(0xFFCBD5E1) else InkBlack,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Строка единого белого списочного блока профиля. */
@Composable
private fun ProfileListRow(
    title: String,
    value: String,
    showChevron: Boolean,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = InkBlack)
            if (value.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(value, fontSize = 13.sp, color = StatusGrey, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        if (showChevron) {
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun SurfaceCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(ProfileCard)
            .padding(12.dp),
    ) { content() }
}

/** Строка списка параметров безопасности (моноширинный инженерный стиль). */
@Composable
internal fun SecureParamRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 14.sp, color = StatusGrey, modifier = Modifier.weight(1f))
        Spacer(Modifier.width(10.dp))
        Text(value, fontSize = 14.sp, color = InkBlack, fontWeight = FontWeight.Medium, textAlign = TextAlign.End)
    }
}

@Composable
private fun ScrollTabRow(
    labels: List<String>,
    icons: List<androidx.compose.ui.graphics.vector.ImageVector>,
    selected: Int,
    onSelect: (Int) -> Unit,
) {
    androidx.compose.material3.ScrollableTabRow(
        selectedTabIndex = selected,
        edgePadding = 12.dp,
        containerColor = ProfileBg,
        contentColor = StatusBlue,
        divider = { HorizontalDivider(color = ProfileDivider, thickness = 0.5.dp) },
    ) {
        labels.forEachIndexed { index, label ->
            androidx.compose.material3.Tab(
                selected = selected == index,
                onClick = { onSelect(index) },
                text = {
                    Text(
                        label,
                        fontWeight = if (selected == index) FontWeight.SemiBold else FontWeight.Medium,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                    )
                },
                icon = {
                    Icon(icons.getOrNull(index) ?: Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                },
            )
        }
    }
}
