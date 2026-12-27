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
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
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
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.Message
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Person
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.AvatarViewerDialog
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.E2eeCard
import ru.neurorodion.altsvyaz.ui.components.E2eeFingerprintGrid
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.formatPresenceStatus
import ru.neurorodion.altsvyaz.ui.components.humanUsername
import ru.neurorodion.altsvyaz.ui.components.pressSpring
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.BrandGradient
import ru.neurorodion.altsvyaz.ui.theme.CardBorder
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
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
    /** Владелец официального канала «АльтСвязь · Новости» (видит подписчиков, не подписывается сам). */
    val owner: Boolean = false,
)

// Динамические токены темы (светлая #F6F8FB / тёмная #090D16).
private val ProfileBg: Color get() = Background
private val ProfileCard: Color get() = Paper
private val ProfileDivider: Color get() = CardBorder
private val StatusBlue: Color get() = RoyalBlue
private val StatusGrey: Color get() = InkSecondary
private val InkBlack: Color get() = InkMain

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
    val scope = rememberCoroutineScope()
    // Владелец официального канала: видит реальный счётчик и вкладку «Подписчики»,
    // не подписывается сам на себя. Обычные пользователи видят кнопку подписки,
    // но не видят список подписчиков и профиль создателя.
    val isOwner = profile.official && (
        profile.owner ||
            (session != null && (session.isCreator || DeviceUtils.isCreator(session.username, session.displayName)))
        )
    // Чат с самим собой («Избранное»): у системного чата нет синей галочки.
    val isSelfProfile = !profile.isChannel && !profile.official && session != null &&
        profile.chatId.isNotBlank() && profile.chatId == session.userKey
    var selectedTab by remember { mutableStateOf(TabMedia) }
    val muteId = profile.chatId.ifBlank { profile.subtitle.removePrefix("@") }
    var muted by remember(muteId) { mutableStateOf(session?.isChatMuted(muteId) ?: false) }
    var e2eeSheetOpen by remember { mutableStateOf(false) }
    var moreSheetOpen by remember { mutableStateOf(false) }
    fun shareProfileLink() {
        val uname = humanUsername(profile.username).ifBlank { humanUsername(profile.subtitle) }.trim().removePrefix("@")
        val link = if (uname.isNotBlank()) "https://neurorodion.github.io/altsvyaz/?ref=$uname" else "https://neurorodion.github.io/altsvyaz/"
        val share = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(android.content.Intent.EXTRA_SUBJECT, profile.title)
            putExtra(android.content.Intent.EXTRA_TEXT, "«${profile.title}» в АльтСвязь: $link")
        }
        try {
            context.startActivity(android.content.Intent.createChooser(share, "Поделиться профилем"))
        } catch (_: Exception) {
            clipboard.setText(AnnotatedString(link))
            Toast.makeText(context, "Ссылка скопирована", Toast.LENGTH_SHORT).show()
        }
    }
    var mediaMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }
    var voiceMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }
    var linkMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }

    // Человеческий @username (никогда не показываем технический PA-XXXX).
    var displayUsername by remember(profile.chatId, profile.username) {
        mutableStateOf(humanUsername(profile.username))
    }

    // «О себе», живой статус, интересы, статус присутствия (с учётом пола).
    var bio by remember(profile.chatId, profile.username) { mutableStateOf(profile.bio) }
    var mood by remember(profile.chatId, profile.username) { mutableStateOf(profile.moodStatus) }
    var interests by remember(profile.chatId, profile.username) { mutableStateOf(profile.interests) }
    var presenceOnline by remember(profile.chatId, profile.username) { mutableStateOf(profile.isOnline) }
    var presenceLastSeen by remember(profile.chatId, profile.username) { mutableStateOf(profile.lastSeenAt) }
    var presenceGender by remember(profile.chatId, profile.username) { mutableStateOf("") }
    // Живой тик: пересчёт статуса от текущего времени устройства каждые 5 секунд.
    var presenceTick by remember(profile.chatId, profile.username) { mutableStateOf(0L) }
    var subscribersCount by remember(profile.title) { mutableStateOf(profile.membersCount) }
    var channelSubscribed by remember(profile.official) { mutableStateOf(false) }
    var channelSubBusy by remember { mutableStateOf(false) }
    var subscribers by remember(profile.title) { mutableStateOf<List<Person>>(emptyList()) }
    var subscribersLoaded by remember(profile.title) { mutableStateOf(false) }
    var isLoading by remember(profile.title) { mutableStateOf(false) }
    // Полноэкранный просмотр аватарки профиля.
    var avatarViewerOpen by remember { mutableStateOf(false) }

    LaunchedEffect(profile.chatId, profile.username, repository, profile.official, profile.isChannel) {
        if (repository == null || profile.official || profile.isChannel ||
            (profile.username.isBlank() && profile.chatId.isBlank())
        ) return@LaunchedEffect
        while (true) {
            try {
                // Ищем по реальному @username, а при его отсутствии — по user_key.
                val p = if (profile.username.isNotBlank()) {
                    repository.userProfile(username = profile.username)
                } else {
                    repository.userProfile(userKey = profile.chatId)
                }
                if (p != null && p.optBoolean("ok", false)) {
                    val human = humanUsername(Json.get(p, "username"))
                    if (human.isNotBlank()) displayUsername = human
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
                    presenceTick++
                }
            } catch (_: Exception) { }
            // Свежий last_seen_ts при открытии (сразу) и далее каждые 5 секунд —
            // идентично шапке переписки и списку чатов.
            delay(5000)
        }
    }

    // Счётчик подписчиков и статус подписки официального канала (без аккаунта создателя).
    LaunchedEffect(profile.official, repository) {
        if (profile.official && repository != null) {
            while (true) {
                try {
                    val (st, ok) = repository.channelStatus()
                    if (ok && st != null) {
                        channelSubscribed = st.optBoolean("subscribed", false)
                        val subs = st.optInt("subscribers", 0)
                        if (subs >= 0) subscribersCount = subs
                    }
                } catch (_: Exception) { }
                delay(15000)
            }
        }
    }

    // Список подписчиков официального канала — только для его владельца.
    // Аккаунт создателя на сервере и на клиенте исключён из списка.
    // isLoading гарантированно снимается в finally при любом ответе или ошибке —
    // спиннер «Загружаем подписчиков…» никогда не крутится бесконечно.
    LaunchedEffect(profile.official, isOwner, repository) {
        if (profile.official && isOwner && repository != null) {
            while (true) {
                isLoading = true
                try {
                    val (list, ok) = repository.channelSubscribers()
                    subscribers = if (ok) list.filter { it.userKey != session?.userKey } else emptyList()
                    subscribersLoaded = true
                } catch (_: Exception) {
                    subscribers = emptyList()
                    subscribersLoaded = true
                } finally {
                    isLoading = false
                }
                delay(10000)
            }
        }
    }

    fun toggleChannelSubscription() {
        if (isOwner || channelSubBusy || repository == null) return
        channelSubBusy = true
        val wantUnsubscribe = channelSubscribed
        scope.launch {
            try {
                val (resp, ok) = repository.subscribeChannel(unsubscribe = wantUnsubscribe)
                if (ok) {
                    val newSub = resp?.optBoolean("subscribed", !wantUnsubscribe) ?: !wantUnsubscribe
                    val fallback = subscribersCount + if (newSub) 1 else -1
                    val count = resp?.optInt("subscribers", fallback) ?: fallback
                    channelSubscribed = newSub
                    subscribersCount = count.coerceAtLeast(0)
                    ChatsMemoryCache.channelSubscribed = newSub
                    Toast.makeText(
                        context,
                        if (newSub) "Вы подписались на «АльтСвязь · Новости»" else "Подписка отменена",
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
        profile.official -> if (subscribersCount > 0) "Официальный канал · ${subscribersLabel(subscribersCount)}" else "Официальный канал"
        profile.isChannel -> if (subscribersCount > 0) subscribersLabel(subscribersCount) else "Канал"
        isSelfProfile -> "Заметки и файлы"
        else -> when {
            displayUsername.isNotBlank() -> "@$displayUsername"
            humanUsername(profile.subtitle).isNotBlank() -> "@${humanUsername(profile.subtitle)}"
            else -> profile.subtitle
        }
    }
    val statusLine = when {
        profile.isChannel || profile.official -> ""
        isSelfProfile -> "Личные заметки и файлы"
        else -> presenceTick.let {
            // Читаем presenceTick, чтобы статус пересчитывался каждые 5 секунд.
            formatPresenceStatus(presenceOnline, presenceLastSeen, presenceGender)
        }
    }

    if (avatarViewerOpen) {
        AvatarViewerDialog(
            visible = true,
            name = profile.title,
            username = if (profile.official || profile.isChannel) "" else displayUsername,
            avatarUrl = "",
            seed = profile.seed,
            isChannel = profile.official || profile.isChannel,
            bitmap = profile.bitmap,
            onDismiss = { avatarViewerOpen = false },
        )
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

            // Центр: круглая аватарка 96.dp с мягкой тенью, крупное имя 22.sp + галочка,
            // @username и живой статус (● в сети / был(а) недавно) — в стиле Telegram iOS.
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Тап по аватарке — полноэкранный просмотр (zoom 1f..4f, фон #090D16).
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .shadow(
                            elevation = 12.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color(0x332563EB),
                            spotColor = Color(0x332563EB),
                        )
                        .clip(CircleShape)
                        .pressSpring { avatarViewerOpen = true },
                    contentAlignment = Alignment.Center,
                ) {
                    if (profile.official) {
                        BrandAvatar(kind = BrandKind.CHANNEL, size = 96, modifier = Modifier.size(96.dp))
                    } else {
                        AvatarCircle(
                            seed = profile.seed,
                            size = 96,
                            isChannel = profile.isChannel,
                            showOnline = false,
                            bitmap = profile.bitmap,
                            modifier = Modifier.size(96.dp),
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        profile.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkBlack,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        lineHeight = 27.sp,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    // Синяя галочка — только у «Поддержки», «АльтСвязь · Новости»,
                    // главного создателя и верифицированных сервером людей. У «Избранного» её нет.
                    if (!isSelfProfile && (profile.verified || profile.creator || profile.official || profile.isChannel)) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge(size = 21.dp, tint = StatusBlue)
                    }
                }
                if (usernameLine.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        usernameLine,
                        fontSize = 14.sp,
                        color = StatusGrey,
                        fontWeight = FontWeight.Normal,
                    )
                }
                if (statusLine.isNotBlank()) {
                    Spacer(Modifier.height(7.dp))
                    if (isPersonal && !isSelfProfile && presenceOnline && statusLine == "в сети") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(OnlineGreen.copy(alpha = 0.12f))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Box(
                                Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(OnlineGreen),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "в сети",
                                fontSize = 13.sp,
                                color = Color(0xFF16A34A),
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    } else {
                        Text(
                            statusLine,
                            fontSize = 14.sp,
                            color = if (presenceOnline) StatusBlue else StatusGrey,
                            fontWeight = if (presenceOnline) FontWeight.Medium else FontWeight.Normal,
                        )
                    }
                }
                // Кнопка «Подписаться / Отписаться» — только для подписчиков канала.
                // Владелец канала на себя не подписывается, поэтому её не видит.
                if (profile.official && !isOwner) {
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = { toggleChannelSubscription() },
                        enabled = !channelSubBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (channelSubscribed) Color(0xFFE8EEF9) else StatusBlue,
                            disabledContainerColor = Color(0xFFCBD5E1),
                        ),
                        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 10.dp),
                    ) {
                        Text(
                            when {
                                channelSubBusy -> "Подписка…"
                                channelSubscribed -> "Отписаться"
                                else -> "Подписаться"
                            },
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (channelSubscribed) StatusBlue else Color.White,
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Ряд из 4 скруглённых карточек быстрых действий: Позвонить · Написать · Звук · Ещё.
            val isChannelProfile = profile.isChannel || profile.official
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ActionCard(
                    icon = Icons.Rounded.Call,
                    label = "Позвонить",
                    enabled = canCall && !isChannelProfile && !isSelfProfile,
                    onClick = { if (canCall) onStartCall(true) },
                    modifier = Modifier.weight(1f),
                )
                ActionCard(
                    icon = Icons.Rounded.ChatBubble,
                    label = "Написать",
                    enabled = profile.chatId.isNotBlank(),
                    onClick = { if (profile.chatId.isNotBlank()) onOpenChat(profile.chatId, profile.title) },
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
                ActionCard(
                    icon = Icons.Rounded.MoreHoriz,
                    label = "Ещё",
                    enabled = true,
                    onClick = { moreSheetOpen = true },
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(16.dp))

            // Сгруппированные карточки информации (RoundedCornerShape(18.dp), обводка 0.6.dp):
            // @username (копирование в 1 тап), «О себе» / описание, E2EE и медиа.
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (usernameLine.isNotBlank() && !profile.official) {
                    InfoGroupCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val raw = displayUsername.ifBlank {
                                        usernameLine.removePrefix("@").substringBefore(" ·")
                                    }.trim().removePrefix("@")
                                    if (raw.isNotBlank()) {
                                        clipboard.setText(AnnotatedString("@$raw"))
                                        Toast.makeText(context, "Имя пользователя скопировано", Toast.LENGTH_SHORT).show()
                                    }
                                }
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(StatusBlue.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Link, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Имя пользователя", style = AltType.Caption, color = StatusGrey)
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    if (usernameLine.startsWith("@")) usernameLine else "@$usernameLine",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkBlack,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Скопировать @username",
                                tint = StatusBlue,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                if (isPersonal || profile.description.isNotBlank()) {
                    InfoGroupCard {
                        if (isPersonal) {
                            ProfileListRow(
                                title = "О себе",
                                value = bio.ifBlank { "Пока ничего не рассказано" },
                                showChevron = false,
                            )
                            HorizontalDivider(color = ProfileDivider, thickness = 0.6.dp, modifier = Modifier.padding(start = 16.dp))
                            ProfileListRow(
                                title = "Живой статус",
                                value = mood.ifBlank { "Статус пока не указан" },
                                showChevron = false,
                            )
                            HorizontalDivider(color = ProfileDivider, thickness = 0.6.dp, modifier = Modifier.padding(start = 16.dp))
                            ProfileListRow(
                                title = "Интересы",
                                value = if (interests.isNotEmpty()) interests.joinToString(" · ") else "Интересы пока не выбраны",
                                showChevron = false,
                            )
                        } else if (profile.description.isNotBlank()) {
                            ProfileListRow(
                                title = "О канале",
                                value = profile.description,
                                showChevron = false,
                            )
                        }
                    }
                }

                // Чистая карточка «Шифрование E2EE · Включено» с визуальным отпечатком 4×4.
                if (!isSelfProfile) {
                    val fpForCard = if (profile.e2ee) profile.e2eeFingerprint else ""
                    E2eeCard(
                        fingerprint = fpForCard,
                        symbols = profile.e2eeSymbols,
                        enabled = profile.e2ee,
                        statusText = if (profile.e2ee) "Включено" else "Ожидание ключа",
                        onClick = { e2eeSheetOpen = true },
                    )
                }
            }

            // Вкладка «Подписчики» официального канала — только для владельца канала.
            // Обычные пользователи список подписчиков не видят.
            if (profile.official && isOwner) {
                Spacer(Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.People,
                        contentDescription = null,
                        tint = StatusBlue,
                        modifier = Modifier.size(19.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Подписчики",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = InkBlack,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        subscribersLabel(subscribersCount),
                        fontSize = 13.sp,
                        color = StatusGrey,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(ProfileCard),
                ) {
                    when {
                        isLoading && subscribers.isEmpty() -> Row(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                color = StatusBlue,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Text("Загружаем подписчиков…", fontSize = 14.sp, color = StatusGrey)
                        }
                        subscribers.isEmpty() -> Text(
                            "Пока нет подписчиков",
                            fontSize = 14.sp,
                            color = StatusGrey,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        )
                        else -> {
                            subscribers.forEachIndexed { index, person ->
                                SubscriberRow(person)
                                if (index < subscribers.lastIndex) {
                                    HorizontalDivider(
                                        color = ProfileDivider,
                                        thickness = 0.5.dp,
                                        modifier = Modifier.padding(start = 62.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Вложения переписки (только личный чат): Медиа / Голосовые / Ссылки.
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

    // Плавная шторка снизу «Шифрование и безопасность»: E2EE, отпечаток 4×4 и параметры.
    if (e2eeSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val fpRaw = profile.e2eeFingerprint.uppercase().replace(" ", "").replace("-", "")
        val fpGroups = if (fpRaw.isBlank()) "—" else fpRaw.chunked(4).take(4).joinToString(" ")
        ModalBottomSheet(
            onDismissRequest = { e2eeSheetOpen = false },
            sheetState = sheetState,
            containerColor = ProfileCard,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier.size(36.dp).background(StatusBlue.copy(alpha = 0.12f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(20.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Шифрование E2EE", fontSize = 18.sp, fontWeight = FontWeight.SemiBold, color = InkBlack)
                        Text(
                            if (profile.e2ee) "Включено · ECDH P-256 + AES-256-GCM" else "Ожидание ключа собеседника",
                            fontSize = 12.sp,
                            color = if (profile.e2ee) Color(0xFF16A34A) else Color(0xFFB45309),
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                E2eeFingerprintGrid(fingerprint = fpRaw, symbols = profile.e2eeSymbols)
                Spacer(Modifier.height(14.dp))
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
                HorizontalDivider(color = ProfileDivider, thickness = 0.6.dp)
                SecureParamRow("Протокол", "ECDH P-256 + AES-256-GCM")
                HorizontalDivider(color = ProfileDivider, thickness = 0.6.dp)
                SecureParamRow("Резервная копия", "PBKDF2-SHA256")
                HorizontalDivider(color = ProfileDivider, thickness = 0.6.dp)
                SecureParamRow("Антифрод-фильтр", if (session?.antiScamEnabled != false) "Включён" else "Выключен")
                HorizontalDivider(color = ProfileDivider, thickness = 0.6.dp)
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

    // Шторка «Ещё»: поделиться профилем, скопировать @username, открыть диалог.
    if (moreSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { moreSheetOpen = false },
            sheetState = sheetState,
            containerColor = ProfileCard,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 28.dp)) {
                Text(
                    "Действия",
                    style = AltType.SectionTitle,
                    color = InkBlack,
                    modifier = Modifier.padding(start = 8.dp, bottom = 8.dp),
                )
                MoreSheetRow(
                    icon = Icons.Rounded.Share,
                    title = "Поделиться профилем",
                    onClick = {
                        moreSheetOpen = false
                        shareProfileLink()
                    },
                )
                val uname = displayUsername.ifBlank { profile.username }.trim().removePrefix("@")
                if (uname.isNotBlank()) {
                    HorizontalDivider(color = ProfileDivider, thickness = 0.6.dp, modifier = Modifier.padding(start = 52.dp))
                    MoreSheetRow(
                        icon = Icons.Rounded.ContentCopy,
                        title = "Скопировать @$uname",
                        onClick = {
                            moreSheetOpen = false
                            clipboard.setText(AnnotatedString("@$uname"))
                            Toast.makeText(context, "Имя пользователя скопировано", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
                if (profile.chatId.isNotBlank()) {
                    HorizontalDivider(color = ProfileDivider, thickness = 0.6.dp, modifier = Modifier.padding(start = 52.dp))
                    MoreSheetRow(
                        icon = Icons.Rounded.ChatBubble,
                        title = "Открыть диалог",
                        onClick = {
                            moreSheetOpen = false
                            onOpenChat(profile.chatId, profile.title)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreSheetRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(StatusBlue.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Text(title, style = AltType.Body.copy(fontWeight = FontWeight.Medium), color = InkBlack, modifier = Modifier.weight(1f))
    }
}

/** Белая карточка-кнопка быстрого действия (Позвонить / Написать / Звук / Ещё). */
@Composable
private fun ActionCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    muted: Boolean = false,
) {
    val tint = when {
        !enabled -> Color(0xFFCBD5E1)
        muted -> StatusGrey
        else -> StatusBlue
    }
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ProfileCard)
            .border(0.6.dp, CardBorder, RoundedCornerShape(16.dp))
            .pressSpring(enabled = enabled) { onClick() }
            .padding(vertical = 12.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(tint.copy(alpha = if (enabled) 0.12f else 0.08f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            label,
            fontSize = 11.sp,
            color = if (!enabled) Color(0xFFCBD5E1) else InkBlack,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Сгруппированная карточка информации профиля (скругление 18.dp, тонкая обводка 0.6.dp). */
@Composable
private fun InfoGroupCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(ProfileCard)
            .border(0.6.dp, CardBorder, RoundedCornerShape(18.dp)),
    ) {
        content()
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

/** Строка подписчика в списке владельца канала (без аккаунта создателя). */
@Composable
private fun SubscriberRow(person: Person) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarCircle(
            seed = person.nick.ifEmpty { person.username.ifEmpty { person.code } },
            size = 38,
            showOnline = person.isOnline,
            bitmap = remember(person.avatarUrl) { decodeBase64Image(person.avatarUrl) },
            modifier = Modifier.size(38.dp),
        )
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    person.nick.ifEmpty { person.username.ifEmpty { "Пользователь" } },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = InkBlack,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (person.verified) {
                    Spacer(Modifier.width(4.dp))
                    VerifiedBadge(size = 14.dp, tint = StatusBlue)
                }
            }
            if (person.username.isNotBlank()) {
                Text(
                    "@${person.username}",
                    fontSize = 12.sp,
                    color = StatusGrey,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (person.isOnline || person.onlineLabel.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                if (person.isOnline) "в сети" else person.onlineLabel,
                fontSize = 12.sp,
                color = if (person.isOnline) StatusBlue else StatusGrey,
                maxLines = 1,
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
