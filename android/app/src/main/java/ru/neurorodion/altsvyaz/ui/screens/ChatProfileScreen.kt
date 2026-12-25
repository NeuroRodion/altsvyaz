package ru.neurorodion.altsvyaz.ui.screens

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.DeviceUtils
import ru.neurorodion.altsvyaz.data.Message
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Person
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.formatLastSeen
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg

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

private val TabMedia = 0
private val TabVoice = 1
private val TabLinks = 2
private val TabMembers = 3

private val TabIcons = listOf(
    Icons.Rounded.Image,
    Icons.Rounded.AudioFile,
    Icons.Rounded.Link,
    Icons.Rounded.Group,
)
private val TabEmptyTexts = listOf(
    "Пока нет фото и видео",
    "Пока нет голосовых сообщений",
    "Пока нет ссылок",
    "Пока нет участников",
)

private const val HeaderStart = 0xFF1A6DFF
private const val HeaderMid = 0xFF0F7DF6
private const val HeaderEnd = 0xFF0099FF

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChatProfileScreen(
    profile: ProfileData,
    onClose: () -> Unit,
    session: ru.neurorodion.altsvyaz.data.Session? = null,
    onChannelAuthorModeChanged: (Boolean) -> Unit = {},
    repository: NetworkRepository? = null,
    onOpenChat: (String, String) -> Unit = { _, _ -> },
    onStartCall: (Boolean) -> Unit = {},
) {
    var selectedTab by remember { mutableStateOf(TabMedia) }
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val muteId = profile.chatId.ifBlank { profile.subtitle.removePrefix("@") }
    val isCreator = session != null && (DeviceUtils.isCreator(session.username, session.displayName) || session.isCreator)
    var pendingDelete by remember { mutableStateOf<Person?>(null) }
    var deleting by remember { mutableStateOf(false) }
    var muted by remember(muteId) { mutableStateOf(session?.isChatMuted(muteId) ?: false) }
    var e2eeCardOpen by remember { mutableStateOf(false) }
    var fingerprintInput by remember { mutableStateOf("") }
    var fingerprintChecked by remember { mutableStateOf<Boolean?>(null) }
    var myInterests by remember { mutableStateOf<Set<String>>(emptySet()) }
    var mediaMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }
    var voiceMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }
    var linkMsgs by remember(profile.chatId, profile.username) { mutableStateOf<List<Message>>(emptyList()) }

    // Мои интересы — для подсветки общих тегов в карточке собеседника.
    LaunchedEffect(repository) {
        if (repository != null) {
            try {
                val me = repository.userProfile()
                if (me != null && me.optBoolean("ok", false)) {
                    val arr = me.optJSONArray("interests")
                    if (arr != null) {
                        val s = mutableSetOf<String>()
                        for (i in 0 until arr.length()) {
                            val t = arr.optString(i, "").trim().lowercase()
                            if (t.isNotEmpty()) s.add(t)
                        }
                        myInterests = s
                    }
                }
            } catch (_: Exception) { }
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

    // Детали флагманского профиля (статус, «О себе», интересы)
    var bio by remember(profile.chatId, profile.username) { mutableStateOf(profile.bio) }
    var mood by remember(profile.chatId, profile.username) { mutableStateOf(profile.moodStatus) }
    var interests by remember(profile.chatId, profile.username) { mutableStateOf(profile.interests) }
    // Реальный статус присутствия собеседника (личный профиль, не канал).
    var presenceOnline by remember(profile.chatId, profile.username) { mutableStateOf(profile.isOnline) }
    var presenceLastSeen by remember(profile.chatId, profile.username) { mutableStateOf(profile.lastSeenAt) }
    LaunchedEffect(profile.chatId, profile.username, repository, profile.official, profile.isChannel) {
        if (repository != null && !profile.official && !profile.isChannel && profile.username.isNotBlank()) {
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
                    }
                } catch (_: Exception) { }
                delay(15000)
            }
        }
    }

    val roomKey = if (profile.official) "channel" else ""
    var members by remember(roomKey) { mutableStateOf<List<Person>>(emptyList()) }
    var membersTotal by remember(roomKey) { mutableStateOf(profile.membersCount) }
    var onlineTotal by remember(roomKey) { mutableStateOf(profile.onlineCount) }
    LaunchedEffect(roomKey, repository) {
        if (roomKey.isNotBlank() && repository != null) {
            while (true) {
                try {
                    val (rm, ok) = repository.roomMembers(roomKey)
                    if (ok && rm != null) {
                        members = rm.members
                        membersTotal = rm.totalCount
                        onlineTotal = rm.onlineCount
                    }
                } catch (_: Exception) { }
                delay(15000)
            }
        }
    }

    val subtitleText = when (roomKey) {
        "channel" -> if (membersTotal > 0) "$membersTotal подписчиков" else profile.subtitle
        else -> profile.subtitle
    }
    val tabs = buildList {
        add("Медиа")
        add("Голосовые")
        add("Ссылки")
        if (roomKey.isNotBlank()) {
            add(if (roomKey == "channel") "Подписчики ($membersTotal)" else "Участники ($membersTotal)")
        }
    }
    val canCall = !profile.isChannel && !profile.official && profile.chatId.isNotBlank() &&
        (session?.isVerified == true || session?.isCreator == true ||
            (session != null && DeviceUtils.isCreator(session.username, session.displayName)))

    Scaffold(
        containerColor = Background,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            // ===== Премиальная фирменная шапка =====
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(Color(HeaderStart), Color(HeaderEnd)),
                            start = androidx.compose.ui.geometry.Offset(0f, 0f),
                            end = androidx.compose.ui.geometry.Offset(1080f, 760f),
                        )
                    )
                    .statusBarsPadding()
                    .padding(start = 8.dp, end = 16.dp, top = 4.dp, bottom = 22.dp),
            ) {
                // Кнопка «Назад»
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.align(Alignment.TopStart),
                ) {
                    Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = Color.White)
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 30.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        if (profile.official) {
                            BrandAvatar(kind = BrandKind.CHANNEL, size = 104, modifier = Modifier.size(104.dp))
                        } else {
                            AvatarCircle(
                                seed = profile.seed,
                                size = 104,
                                isChannel = profile.isChannel,
                                bitmap = profile.bitmap,
                                modifier = Modifier.size(104.dp).border(3.5.dp, Color.White, CircleShape),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            profile.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            lineHeight = 24.sp,
                        )
                        // Крупная синяя галочка — только для официального канала,
                        // подтверждённого профиля или создателя.
                        if (profile.official || profile.verified || profile.creator) {
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Rounded.Verified,
                                contentDescription = "Официально",
                                tint = Color(0xFF2563EB),
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f),
                        )
                    }
                    // Реальный статус присутствия собеседника сразу под именем и @username:
                    // зелёная точка и «● в сети» либо точное время последнего визита.
                    if (!profile.isChannel && !profile.official) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .padding(horizontal = 12.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (presenceOnline) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(Color(0xFF4ADE80), CircleShape),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "● в сети",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            } else {
                                val lastSeenText = formatLastSeen(false, presenceLastSeen)
                                Text(
                                    if (lastSeenText == "—") "был(а) давно" else lastSeenText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontWeight = FontWeight.Medium,
                                )
                            }
                        }
                    }
                    if (profile.e2ee) {
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFF16A34A).copy(alpha = 0.92f))
                                .clickable {
                                    fingerprintInput = ""
                                    fingerprintChecked = null
                                    e2eeCardOpen = true
                                }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Rounded.Lock,
                                contentDescription = "Сквозное шифрование E2EE",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "Сквозное шифрование E2EE 🔒",
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                    if (profile.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            profile.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    // 4 быстрые кнопки действий в ряд
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        QuickAction(
                            icon = Icons.Rounded.ChatBubble,
                            label = "Написать",
                            onClick = {
                                if (profile.chatId.isNotBlank()) onOpenChat(profile.chatId, profile.title)
                            },
                            modifier = Modifier.weight(1f),
                        )
                        if (canCall) {
                            QuickAction(
                                icon = Icons.Rounded.Call,
                                label = "Аудио",
                                onClick = { onStartCall(true) },
                                modifier = Modifier.weight(1f),
                            )
                            QuickAction(
                                icon = Icons.Rounded.Videocam,
                                label = "Видео",
                                onClick = { onStartCall(false) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        QuickAction(
                            icon = if (muted) Icons.Rounded.NotificationsOff else Icons.Rounded.Notifications,
                            label = "Звук",
                            active = !muted,
                            onClick = {
                                if (session != null && muteId.isNotBlank()) {
                                    muted = !muted
                                    session.toggleChatMute(muteId)
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // ===== Карточки 20.dp: защита, живой статус, «О себе», интересы =====
            // Для канала (isChannel == true) личные блоки «Живой статус», «О себе»
            // и «Интересы» скрыты — они не относятся к каналу.
            if (!profile.isChannel) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Заметная карточка «🛡️ Защита АльтСвязь: Включена» сразу под шапкой собеседника:
                // сквозное шифрование + щит от мошенников + проверка 8-значного отпечатка.
                if (!profile.official) {
                    Surface(
                        color = Color(0xFFECFDF5),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF22C55E).copy(alpha = 0.55f)),
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                fingerprintInput = ""
                                fingerprintChecked = null
                                e2eeCardOpen = true
                            },
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color(0xFF16A34A), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Shield,
                                    contentDescription = "Защита АльтСвязь",
                                    tint = Color.White,
                                    modifier = Modifier.size(21.dp),
                                )
                            }
                            Spacer(Modifier.width(11.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Color(0xFF22C55E), CircleShape),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "🛡️ Защита АльтСвязь: Включена",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF14532D),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    "Сквозное шифрование и щит от мошенников активны",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF166534),
                                    maxLines = 2,
                                )
                                if (profile.e2ee && profile.e2eeFingerprint.isNotBlank()) {
                                    Spacer(Modifier.height(6.dp))
                                    Surface(
                                        color = Color.White,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, Color(0xFF22C55E).copy(alpha = 0.35f)),
                                    ) {
                                        Text(
                                            "Отпечаток: ${profile.e2eeFingerprint} · Проверить ›",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFF0B3B8C),
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Ключ E2EE ещё не получен — откройте чат позже",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF166534),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
                // Живой статус-настроение собеседника
                Surface(color = Paper, shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        Text(
                            "Живой статус",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkTertiary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        if (mood.isNotBlank()) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(RoyalBlue.copy(alpha = 0.12f))
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(modifier = Modifier.size(8.dp).background(OnlineGreen, CircleShape))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    mood,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkMain,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        } else {
                            Text(
                                "Статус пока не указан",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                }
                // О себе
                Surface(color = Paper, shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "О себе",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkTertiary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            bio.ifBlank { "Пока ничего не рассказал(а) о себе." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (bio.isNotBlank()) InkMain else InkSecondary,
                        )
                    }
                }
                // Теги интересов собеседника (общие подсвечиваются зелёным)
                Surface(color = Paper, shape = RoundedCornerShape(20.dp), shadowElevation = 1.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "Интересы",
                            style = MaterialTheme.typography.labelLarge,
                            color = InkTertiary,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.height(8.dp))
                        if (interests.isNotEmpty()) {
                            // Многострочная сетка чипсов FlowRow — без обрезки длинных тегов.
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                interests.forEach { tag ->
                                    val common = tag.lowercase() in myInterests
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(
                                                if (common) Color(0xFF16A34A).copy(alpha = 0.14f)
                                                else RoyalBlue.copy(alpha = 0.10f)
                                            )
                                            .padding(vertical = 7.dp, horizontal = 11.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            if (common) "✓ $tag" else tag,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (common) Color(0xFF15803D) else RoyalBlue,
                                            fontWeight = FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                "Интересы пока не выбраны",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                }
            }
            }

            // ===== Табы =====
            ScrollTabRow(
                labels = tabs,
                icons = if (roomKey.isNotBlank()) TabIcons else TabIcons.dropLast(1),
                selected = selectedTab,
                onSelect = { selectedTab = it },
            )

            // ===== Содержимое =====
            if (roomKey.isNotBlank() && selectedTab == TabMembers) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(top = 8.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (members.isEmpty()) {
                        item {
                            Text(
                                if (roomKey == "channel") "Пока нет подписчиков" else "Пока нет участников",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(28.dp),
                            )
                        }
                    }
                    items(members, key = { it.userKey.ifEmpty { it.username } }) { person ->
                        val canDelete = isCreator && session != null &&
                            (person.userKey.isNotBlank() || person.username.isNotBlank() || person.nick.isNotBlank()) &&
                            person.userKey != session.userKey &&
                            !person.username.equals(session.username, ignoreCase = true)
                        MemberRow(
                            person = person,
                            canDelete = canDelete,
                            onDelete = { pendingDelete = person },
                            onClick = {
                                if (person.code.isNotBlank()) {
                                    onOpenChat(person.code, person.nick.ifEmpty { person.username })
                                }
                            },
                        )
                    }
                }
            } else {
                val currentList: List<Message> = when (selectedTab) {
                    TabMedia -> mediaMsgs
                    TabVoice -> voiceMsgs
                    TabLinks -> linkMsgs
                    else -> emptyList()
                }
                if (currentList.isNotEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                        contentPadding = PaddingValues(top = 10.dp, bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (selectedTab == TabMedia) {
                            items(currentList, key = { "m_" + it.id }) { msg ->
                                Surface(color = Paper, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        val bmp = remember(msg.attachmentB64) { decodeBase64Image(msg.attachmentB64) }
                                        if (bmp != null) {
                                            Image(
                                                bitmap = bmp.asImageBitmap(),
                                                contentDescription = "Фото из переписки",
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(200.dp)
                                                    .clip(RoundedCornerShape(14.dp)),
                                            )
                                            Spacer(Modifier.height(6.dp))
                                        }
                                        if (msg.text.isNotBlank()) {
                                            Text(
                                                msg.text,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkMain,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Text(
                                            msg.created,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkTertiary,
                                            modifier = Modifier.padding(horizontal = 4.dp),
                                        )
                                    }
                                }
                            }
                        } else if (selectedTab == TabVoice) {
                            items(currentList, key = { "v_" + it.id }) { msg ->
                                Surface(color = Paper, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .background(RoyalBlue.copy(alpha = 0.12f), CircleShape),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Rounded.AudioFile,
                                                contentDescription = null,
                                                tint = RoyalBlue,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                if (msg.durationMs > 0) "Голосовое · ${msg.durationMs / 1000} с"
                                                else "Голосовое сообщение",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = InkMain,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Text(
                                                msg.created,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkTertiary,
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(currentList, key = { "l_" + it.id }) { msg ->
                                Surface(color = Paper, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = RoyalBlue,
                                            maxLines = 4,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            msg.created,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkTertiary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Surface(
                            color = Paper,
                            shadowElevation = 5.dp,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(0.88f),
                        ) {
                            Column(
                                modifier = Modifier
                                    .padding(28.dp)
                                    .fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val tabIcon = TabIcons.getOrNull(selectedTab) ?: Icons.Rounded.Image
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .background(RoyalBlue.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(tabIcon, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(26.dp))
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    TabEmptyTexts.getOrNull(selectedTab) ?: "Пусто",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = InkMain,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    "Содержимое появится здесь, когда станет доступно.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkSecondary,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Подтверждение удаления пользователя/аккаунта создателем
    val deleteTarget = pendingDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { if (!deleting) pendingDelete = null },
            containerColor = Paper,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Удалить пользователя?", color = InkMain, fontWeight = FontWeight.Bold) },
            text = { Text("Удалить пользователя и его аккаунт?", color = InkSecondary) },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        val repo = repository
                        // Берём реальный user_key участника; если вдруг пуст — пробуем найти по username.
                        val targetKey = deleteTarget.userKey.trim().ifEmpty {
                            members.firstOrNull {
                                it.username.isNotBlank() &&
                                    it.username.equals(deleteTarget.username, ignoreCase = true)
                            }?.userKey?.trim().orEmpty()
                        }
                        val targetDisplayName = deleteTarget.nick.trim().ifEmpty {
                            members.firstOrNull { it.userKey.trim() == targetKey }?.nick?.trim().orEmpty()
                        }
                        // Сразу убираем участника из списка на экране (без ожидания сервера).
                        val removedKey = targetKey.ifBlank { deleteTarget.userKey.trim() }
                        members = members.filterNot {
                            (removedKey.isNotBlank() && it.userKey == removedKey) ||
                                (deleteTarget.username.isNotBlank() &&
                                    it.username.equals(deleteTarget.username, ignoreCase = true)) ||
                                (targetDisplayName.isNotBlank() &&
                                    it.nick.equals(targetDisplayName, ignoreCase = true))
                        }
                        membersTotal = (membersTotal - 1).coerceAtLeast(0)
                        pendingDelete = null
                        if (repo == null) {
                            android.widget.Toast.makeText(
                                context, "Пользователь убран из списка", android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            deleting = true
                            scope.launch {
                                try {
                                    val (resp, ok) = repo.adminDeleteUser(targetKey, deleteTarget.username, targetDisplayName)
                                    if (ok) {
                                        session?.removeSavedAccount(deleteTarget.username, deleteTarget.userKey)
                                        android.widget.Toast.makeText(
                                            context, "Пользователь и аккаунт удалены", android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    } else {
                                        val err = Json.get(resp, "error").ifEmpty { "Не удалось удалить пользователя" }
                                        android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_LONG).show()
                                    }
                                } catch (_: Exception) {
                                    android.widget.Toast.makeText(
                                        context, "Нет связи с сервером", android.widget.Toast.LENGTH_SHORT
                                    ).show()
                                } finally {
                                    deleting = false
                                }
                            }
                        }
                    },
                ) {
                    Text("Удалить", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }, enabled = !deleting) {
                    Text("Отмена", color = InkSecondary)
                }
            },
        )
    }

    if (e2eeCardOpen) {
        androidx.compose.ui.window.Dialog(onDismissRequest = { e2eeCardOpen = false }) {
            Surface(
                color = Paper,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier.size(52.dp).background(Color(0xFF16A34A).copy(alpha = 0.14f), RoundedCornerShape(26.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFF16A34A), modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Сквозное шифрование E2EE",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkMain,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Сообщения шифруются на устройстве (ECDH P-256 + HKDF-SHA256 + AES-256-GCM). Даже сервер не видит переписку.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        textAlign = TextAlign.Center,
                    )
                    if (profile.e2eeFingerprint.isNotBlank()) {
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Отпечаток ключей пары (8 знаков)",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkTertiary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            profile.e2eeFingerprint,
                            style = MaterialTheme.typography.headlineSmall,
                            color = InkMain,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        if (profile.e2eeSymbols.isNotEmpty()) {
                            Spacer(Modifier.height(12.dp))
                            Text(
                                "4 символа проверки",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkTertiary,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                profile.e2eeSymbols.forEach { sym ->
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(Color(0xFF16A34A).copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(sym, fontSize = 24.sp)
                                    }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Сверьте отпечаток и символы с собеседником по другому каналу связи, чтобы исключить подмену ключей.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        // Проверка 8-значного отпечатка: введите отпечаток собеседника для сверки
                        OutlinedTextField(
                            value = fingerprintInput,
                            onValueChange = {
                                fingerprintInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' || ch == ' ' }.take(12)
                                fingerprintChecked = null
                            },
                            placeholder = { Text("Введите 8-значный отпечаток", color = InkTertiary, style = MaterialTheme.typography.bodySmall) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val entered = fingerprintInput.replace(" ", "").replace("-", "").uppercase()
                                val expected = profile.e2eeFingerprint.replace(" ", "").replace("-", "").uppercase()
                                fingerprintChecked = entered.isNotEmpty() && entered == expected
                            },
                            enabled = fingerprintInput.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                        ) {
                            Text("Проверить отпечаток", color = Color.White, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.labelLarge)
                        }
                        val checked = fingerprintChecked
                        if (checked != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (checked) "✓ Отпечаток совпадает — ключи подтверждены"
                                else "✕ Отпечаток не совпадает. Не отправляйте конфиденциальные данные.",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (checked) Color(0xFF16A34A) else Color(0xFFDC2626),
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { e2eeCardOpen = false },
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        Text("Понятно", color = Color.White)
                    }
                }
            }
        }
    }
}

/** Круглая кнопка быстрого действия в шапке профиля. */
@Composable
private fun QuickAction(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = true,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = if (active) 0.95f else 0.6f),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
        containerColor = Background,
        contentColor = RoyalBlue,
        divider = {
            androidx.compose.material3.HorizontalDivider(color = Hairline, thickness = 0.5.dp)
        },
    ) {
        labels.forEachIndexed { index, label ->
            androidx.compose.material3.Tab(
                selected = selected == index,
                onClick = { onSelect(index) },
                text = {
                    Text(
                        label,
                        fontWeight = if (selected == index) FontWeight.SemiBold else FontWeight.Medium,
                        style = MaterialTheme.typography.labelLarge,
                        fontSize = 12.sp,
                        maxLines = 1,
                        softWrap = false,
                        textAlign = TextAlign.Center,
                    )
                },
                icon = {
                    Icon(icons.getOrNull(index) ?: Icons.Rounded.Image, contentDescription = null, modifier = Modifier.size(20.dp))
                },
            )
        }
    }
}

@Composable
private fun MemberRow(
    person: Person,
    onClick: () -> Unit,
    canDelete: Boolean = false,
    onDelete: () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = person.code.isNotBlank()) { onClick() }
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarCircle(
            seed = person.nick.ifEmpty { person.username },
            size = 46,
            showOnline = person.isOnline,
            bitmap = remember(person.avatarUrl) { decodeBase64Image(person.avatarUrl) },
            modifier = Modifier.size(46.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    person.nick.ifEmpty { person.username }.ifEmpty { "Пользователь" },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = InkMain,
                    maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (person.verified || DeviceUtils.isCreator(person.username, person.nick)) {
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        Icons.Rounded.Verified,
                        contentDescription = "Подтверждён",
                        tint = Color(0xFF2563EB),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Text(
                when {
                    person.isTyping -> "✍️ печатает…"
                    person.isOnline -> "🟢 в сети"
                    person.onlineLabel.isNotBlank() -> person.onlineLabel
                    else -> ru.neurorodion.altsvyaz.ui.components.formatLastSeen(false, person.lastSeenAt)
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (person.isTyping) RoyalBlue else if (person.isOnline) Color(0xFF10B981) else InkSecondary,
                maxLines = 1,
            )
        }
        if (canDelete) {
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Rounded.DeleteOutline,
                    contentDescription = "Удалить пользователя",
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
