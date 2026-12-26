package ru.neurorodion.altsvyaz.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.DeviceUtils
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.data.SupportMessage
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg

private const val SUPPORT_SITE_URL = "https://neurorodion.github.io/altsvyaz/"

/** Быстрая тема обращения: эмодзи, заголовок и стартовый текст сообщения. */
private data class SupportTopic(val emoji: String, val title: String, val prefix: String)

private val QuickTopics = listOf(
    SupportTopic("✓", "Заявка на галочку", "✓ Заявка на галочку: хочу получить синюю галочку верификации."),
    SupportTopic("🐞", "Сообщить об ошибке", "🐞 Сообщить об ошибке: "),
    SupportTopic("💡", "Предложить идею", "💡 Предложить идею: "),
    SupportTopic("🛡️", "Безопасность", "🛡️ Безопасность: "),
)

/** Компактный FAQ «Частые вопросы». */
private val FaqItems = listOf(
    "Как получить синюю галочку?" to
        "Откройте «Мой профиль» → «Получить синюю галочку», скопируйте персональный код и разместите его в описании официальной страницы или канала. Затем нажмите «Проверить автоматически».",
    "Как работают знакомства 18+" to
        "Раздел «Знакомства» доступен только совершеннолетним (18+). Заполните анкету, используйте фильтры по возрасту, полу и городу, выделяйте общие интересы и отправляйте «❤️ Симпатия» — при взаимной симпатии откроется E2EE-чат.",
    "Защищены ли мои сообщения?" to
        "Личные диалоги шифруются на устройстве: ECDH P-256 + HKDF-SHA256 + AES-256-GCM. Ключи не покидают телефон, а сервер хранит только зашифрованный текст.",
    "Как подключить новое устройство?" to
        "Настройки → «Устройства и активные сеансы» → «➕ Подключить устройство». Введите 6-значный код на новом устройстве и подтвердите его на основном — сеанс откроется автоматически.",
    "Можно ли делать скриншоты?" to
        "Да, АльтСвязь не блокирует снимки экрана и запись экрана — делитесь перепиской так, как вам удобно. Личные диалоги при этом защищены сквозным шифрованием E2EE.",
    "Как скрыть статус «в сети»?" to
        "Оформите подписку Премиум и включите режим «Невидимка» в настройках приватности.",
)

/** Быстрые шаблоны ответа создателя в поддержке (1 клик). */
private val CreatorTemplates = listOf(
    "Здравствуйте! Проверяем вашу заявку, скоро ответим.",
    "Галочка верификации выдана ✓",
    "Готово, ошибка исправлена. Спасибо за сообщение!",
    "Спасибо за идею — передали в разработку!",
    "Уточните, пожалуйста, детали: что именно произошло?",
)

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(
    session: Session,
    repository: NetworkRepository,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    val isCreator = DeviceUtils.isCreator(session.username, session.displayName) || session.isCreator
    var supportedMessages by remember { mutableStateOf<List<SupportMessage>>(emptyList()) }
    // Не переключаем режим «создатель/пользователь» после первого кадра —
    // это убирает скачок и мерцание верхних карточек при открытии экрана.
    var isOwner by remember { mutableStateOf(DeviceUtils.isCreator(session.username, session.displayName) || session.isCreator) }
    var selectedPeerKey by remember { mutableStateOf("") }
    var input by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var loading by remember { mutableStateOf(true) }
    var faqOpen by remember { mutableStateOf(false) }
    var verifyFormOpen by remember { mutableStateOf(false) }
    var peerVerified by remember { mutableStateOf(false) }
    var verifyBusy by remember { mutableStateOf(false) }
    var verifyMessage by remember { mutableStateOf("") }

    // Подтверждение удаления обращения (только для создателя)
    var pendingDeleteKey by remember { mutableStateOf("") }
    var pendingDeleteName by remember { mutableStateOf("") }
    var pendingDeleteUsername by remember { mutableStateOf("") }

    suspend fun reload() {
        try {
            val (obj, list) = repository.supportMessages()
            supportedMessages = list
            isOwner = obj?.optBoolean("is_owner", false) == true || isCreator
        } catch (_: Exception) { }
        loading = false
    }

    fun deleteDialogNow(uk: String) {
        val key = uk.trim()
        if (key.isBlank()) return
        // Диалог сразу исчезает из списка (оптимистично)
        supportedMessages = supportedMessages.filterNot { it.userKey == key }
        if (selectedPeerKey == key) selectedPeerKey = ""
        val uname = pendingDeleteUsername
        val dname = pendingDeleteName
        pendingDeleteKey = ""
        pendingDeleteName = ""
        pendingDeleteUsername = ""
        scope.launch {
            try {
                repository.supportDelete(key, uname, dname)
            } catch (_: Exception) { }
            reload()
        }
    }

    LaunchedEffect(Unit) {
        reload()
        while (true) {
            delay(2500)
            reload()
        }
    }

    // Создатель видит все диалоги: группируем обращения по user_key.
    val ownerDialogs = if (isOwner) {
        supportedMessages
            .filter { it.userKey.isNotBlank() }
            .groupBy { it.userKey }
            .map { (uk, list) ->
                val latest = list.maxByOrNull { it.ts }
                Triple(
                    uk,
                    latest?.displayName?.ifBlank { null } ?: latest?.username?.ifBlank { null } ?: uk,
                    list.maxOfOrNull { it.unreadCount } ?: 0,
                )
            }
            .sortedWith(compareByDescending<Triple<String, String, Int>> { it.third }.thenBy { it.first })
    } else emptyList()
    val activePeerKey = if (isOwner) {
        if (selectedPeerKey.isNotBlank() && ownerDialogs.any { it.first == selectedPeerKey }) selectedPeerKey
        else ownerDialogs.firstOrNull()?.first ?: ""
    } else ""

    val shownMessages = when {
        !isOwner -> supportedMessages
        activePeerKey.isBlank() -> emptyList()
        else -> supportedMessages.filter { it.userKey == activePeerKey }.sortedBy { it.ts }
    }

    // Прокрутка вниз без анимации при первом показе (чтобы экран не «прыгал» при открытии)
    // и плавно — только когда пришло новое сообщение.
    var lastScrolledCount by remember { mutableStateOf(-1) }
    LaunchedEffect(shownMessages.size) {
        if (shownMessages.isNotEmpty() && shownMessages.size != lastScrolledCount) {
            val firstScroll = lastScrolledCount < 0
            lastScrolledCount = shownMessages.size
            try {
                if (firstScroll) listState.scrollToItem(shownMessages.size - 1)
                else listState.animateScrollToItem(shownMessages.size - 1)
            } catch (_: Exception) { }
        }
    }

    // Статус верификации собеседника (для кнопки «✓ Выдать / снять галочку»)
    LaunchedEffect(activePeerKey) {
        peerVerified = false
        verifyMessage = ""
        if (isOwner && activePeerKey.isNotBlank()) {
            try {
                val p = repository.userProfile(userKey = activePeerKey)
                if (p != null && p.optBoolean("ok", false)) {
                    peerVerified = p.optBoolean("verified", false) || p.optBoolean("is_verified", false)
                }
            } catch (_: Exception) { }
        }
    }

    fun toggleVerify() {
        if (!isCreator || activePeerKey.isBlank() || verifyBusy) return
        val peer = supportedMessages.firstOrNull { it.userKey == activePeerKey }
        val newState = !peerVerified
        verifyBusy = true
        verifyMessage = ""
        scope.launch {
            try {
                val (resp, ok) = repository.adminVerifyUser(
                    targetUserKey = activePeerKey,
                    username = peer?.username ?: "",
                    displayName = peer?.displayName ?: "",
                    verified = newState,
                )
                if (ok) {
                    peerVerified = newState
                    verifyMessage = if (newState) "Галочка выдана ✓" else "Галочка снята"
                } else {
                    verifyMessage = Json.get(resp, "error").ifEmpty { "Не удалось изменить галочку" }
                }
            } catch (_: Exception) {
                verifyMessage = "Нет связи с сервером"
            }
            verifyBusy = false
        }
    }

    fun send(text: String) {
        val t = text.trim()
        if (t.isEmpty() || sending) return
        if (isOwner && activePeerKey.isBlank()) return
        sending = true
        scope.launch {
            try {
                val (_, ok) = if (isOwner) {
                    repository.supportReply(activePeerKey, t)
                } else {
                    repository.sendSupportMessage(t, "")
                }
                if (ok) {
                    input = ""
                    reload()
                }
            } catch (_: Exception) { }
            sending = false
        }
    }

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Поддержка",
                                style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = InkMain,
                            )
                            Spacer(Modifier.width(5.dp))
                            VerifiedBadge(size = 18.dp)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .background(Color(0xFF22C55E), CircleShape),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                "АльтСвязь · Отвечаем быстро",
                                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Назад", tint = InkMain)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Paper,
                    titleContentColor = InkMain,
                ),
            )
        },
        bottomBar = {
            Surface(color = Paper, shadowElevation = 6.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    // Создатель: быстрые шаблоны ответа в 1 клик
                    if (isOwner && isCreator) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CreatorTemplates.forEach { tpl ->
                                Surface(
                                    color = RoyalBlue.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(999.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.22f)),
                                    modifier = Modifier.clickable { send(tpl) },
                                ) {
                                    Text(
                                        tpl,
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                        color = RoyalBlue,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = input,
                            onValueChange = { if (it.length <= 1000) input = it },
                            placeholder = { Text("Напишите сообщение в поддержку…", color = InkTertiary) },
                            singleLine = false,
                            maxLines = 3,
                            shape = RoundedCornerShape(20.dp),
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = SearchBg,
                                unfocusedContainerColor = SearchBg,
                            ),
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { send(input) },
                            enabled = input.isNotBlank() && !sending,
                        ) {
                            if (sending) {
                                CircularProgressIndicator(
                                    color = RoyalBlue,
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Icon(
                                    Icons.Rounded.Send,
                                    contentDescription = "Отправить",
                                    tint = if (input.isNotBlank()) RoyalBlue else InkTertiary,
                                )
                            }
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            // Быстрые темы обращения в 1 тап + компактный FAQ (для пользователя)
            if (!isOwner) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickTopics.chunked(2).forEach { row ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            row.forEach { topic ->
                                Surface(
                                    color = RoyalBlue.copy(alpha = 0.08f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.22f)),
                                    modifier = Modifier.weight(1f).clickable {
                                        if (topic.title == "Заявка на галочку") {
                                            verifyFormOpen = true
                                        } else {
                                            send(topic.prefix)
                                        }
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(topic.emoji, fontSize = 16.sp)
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            topic.title,
                                            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                            color = RoyalBlue,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 2,
                                        )
                                    }
                                }
                            }
                        }
                    }
                    // Компактная шторка «Частые вопросы (FAQ)»
                    Surface(
                        color = SearchBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().clickable { faqOpen = true },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("❓", fontSize = 15.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Частые вопросы (FAQ)",
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = InkMain,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f),
                            )
                            Text("›", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = InkSecondary)
                        }
                    }
                }
            } else {
                // Создатель: очередь модерации заявок на галочку + компактный FAQ
                Surface(
                    color = RoyalBlue.copy(alpha = 0.08f),
                    shape = RoundedCornerShape(12.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.22f)),
                    modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp).clickable { verifyFormOpen = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Verified, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Модерация галочек",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = RoyalBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text("›", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = RoyalBlue)
                    }
                }
                Surface(
                    color = SearchBg,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp).clickable { faqOpen = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("❓", fontSize = 15.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Частые вопросы (FAQ)",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = InkMain,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                        )
                        Text("›", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, color = InkSecondary)
                    }
                }
            }
            androidx.compose.material3.HorizontalDivider(color = Hairline, thickness = 0.5.dp)

            // Создатель: список всех диалогов пользователей с unread_count
            if (isOwner && ownerDialogs.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ownerDialogs.forEach { (uk, name, unread) ->
                        val selected = uk == activePeerKey
                        val peer = supportedMessages.firstOrNull { it.userKey == uk }
                        Surface(
                            color = if (selected) RoyalBlue else RoyalBlue.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(999.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.30f)),
                            modifier = Modifier.clickable { selectedPeerKey = uk },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    name,
                                    style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                    color = if (selected) Color.White else RoyalBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                )
                                if (unread > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFEF4444), CircleShape)
                                            .padding(horizontal = 6.dp, vertical = 1.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text("$unread", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (isCreator) {
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Удалить обращение",
                                        tint = if (selected) Color.White else Color(0xFFDC2626),
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable {
                                                pendingDeleteKey = uk
                                                pendingDeleteName = name
                                                pendingDeleteUsername = peer?.username ?: ""
                                            },
                                    )
                                }
                            }
                        }
                    }
                }
                androidx.compose.material3.HorizontalDivider(color = Hairline, thickness = 0.5.dp)
            }

            // Шапка активного диалога: имя пользователя + действия создателя
            if (isOwner && activePeerKey.isNotBlank()) {
                val activePeer = supportedMessages.firstOrNull { it.userKey == activePeerKey }
                val activeName = ownerDialogs.firstOrNull { it.first == activePeerKey }?.second ?: activePeerKey
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 8.dp, top = 6.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Диалог: $activeName",
                            style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                            color = InkMain,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        if (isCreator) {
                            // ✓ Выдать / снять галочку
                            Surface(
                                color = if (peerVerified) RoyalBlue else RoyalBlue.copy(alpha = 0.10f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable(enabled = !verifyBusy) { toggleVerify() },
                            ) {
                                Text(
                                    if (peerVerified) "✓ Снять галочку" else "✓ Выдать галочку",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = if (peerVerified) Color.White else RoyalBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.width(4.dp))
                            // 🗑️ Удалить обращение
                            Surface(
                                color = Color(0xFFDC2626).copy(alpha = 0.10f),
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier.clickable {
                                    pendingDeleteKey = activePeerKey
                                    pendingDeleteName = activeName
                                    pendingDeleteUsername = activePeer?.username ?: ""
                                },
                            ) {
                                Text(
                                    "🗑️ Удалить",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFDC2626),
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    if (verifyMessage.isNotBlank()) {
                        Text(
                            verifyMessage,
                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                            color = if (verifyMessage.startsWith("Галочка")) Color(0xFF16A34A) else Color(0xFFDC2626),
                            modifier = Modifier.padding(start = 16.dp, bottom = 4.dp),
                        )
                    }
                }
            }

            // Живой диалог
            if (loading) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = RoyalBlue)
                }
            } else if (shownMessages.isEmpty()) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(24.dp)) {
                        ru.neurorodion.altsvyaz.ui.components.SupportAvatar(size = 64, modifier = Modifier.size(64.dp))
                        Spacer(Modifier.height(12.dp))
                        Text(
                            if (isOwner) "Пока нет обращений" else "Напишите нам — ответим быстро",
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = InkMain,
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (isOwner) "Новые сообщения пользователей появятся здесь автоматически."
                            else "Выберите тему выше или задайте свой вопрос в поле ввода.",
                            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(shownMessages, key = { it.id }) { msg ->
                        val fromSupport = msg.sender == "support"
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (fromSupport) Arrangement.Start else Arrangement.End,
                        ) {
                            Surface(
                                color = if (fromSupport) Color.White else RoyalBlue,
                                shadowElevation = if (fromSupport) 2.dp else 0.dp,
                                shape = RoundedCornerShape(
                                    topStart = if (fromSupport) 4.dp else 18.dp,
                                    topEnd = if (fromSupport) 18.dp else 4.dp,
                                    bottomStart = 18.dp,
                                    bottomEnd = 18.dp,
                                ),
                                modifier = Modifier.fillMaxWidth(0.86f),
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    if (fromSupport) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            ru.neurorodion.altsvyaz.ui.components.SupportAvatar(
                                                size = 18,
                                                modifier = Modifier.size(18.dp),
                                            )
                                            Spacer(Modifier.width(5.dp))
                                            Text(
                                                "Поддержка",
                                                style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                                color = RoyalBlue,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            VerifiedBadge(size = 13.dp)
                                        }
                                        Spacer(Modifier.height(2.dp))
                                    }
                                    Text(
                                        msg.text,
                                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                        color = if (fromSupport) InkMain else Color.White,
                                    )
                                    // Сигнал создателю о попытке подмены возраста (18+):
                                    // кнопка «Разблокировать 18+» (POST /api/admin/age-unblock).
                                    if (isOwner && !fromSupport && msg.text.contains("Попытка подмены возраста")) {
                                        val targetUsername = Regex("@([A-Za-z0-9_.]+)").find(msg.text)?.groupValues?.getOrNull(1) ?: ""
                                        val targetId = Regex("ID:\\s*([^)\\s]+)").find(msg.text)?.groupValues?.getOrNull(1) ?: ""
                                        var unblockBusy by remember(msg.id) { mutableStateOf(false) }
                                        Spacer(Modifier.height(8.dp))
                                        Button(
                                            onClick = {
                                                if (!unblockBusy) {
                                                    unblockBusy = true
                                                    scope.launch {
                                                        try {
                                                            val (resp, ok) = repository.adminAgeUnblock(targetId, targetUsername)
                                                            android.widget.Toast.makeText(
                                                                context,
                                                                if (ok) "Доступ 18+ разблокирован"
                                                                else Json.get(resp, "error").ifEmpty { "Не удалось разблокировать" },
                                                                android.widget.Toast.LENGTH_SHORT,
                                                            ).show()
                                                        } catch (_: Exception) {
                                                            android.widget.Toast.makeText(context, "Нет связи с сервером", android.widget.Toast.LENGTH_SHORT).show()
                                                        }
                                                        unblockBusy = false
                                                    }
                                                }
                                            },
                                            enabled = !unblockBusy,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = RoyalBlue),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        ) {
                                            Text(
                                                if (unblockBusy) "…" else "Разблокировать 18+",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Ссылка на сайт внизу
            androidx.compose.material3.HorizontalDivider(color = Hairline, thickness = 0.5.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(SUPPORT_SITE_URL)))
                        } catch (_: Exception) { }
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    SUPPORT_SITE_URL,
                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                    color = RoyalBlue,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }

    // Подтверждение удаления обращения (только создатель)
    if (isCreator && pendingDeleteKey.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { pendingDeleteKey = "" },
            containerColor = Paper,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Удалить обращение?", color = InkMain, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Обращение пользователя ${pendingDeleteName.ifBlank { pendingDeleteKey }} будет удалено из поддержки без возможности восстановления.",
                    color = InkSecondary,
                )
            },
            confirmButton = {
                TextButton(onClick = { deleteDialogNow(pendingDeleteKey) }) {
                    Text("Удалить", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteKey = "" }) {
                    Text("Отмена", color = InkSecondary)
                }
            },
        )
    }

    // Компактная шторка «Частые вопросы (FAQ)»
    if (faqOpen) {
        androidx.compose.material3.ModalBottomSheet(
            onDismissRequest = { faqOpen = false },
            containerColor = Paper,
        ) {
            Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text(
                            "Частые вопросы (FAQ)",
                            style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkMain,
                        )
                    }
                    items(FaqItems) { (q, a) ->
                        Column {
                            Text(
                                q,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = InkMain,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                a,
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                    item {
                        Button(
                            onClick = { faqOpen = false },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        ) {
                            Text("Понятно", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // Официальная форма заявки на галочку и вкладка модерации для создателя
    if (verifyFormOpen) {
        VerificationCenterSheet(
            repository = repository,
            isCreator = isCreator,
            onDismiss = { verifyFormOpen = false },
        )
    }
}

// ---------------------------------------------------------------------------
// Официальная форма «Заявка на галочку» + «Модерация галочек» (создатель)
// ---------------------------------------------------------------------------

private data class VerifyRequestItem(
    val id: Int,
    val userKey: String,
    val username: String,
    val displayName: String,
    val targetType: String,
    val targetName: String,
    val category: String,
    val link: String,
    val comment: String,
    val status: String,
    val statusLabel: String,
    val rejectReason: String,
    val targetVerified: Boolean = false,
)

private fun parseVerifyRequests(obj: org.json.JSONObject?): List<VerifyRequestItem> {
    val arr = obj?.optJSONArray("requests") ?: return emptyList()
    val out = mutableListOf<VerifyRequestItem>()
    for (i in 0 until arr.length()) {
        val o = arr.optJSONObject(i) ?: continue
        out.add(
            VerifyRequestItem(
                id = o.optInt("id", 0),
                userKey = o.optString("user_key", ""),
                username = o.optString("username", ""),
                displayName = o.optString("display_name", ""),
                targetType = o.optString("target_type", "profile"),
                targetName = o.optString("target_name", ""),
                category = o.optString("category", ""),
                link = o.optString("link", ""),
                comment = o.optString("comment", ""),
                status = o.optString("status", "pending"),
                statusLabel = o.optString("status_label", "На модерации"),
                rejectReason = o.optString("reject_reason", ""),
                targetVerified = o.optBoolean("target_verified", false),
            )
        )
    }
    return out
}

private val VerifyCategories = listOf(
    "Блогер и автор",
    "СМИ",
    "Бренд / компания",
    "Публичная личность",
    "Сообщество",
    "Другое",
)

@OptIn(ExperimentalLayoutApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
private fun VerificationCenterSheet(
    repository: NetworkRepository,
    isCreator: Boolean,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var tab by remember { mutableStateOf(0) } // 0 — моя заявка, 1 — модерация галочек (создатель)
    var loading by remember { mutableStateOf(true) }
    var myRequests by remember { mutableStateOf<List<VerifyRequestItem>>(emptyList()) }
    var verified by remember { mutableStateOf(false) }
    var loadedOnce by remember { mutableStateOf(false) }

    var targetType by remember { mutableStateOf("profile") }
    var category by remember { mutableStateOf("") }
    var link by remember { mutableStateOf("") }
    var targetName by remember { mutableStateOf("") }
    var comment by remember { mutableStateOf("") }
    var submitting by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf("") }
    var formMessage by remember { mutableStateOf("") }

    var modRequests by remember { mutableStateOf<List<VerifyRequestItem>>(emptyList()) }
    var modLoading by remember { mutableStateOf(false) }
    var modError by remember { mutableStateOf("") }
    var busyId by remember { mutableStateOf(0) }
    var rejectTarget by remember { mutableStateOf<VerifyRequestItem?>(null) }
    var rejectReason by remember { mutableStateOf("") }

    suspend fun reloadMy() {
        loading = true
        try {
            val resp = repository.myVerificationRequests()
            if (resp != null && resp.optBoolean("ok", false)) {
                val list = parseVerifyRequests(resp)
                myRequests = list
                verified = resp.optBoolean("verified", false) || resp.optBoolean("is_verified", false)
                val latest = list.firstOrNull()
                if (latest != null && !loadedOnce) {
                    targetType = latest.targetType.ifEmpty { "profile" }
                    if (category.isBlank()) category = latest.category
                    if (link.isBlank()) link = latest.link
                    if (targetName.isBlank()) targetName = latest.targetName
                    if (comment.isBlank()) comment = latest.comment
                    loadedOnce = true
                }
            } else {
                myRequests = emptyList()
            }
        } catch (_: Exception) {
            myRequests = emptyList()
        }
        loading = false
    }

    suspend fun reloadMod() {
        if (!isCreator) return
        modLoading = true
        modError = ""
        try {
            val resp = repository.adminVerificationList("all")
            if (resp != null && resp.optBoolean("ok", false)) {
                modRequests = parseVerifyRequests(resp)
            } else {
                modRequests = emptyList()
                modError = Json.get(resp, "error").ifEmpty { "Не удалось загрузить заявки" }
            }
        } catch (_: Exception) {
            modRequests = emptyList()
            modError = "Нет связи с сервером"
        }
        modLoading = false
    }

    LaunchedEffect(Unit) {
        reloadMy()
        if (isCreator) reloadMod()
    }
    LaunchedEffect(tab) {
        if (tab == 1 && isCreator) reloadMod()
    }

    fun approve(req: VerifyRequestItem) {
        if (busyId != 0) return
        busyId = req.id
        scope.launch {
            try {
                val (resp, ok) = repository.adminReviewVerification(req.id, true)
                if (ok) {
                    android.widget.Toast.makeText(context, "Галочка выдана ✓", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(
                        context,
                        Json.get(resp, "error").ifEmpty { "Не удалось одобрить заявку" },
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, "Нет связи с сервером", android.widget.Toast.LENGTH_SHORT).show()
            }
            busyId = 0
            reloadMod()
            reloadMy()
        }
    }

    fun reject(req: VerifyRequestItem, reason: String) {
        if (busyId != 0) return
        busyId = req.id
        scope.launch {
            try {
                val (resp, ok) = repository.adminReviewVerification(req.id, false, reason)
                if (ok) {
                    android.widget.Toast.makeText(context, "Заявка отклонена", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    android.widget.Toast.makeText(
                        context,
                        Json.get(resp, "error").ifEmpty { "Не удалось отклонить заявку" },
                        android.widget.Toast.LENGTH_LONG,
                    ).show()
                }
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, "Нет связи с сервером", android.widget.Toast.LENGTH_SHORT).show()
            }
            busyId = 0
            rejectTarget = null
            rejectReason = ""
            reloadMod()
            reloadMy()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Paper,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(RoyalBlue.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "Официальная галочка",
                        style = androidx.compose.material3.MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkMain,
                    )
                    Text(
                        "Заявка на верификацию профиля или канала",
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                }
                Surface(
                    color = SearchBg,
                    shape = CircleShape,
                    modifier = Modifier.clickable { onDismiss() },
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = InkSecondary,
                        modifier = Modifier.padding(8.dp).size(18.dp),
                    )
                }
            }

            if (isCreator) {
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val tabs = listOf("Моя заявка", "Модерация галочек")
                    tabs.forEachIndexed { index, label ->
                        val selected = tab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) RoyalBlue else SearchBg)
                                .clickable { tab = index }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else InkSecondary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            if (tab == 0 || !isCreator) {
                // ---------- Моя заявка: статус и официальная форма ----------
                val latest = myRequests.firstOrNull()
                if (verified) {
                    Surface(
                        color = Color(0xFF16A34A).copy(alpha = 0.10f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "Синяя галочка активна ✓",
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF16A34A),
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                "Ваш профиль официально подтверждён. Галочка отображается рядом с именем и в чатах.",
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                }
                if (latest != null) {
                    val status = latest.status
                    val statusColor = when (status) {
                        "approved" -> Color(0xFF16A34A)
                        "rejected" -> Color(0xFFDC2626)
                        else -> Color(0xFFF59E0B)
                    }
                    Surface(
                        color = statusColor.copy(alpha = 0.10f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                "Статус заявки: ${latest.statusLabel}",
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = statusColor,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Тип: ${if (latest.targetType == "channel") "Канал" else "Профиль"}" +
                                    (if (latest.targetName.isNotBlank()) " · ${latest.targetName}" else "") +
                                    (if (latest.category.isNotBlank()) " · ${latest.category}" else ""),
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                            if (latest.link.isNotBlank()) {
                                Text(
                                    latest.link,
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = RoyalBlue,
                                    maxLines = 2,
                                )
                            }
                            if (status == "rejected" && latest.rejectReason.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Причина: ${latest.rejectReason}",
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFDC2626),
                                )
                            }
                            if (status == "pending") {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    "Заявка уже в очереди модерации. Можно обновить данные и отправить повторно.",
                                    style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                    color = InkTertiary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                } else if (loading) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Загружаем статус заявки…", style = androidx.compose.material3.MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                    Spacer(Modifier.height(12.dp))
                }

                // Тип подтверждения
                Text(
                    "Что подтверждаем",
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    color = InkSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("profile" to "Профиль", "channel" to "Канал").forEach { (value, label) ->
                        val selected = targetType == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) RoyalBlue else SearchBg)
                                .clickable { targetType = value }
                                .padding(vertical = 11.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                color = if (selected) Color.White else InkSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            )
                        }
                    }
                }
                if (targetType == "channel") {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = targetName,
                        onValueChange = { targetName = it.take(100) },
                        label = { Text("Название канала") },
                        placeholder = { Text("например, «АльтСвязь · Новости»", color = InkTertiary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Категория",
                    style = androidx.compose.material3.MaterialTheme.typography.labelLarge,
                    color = InkSecondary,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VerifyCategories.forEach { cat ->
                        val selected = category == cat
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (selected) RoyalBlue else SearchBg)
                                .clickable { category = cat }
                                .padding(horizontal = 13.dp, vertical = 9.dp),
                        ) {
                            Text(
                                cat,
                                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                color = if (selected) Color.White else InkSecondary,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = link,
                    onValueChange = { link = it.take(400) },
                    label = { Text("Ссылка-подтверждение") },
                    placeholder = { Text("https://…", color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(500) },
                    label = { Text("Комментарий для модератора") },
                    placeholder = { Text("Необязательно: расскажите о себе или канале", color = InkTertiary) },
                    maxLines = 3,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        if (submitting) return@Button
                        formError = ""
                        formMessage = ""
                        if (category.isBlank()) {
                            formError = "Выберите категорию"
                            return@Button
                        }
                        if (link.isBlank()) {
                            formError = "Укажите ссылку-подтверждение"
                            return@Button
                        }
                        if (targetType == "channel" && targetName.isBlank()) {
                            formError = "Укажите название канала"
                            return@Button
                        }
                        submitting = true
                        scope.launch {
                            try {
                                val (resp, ok) = repository.applyVerification(
                                    targetType = targetType,
                                    category = category,
                                    link = link,
                                    targetName = if (targetType == "channel") targetName else "",
                                    comment = comment,
                                )
                                if (ok) {
                                    formMessage = "Заявка отправлена на модерацию"
                                    android.widget.Toast.makeText(context, "Заявка отправлена на модерацию", android.widget.Toast.LENGTH_SHORT).show()
                                    reloadMy()
                                } else {
                                    formError = Json.get(resp, "error").ifEmpty { "Не удалось отправить заявку" }
                                }
                            } catch (_: Exception) {
                                formError = "Нет связи с сервером"
                            }
                            submitting = false
                        }
                    },
                    enabled = !submitting,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    if (submitting) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Text("Отправить заявку на проверку", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
                if (formError.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(formError, color = Color(0xFFDC2626), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                }
                if (formMessage.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Text(formMessage, color = Color(0xFF16A34A), style = androidx.compose.material3.MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                }
            } else {
                // ---------- Модерация галочек (создатель) ----------
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Заявки на галочку",
                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = InkMain,
                        modifier = Modifier.weight(1f),
                    )
                    val pendingCount = modRequests.count { it.status == "pending" }
                    Text(
                        "На модерации: $pendingCount",
                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                        color = if (pendingCount > 0) Color(0xFFF59E0B) else InkTertiary,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(10.dp))
                if (modLoading && modRequests.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = RoyalBlue, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    }
                } else if (modError.isNotBlank() && modRequests.isEmpty()) {
                    Text(modError, color = Color(0xFFDC2626), style = androidx.compose.material3.MaterialTheme.typography.bodySmall)
                } else if (modRequests.isEmpty()) {
                    Text(
                        "Заявок на галочку пока нет",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    modRequests.forEach { req ->
                        val statusColor = when (req.status) {
                            "approved" -> Color(0xFF16A34A)
                            "rejected" -> Color(0xFFDC2626)
                            else -> Color(0xFFF59E0B)
                        }
                        Surface(
                            color = SearchBg,
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        req.displayName.ifBlank { req.username.ifBlank { req.userKey } },
                                        style = androidx.compose.material3.MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkMain,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .background(statusColor.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                                            .padding(horizontal = 8.dp, vertical = 3.dp),
                                    ) {
                                        Text(
                                            req.statusLabel,
                                            style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (req.username.isNotBlank()) {
                                    Text(
                                        "@${req.username}",
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                    )
                                }
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    "Тип: ${if (req.targetType == "channel") "Канал" else "Профиль"}" +
                                        (if (req.targetName.isNotBlank()) " · ${req.targetName}" else ""),
                                    style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                    color = InkMain,
                                )
                                if (req.category.isNotBlank()) {
                                    Text(
                                        "Категория: ${req.category}",
                                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                        color = InkMain,
                                    )
                                }
                                if (req.link.isNotBlank()) {
                                    Text(
                                        req.link,
                                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                        color = RoyalBlue,
                                        maxLines = 2,
                                    )
                                }
                                if (req.comment.isNotBlank()) {
                                    Spacer(Modifier.height(3.dp))
                                    Text(
                                        req.comment,
                                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                    )
                                }
                                if (req.status == "rejected" && req.rejectReason.isNotBlank()) {
                                    Text(
                                        "Причина отказа: ${req.rejectReason}",
                                        style = androidx.compose.material3.MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFDC2626),
                                    )
                                }
                                Spacer(Modifier.height(10.dp))
                                Button(
                                    onClick = { approve(req) },
                                    enabled = busyId == 0 || busyId == req.id,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A)),
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                ) {
                                    if (busyId == req.id) {
                                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                    } else {
                                        Text(
                                            "✓ Одобрить и выдать галочку",
                                            color = Color.White,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                        )
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        if (busyId == 0) {
                                            rejectTarget = req
                                            rejectReason = ""
                                        }
                                    },
                                    enabled = busyId == 0,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFFDC2626).copy(alpha = 0.12f),
                                    ),
                                    modifier = Modifier.fillMaxWidth().height(44.dp),
                                ) {
                                    Text(
                                        "✕ Отклонить",
                                        color = Color(0xFFDC2626),
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Причина отклонения заявки
    val rt = rejectTarget
    if (rt != null) {
        AlertDialog(
            onDismissRequest = { if (busyId == 0) { rejectTarget = null; rejectReason = "" } },
            containerColor = Paper,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Отклонить заявку?", color = InkMain, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(
                        "Заявитель: ${rt.displayName.ifBlank { rt.username.ifBlank { rt.userKey } }}. Укажите причину отказа — она отобразится в статусе заявки.",
                        style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it.take(300) },
                        placeholder = { Text("Например: недостаточно данных для подтверждения", color = InkTertiary) },
                        maxLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val reason = rejectReason.trim().ifEmpty { "Не соответствует критериям верификации" }
                        rejectTarget = null
                        reject(rt, reason)
                    },
                    enabled = busyId == 0,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                ) {
                    Text("Отклонить", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { if (busyId == 0) { rejectTarget = null; rejectReason = "" } }) {
                    Text("Отмена", color = InkSecondary)
                }
            },
        )
    }
}
