package ru.neurorodion.altsvyaz.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.neurorodion.altsvyaz.DeviceUtils
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.decodeBase64Image
import ru.neurorodion.altsvyaz.ui.components.loadImageFromUri
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg
import ru.neurorodion.altsvyaz.ui.theme.paletteFor
import java.io.ByteArrayOutputStream
import java.io.File

private val MoodOptions = listOf(
    "🎧 На волне",
    "☕ Перерыв",
    "🚗 В пути",
    "🎮 В игре",
    "💼 Занят",
    "🌙 Отдыхаю",
)

private val InterestOptions = listOf(
    "Музыка", "Кино", "Спорт", "Игры", "Путешествия", "IT и ИИ", "Авто", "Кофе",
)

// Фирменные королевские синие акценты (#1A6DFF → #0D55D8) — как на иконке приложения.
private const val AccentStart = 0xFF1A6DFF
private const val AccentEnd = 0xFF0D55D8

// Глубокая многослойная шапка профиля: тёмно-синий → королевский синий.
private val HeaderGradient = listOf(
    Color(0xFF06183F),
    Color(0xFF0B3DA8),
    Color(0xFF1A6DFF),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyProfileScreen(
    session: Session,
    repository: NetworkRepository,
    onClose: () -> Unit,
    onAddStory: () -> Unit,
    onOpenEditProfile: () -> Unit = {},
    refreshKey: Int = 0,
    onOpenSecurity: () -> Unit = {},
) {
    val context = LocalContext.current
    val palette = paletteFor(AltThemeState.mode)
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("Публикации", "Архив публикаций")

    // ---------- История (сторис) ----------
    var addStoryOpen by remember { mutableStateOf(false) }
    var newStoryB64 by remember { mutableStateOf("") }
    var newStoryCaption by remember { mutableStateOf("") }
    var publishStoryBusy by remember { mutableStateOf(false) }

    // ---------- Флагманский профиль: настроение, «О себе», интересы ----------
    var moodStatus by remember { mutableStateOf("") }
    var bioText by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf<String>()) }
    var detailsSaving by remember { mutableStateOf(false) }
    var qrOpen by remember { mutableStateOf(false) }
    var usernameCopied by remember { mutableStateOf(false) }

    val inviteLink = "https://neurorodion.github.io/altsvyaz/?ref=${session.username}"

    LaunchedEffect(Unit) {
        try { repository.presencePing() } catch (_: Exception) { }
    }

    // Загружаем сохранённые детали профиля (статус, «О себе», интересы)
    LaunchedEffect(refreshKey) {
        try {
            val p = repository.userProfile()
            if (p != null && p.optBoolean("ok", false)) {
                val ms = Json.get(p, "mood_status")
                moodStatus = ms
                val b = Json.get(p, "bio")
                bioText = b
                val arr = p.optJSONArray("interests")
                if (arr != null) {
                    val loaded = mutableSetOf<String>()
                    for (i in 0 until arr.length()) {
                        val t = arr.optString(i, "").trim()
                        if (t.isNotEmpty()) loaded.add(t)
                    }
                    selectedInterests = loaded
                }
            }
        } catch (_: Exception) { }
        if (moodStatus.isEmpty() && session.statusText.isNotBlank()) {
            moodStatus = session.statusText
        }
    }

    fun persistDetails(
        newMood: String = moodStatus,
        newBio: String = bioText,
        newInterests: Set<String> = selectedInterests,
        toast: String = "",
    ) {
        detailsSaving = true
        scope.launch {
            try {
                val (resp, ok) = repository.saveProfileDetails(
                    moodStatus = newMood,
                    bio = newBio,
                    interests = newInterests.toList(),
                )
                if (ok) {
                    session.statusText = newMood
                    if (toast.isNotEmpty()) {
                        android.widget.Toast.makeText(context, toast, android.widget.Toast.LENGTH_SHORT).show()
                    }
                } else {
                    val err = Json.get(resp, "error").ifEmpty { "Не удалось сохранить профиль" }
                    android.widget.Toast.makeText(context, err, android.widget.Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, "Нет связи с сервером", android.widget.Toast.LENGTH_SHORT).show()
            }
            detailsSaving = false
        }
    }

    fun loadLocalAvatar(): android.graphics.Bitmap? = try {
        val path = session.avatarPath.ifEmpty { "avatar_${session.username.ifEmpty { "default" }}.jpg" }
        val f = File(context.filesDir, path)
        if (f.exists() && f.length() > 0) BitmapFactory.decodeFile(f.absolutePath) else null
    } catch (_: Exception) { null }

    // Сразу показываем локальное фото — без мигания при открытии профиля.
    var avatarBitmap by remember { mutableStateOf(loadLocalAvatar()) }

    // Смена фото профиля через камеру/галерею
    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) {
                        loadImageFromUri(context, uri)?.let { bmp ->
                            val maxDim = 512
                            val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat())
                            val resized = if (scale < 1f) {
                                android.graphics.Bitmap.createScaledBitmap(
                                    bmp,
                                    (bmp.width * scale).toInt(),
                                    (bmp.height * scale).toInt(),
                                    true,
                                )
                            } else bmp
                            val out = ByteArrayOutputStream()
                            resized.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
                            val bytes = out.toByteArray()
                            val path = session.saveAvatarBytesFor(session.username, bytes)
                            if (path.isNotEmpty()) {
                                session.avatarPath = path
                                session.updateAccountAvatar(session.username, path)
                            }
                            val enc = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
                            session.avatarB64 = enc
                            resized to enc
                        }
                    }
                    if (result != null) {
                        avatarBitmap = result.first
                        val (_, ok) = repository.uploadAvatar(result.second)
                        android.widget.Toast.makeText(
                            context,
                            if (ok) "Фото профиля обновлено" else "Фото сохранено локально",
                            android.widget.Toast.LENGTH_SHORT,
                        ).show()
                    } else {
                        android.widget.Toast.makeText(context, "Не удалось загрузить фото", android.widget.Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    android.widget.Toast.makeText(context, "Не удалось загрузить фото", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val storyPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri: android.net.Uri? ->
        if (uri != null) {
            scope.launch {
                try {
                    val b64 = withContext(Dispatchers.IO) {
                        loadImageFromUri(context, uri)?.let { bmp ->
                            val maxDim = 720
                            val scale = minOf(1f, maxDim.toFloat() / maxOf(bmp.width, bmp.height).toFloat())
                            val resized = if (scale < 1f) {
                                android.graphics.Bitmap.createScaledBitmap(
                                    bmp,
                                    (bmp.width * scale).toInt(),
                                    (bmp.height * scale).toInt(),
                                    true,
                                )
                            } else bmp
                            val out = ByteArrayOutputStream()
                            resized.compress(android.graphics.Bitmap.CompressFormat.JPEG, 82, out)
                            android.util.Base64.encodeToString(out.toByteArray(), android.util.Base64.NO_WRAP)
                        }
                    }
                    if (b64 != null && b64.isNotEmpty()) {
                        newStoryB64 = b64
                        newStoryCaption = ""
                        addStoryOpen = true
                    } else {
                        android.widget.Toast.makeText(context, "Не удалось загрузить фото", android.widget.Toast.LENGTH_SHORT).show()
                    }
                } catch (_: Exception) {
                    android.widget.Toast.makeText(context, "Не удалось загрузить фото", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    fun launchStoryPicker() {
        storyPicker.launch(
            PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/*"))
                .build(),
        )
    }

    fun publishStory() {
        if (publishStoryBusy) return
        publishStoryBusy = true
        scope.launch {
            try {
                val (resp, ok) = repository.postStory(newStoryB64, newStoryCaption.trim())
                if (ok) {
                    addStoryOpen = false
                    newStoryB64 = ""
                    newStoryCaption = ""
                    onAddStory()
                    android.widget.Toast.makeText(context, "История опубликована на 24 часа", android.widget.Toast.LENGTH_SHORT).show()
                } else {
                    val err = resp?.optString("error", "")?.trim() ?: ""
                    android.widget.Toast.makeText(context, err.ifBlank { "Не удалось опубликовать историю" }, android.widget.Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                android.widget.Toast.makeText(context, "Не удалось опубликовать историю", android.widget.Toast.LENGTH_SHORT).show()
            }
            publishStoryBusy = false
        }
    }

    fun shareLink() {
        try {
            val send = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, "Напиши мне в АльтСвязь: $inviteLink (@${session.username})")
            }
            context.startActivity(Intent.createChooser(send, "Поделиться профилем"))
        } catch (_: Exception) {
            clipboard.setText(AnnotatedString(inviteLink))
            android.widget.Toast.makeText(context, "Ссылка скопирована", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    // Автоматическая проверка личности (синяя галочка)
    var verified by remember { mutableStateOf(session.isVerified || DeviceUtils.isCreator(session.username, session.displayName)) }
    var verifyCode by remember { mutableStateOf(session.verifyCode) }
    var officialUrl by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    var verifyMessage by remember { mutableStateOf("") }
    var verifyError by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            val st = repository.verificationStatus()
            if (st.optBoolean("ok", false)) {
                val v = st.optBoolean("verified", false) || st.optBoolean("is_verified", false)
                if (v) {
                    verified = true
                    session.isVerified = true
                }
                val code = Json.get(st, "verify_code")
                if (code.isNotEmpty()) {
                    verifyCode = code
                    session.verifyCode = code
                }
                session.needsAutoVerify = st.optBoolean("needs_auto_verify", false)
            }
        } catch (_: Exception) { }
    }

    LaunchedEffect(refreshKey, session.username, session.displayName) {
        // Подтягиваем актуальный профиль/аватар с сервера (GET /api/me).
        try { repository.syncMe() } catch (_: Exception) { }
        try {
            val path = session.avatarPath.ifEmpty { "avatar_${session.username.ifEmpty { "default" }}.jpg" }
            val f = File(context.filesDir, path)
            if (f.exists() && f.length() > 0) {
                avatarBitmap = BitmapFactory.decodeFile(f.absolutePath)
            }
        } catch (_: Exception) { }
    }

    val displayName = session.displayName.ifEmpty { session.username }

    Scaffold(
        containerColor = Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // ===== Глубокая многослойная шапка: тёмно-фиолетовый / индиго градиент =====
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
                    .background(
                        Brush.linearGradient(
                            colors = HeaderGradient,
                            start = Offset(0f, 0f),
                            end = Offset(1080f, 880f),
                        )
                    )
                    .statusBarsPadding()
                    .padding(bottom = 24.dp),
            ) {
                // Слой 1: мягкое голубое свечение справа сверху
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(260.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF60A5FA).copy(alpha = 0.34f), Color.Transparent),
                                radius = 520f,
                            )
                        ),
                )
                // Слой 2: синее свечение слева снизу
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .size(220.dp)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color(0xFF3B82F6).copy(alpha = 0.32f), Color.Transparent),
                                radius = 440f,
                            )
                        ),
                )
                // Слой 3: нижняя тень для объёма
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color(0xFF03102B).copy(alpha = 0.55f))
                            )
                        ),
                )
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Верхняя панель
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 8.dp, top = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onClose) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Назад",
                                tint = Color.White,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                        Text(
                            "Мой профиль",
                            style = AltType.ScreenTitle,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = onOpenEditProfile) {
                            Icon(
                                Icons.Rounded.Edit,
                                contentDescription = "Редактировать профиль",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Большая круглая аватарка 104.dp с белым ободком и кнопкой камеры 📷
                        Box(contentAlignment = Alignment.Center) {
                            AvatarCircle(
                                seed = displayName,
                                size = 104,
                                bitmap = avatarBitmap,
                                modifier = Modifier
                                    .size(104.dp)
                                    .shadow(14.dp, CircleShape, clip = false)
                                    .border(3.5.dp, Color.White, CircleShape),
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .align(Alignment.BottomEnd)
                                    .clip(CircleShape)
                                    .background(Color.White)
                                    .border(2.dp, Color(AccentEnd), CircleShape)
                                    .clickable {
                                        avatarPicker.launch(
                                            PickVisualMediaRequest.Builder()
                                                .setMediaType(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/*"))
                                                .build(),
                                        )
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("📷", fontSize = 15.sp)
                            }
                        }
                        Spacer(Modifier.height(12.dp))

                        // Имя + синяя галочка верификации
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                displayName,
                                style = AltType.SectionTitle.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false),
                            )
                            if (verified) {
                                Spacer(Modifier.width(7.dp))
                                VerifiedBadge(
                                    size = 19.dp,
                                    tint = Color(AccentStart),
                                    onLightChip = true,
                                )
                            }
                        }
                        Spacer(Modifier.height(5.dp))

                        // Копируемый @username
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color.White.copy(alpha = 0.18f))
                                .clickable {
                                    clipboard.setText(AnnotatedString("@${session.username}"))
                                    usernameCopied = true
                                    android.widget.Toast.makeText(
                                        context,
                                        "@${session.username} скопирован",
                                        android.widget.Toast.LENGTH_SHORT,
                                    ).show()
                                }
                                .padding(horizontal = 13.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "@${session.username}",
                                style = AltType.Caption,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(
                                if (usernameCopied) Icons.Rounded.Verified else Icons.Rounded.ContentCopy,
                                contentDescription = "Копировать @username",
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(14.dp),
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Заметная капсула-бейдж «🛡️ Защита АльтСвязь: Включена» с зелёным
                        // пульсирующим индикатором активности; по нажатию — переход в настройки защиты.
                        val pulse by rememberInfiniteTransition(label = "shield-pulse").animateFloat(
                            initialValue = 0.45f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(900),
                                repeatMode = RepeatMode.Reverse,
                            ),
                            label = "shield-dot-alpha",
                        )
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(999.dp),
                            shadowElevation = 6.dp,
                            border = BorderStroke(1.5.dp, Color(0xFF22C55E).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .clickable { onOpenSecurity() },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 13.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .background(Color(0xFF22C55E).copy(alpha = pulse), CircleShape),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "🛡️ Защита АльтСвязь: Включена",
                                    style = AltType.Caption.copy(fontWeight = FontWeight.Bold),
                                    color = Color(0xFF0B3B8C),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    Icons.Rounded.ChevronRight,
                                    contentDescription = "Открыть настройки защиты",
                                    tint = Color(0xFF1A6DFF),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Две ровные кнопки в ряд: «QR-визитка» и «Поделиться»
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = { qrOpen = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.20f)),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).height(44.dp),
                            ) {
                                Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "QR-визитка",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                            Button(
                                onClick = { shareLink() },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.20f)),
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.weight(1f).height(44.dp),
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Поделиться",
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // ===== 1. «Живой статус» =====
            Surface(
                color = Paper,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Живой статус",
                            style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                            color = InkMain,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            if (detailsSaving) "Сохраняем…" else "Сохраняется сразу",
                            style = AltType.Meta,
                            color = InkTertiary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MoodOptions.forEach { option ->
                            val active = moodStatus == option
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) RoyalBlue else SearchBg)
                                    .border(1.dp, if (active) RoyalBlue else Color.Transparent, RoundedCornerShape(999.dp))
                                    .clickable {
                                        if (!detailsSaving) {
                                            val next = if (active) "" else option
                                            moodStatus = next
                                            persistDetails(newMood = next)
                                        }
                                    }
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    option,
                                    style = AltType.Caption.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (active) Color.White else InkSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // ===== 2. «О себе» =====
            Surface(
                color = Paper,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "О себе",
                        style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = InkMain,
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = bioText,
                        onValueChange = { if (it.length <= 400) bioText = it },
                        placeholder = { Text("Расскажите о себе…", style = AltType.Body, color = InkTertiary) },
                        textStyle = AltType.Body,
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = SearchBg,
                            unfocusedContainerColor = SearchBg,
                            focusedTextColor = InkMain,
                            unfocusedTextColor = InkMain,
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            cursorColor = RoyalBlue,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${bioText.length}/400",
                            style = AltType.Meta,
                            color = InkTertiary,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                if (!detailsSaving) {
                                    persistDetails(newBio = bioText, toast = "Описание сохранено")
                                }
                            },
                            enabled = !detailsSaving,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
                            modifier = Modifier.height(42.dp),
                        ) {
                            if (detailsSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp),
                                )
                            } else {
                                Text(
                                    "Сохранить",
                                    color = Color.White,
                                    style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // ===== 3. «Интересы»: многострочная сетка тегов FlowRow (без обрезки) =====
            val allInterestOptions = remember(selectedInterests) {
                (InterestOptions + selectedInterests.filter { it !in InterestOptions }).distinct()
            }
            Surface(
                color = Paper,
                shape = RoundedCornerShape(20.dp),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Интересы",
                            style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                            color = InkMain,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "Выбрано: ${selectedInterests.size}",
                            style = AltType.Meta,
                            color = InkTertiary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        allInterestOptions.forEach { tag ->
                            val active = tag in selectedInterests
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) RoyalBlue else SearchBg)
                                    .border(1.dp, if (active) RoyalBlue else Color.Transparent, RoundedCornerShape(999.dp))
                                    .clickable {
                                        val next = if (active) selectedInterests - tag else selectedInterests + tag
                                        selectedInterests = next
                                        persistDetails(newInterests = next)
                                    }
                                    .padding(horizontal = 13.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (active) "✓ $tag" else tag,
                                    style = AltType.Caption.copy(
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                    color = if (active) Color.White else InkSecondary,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }
            }

            // ===== 4. Кнопка «📸 Добавить историю на 24 часа» =====
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Brush.horizontalGradient(listOf(Color(AccentStart), Color(AccentEnd))))
                    .clickable { launchStoryPicker() },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "📸 Добавить историю на 24 часа",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    softWrap = false,
                )
            }

            // ===== Карточка автоматической проверки (пока нет галочки) =====
            if (!verified) {
                Surface(
                    color = Paper,
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .background(RoyalBlue.copy(alpha = 0.10f), RoundedCornerShape(8.dp)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Rounded.Verified, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.size(10.dp))
                            Text(
                                "Получить синюю галочку",
                                style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                                color = InkMain,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Автоматическая проверка подлинности — без модератора. " +
                                "Разместите код в описании официальной страницы или канала и нажмите «Проверить автоматически».",
                            style = AltType.Caption,
                            color = InkSecondary,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "1. Ваш персональный код (скопируйте):",
                            style = AltType.Caption,
                            color = InkSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(6.dp))
                        Surface(
                            color = RoyalBlue.copy(alpha = 0.08f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    verifyCode.ifEmpty { "ALTSVYAZ-••••" },
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(onClick = {
                                    if (verifyCode.isNotEmpty()) {
                                        clipboard.setText(AnnotatedString(verifyCode))
                                        copied = true
                                    }
                                }) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Копировать код",
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        if (copied) {
                            Spacer(Modifier.height(4.dp))
                            Text("Код скопирован — вставьте его в описание страницы", color = OnlineGreen, style = AltType.Meta)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "2. На странице также должны быть ваше имя или @${session.username}.",
                            style = AltType.Caption,
                            color = InkSecondary,
                            fontWeight = FontWeight.Medium,
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = officialUrl,
                            onValueChange = { officialUrl = it },
                            placeholder = { Text("Ссылка на официальную страницу / канал", color = InkTertiary, style = AltType.Caption) },
                            textStyle = AltType.Body,
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = SearchBg,
                                unfocusedContainerColor = SearchBg,
                                focusedTextColor = InkMain,
                                unfocusedTextColor = InkMain,
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                cursorColor = RoyalBlue,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                val url = officialUrl.trim()
                                if (url.isEmpty()) {
                                    verifyMessage = "Вставьте ссылку на официальную страницу или канал"
                                    verifyError = true
                                    return@Button
                                }
                                checking = true
                                verifyMessage = ""
                                scope.launch {
                                    val (obj, _) = repository.autoCheckVerification(url)
                                    checking = false
                                    val okVerified = obj?.optBoolean("verified", false) == true ||
                                        obj?.optBoolean("is_verified", false) == true
                                    if (okVerified) {
                                        verified = true
                                        session.isVerified = true
                                        verifyMessage = "Личность подтверждена — синяя галочка активирована!"
                                        verifyError = false
                                    } else {
                                        verifyMessage = Json.get(obj, "error")
                                            .ifEmpty { Json.get(obj, "message") }
                                            .ifEmpty { "Не удалось подтвердить. Попробуйте ещё раз." }
                                        verifyError = true
                                    }
                                }
                            },
                            enabled = !checking,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        ) {
                            if (checking) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                            } else {
                                Text("Проверить автоматически", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            }
                        }
                        if (verifyMessage.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Text(
                                verifyMessage,
                                color = if (verifyError) Color(0xFFDC2626) else OnlineGreen,
                                style = AltType.Caption,
                            )
                        }
                    }
                }
            }

            // ===== Табы-капсулы =====
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                tabs.forEachIndexed { index, label ->
                    val active = selectedTab == index
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                            .clip(RoundedCornerShape(19.dp))
                            .background(if (active) RoyalBlue.copy(alpha = 0.12f) else Paper)
                            .clickable { selectedTab = index },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            label,
                            style = AltType.Caption.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (active) RoyalBlue else InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // ===== Контент табов =====
            Surface(
                color = Paper,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
            ) {
                Column(
                    modifier = Modifier.padding(28.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(RoyalBlue.copy(alpha = 0.10f), RoundedCornerShape(12.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        if (selectedTab == 0) "Пока нет публикаций" else "Архив публикаций пуст",
                        style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = InkMain,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (selectedTab == 0) "Ваши истории и посты появятся здесь." else "Старые публикации будут здесь после истечения 24 часов.",
                        style = AltType.Caption,
                        color = InkSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            }
            Spacer(Modifier.height(20.dp).navigationBarsPadding())
        }
    }

    // ===== Диалог «QR-визитка» =====
    if (qrOpen) {
        Dialog(onDismissRequest = { qrOpen = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Paper) {
                Column(modifier = Modifier.padding(22.dp).fillMaxWidth()) {
                    Text("QR-визитка", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(200.dp)
                            .background(SearchBg, RoundedCornerShape(18.dp))
                            .border(1.dp, RoyalBlue.copy(alpha = 0.25f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "QR-код профиля", tint = palette.accent, modifier = Modifier.size(150.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "@${session.username}",
                        style = AltType.SectionTitle,
                        color = InkMain,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        inviteLink,
                        style = AltType.Caption,
                        color = InkSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                clipboard.setText(AnnotatedString(inviteLink))
                                android.widget.Toast.makeText(context, "Ссылка скопирована", android.widget.Toast.LENGTH_SHORT).show()
                                qrOpen = false
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.weight(1.2f),
                        ) {
                            Text("Скопировать", color = Color.White, fontWeight = FontWeight.SemiBold, style = AltType.Caption, maxLines = 1)
                        }
                        TextButton(onClick = { qrOpen = false }, modifier = Modifier.weight(0.8f)) {
                            Text("Закрыть", color = InkSecondary, fontWeight = FontWeight.SemiBold, style = AltType.Caption, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    // Диалог «Моя история»: фото + подпись + публикация (24ч)
    if (addStoryOpen) {
        val preview = remember(newStoryB64) { decodeBase64Image(newStoryB64) }
        Dialog(onDismissRequest = { if (!publishStoryBusy) { addStoryOpen = false; newStoryB64 = "" } }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Paper, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                    Text(
                        "Новая история",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkMain,
                    )
                    Spacer(Modifier.height(12.dp))
                    if (preview != null) {
                        Image(
                            bitmap = preview.asImageBitmap(),
                            contentDescription = "Превью истории",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(240.dp)
                                .background(Color.White, RoundedCornerShape(16.dp)),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newStoryCaption,
                        onValueChange = { if (it.length <= 280) newStoryCaption = it },
                        placeholder = { Text("Подпись к истории…", color = InkTertiary) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color(0xFFFFFFFF),
                            unfocusedContainerColor = Color(0xFFFFFFFF),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(
                            onClick = {
                                if (!publishStoryBusy) {
                                    addStoryOpen = false
                                    newStoryB64 = ""
                                }
                            },
                        ) {
                            Text("Отмена", color = InkSecondary)
                        }
                        Spacer(Modifier.size(8.dp))
                        Button(
                            onClick = { publishStory() },
                            enabled = !publishStoryBusy && newStoryB64.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            if (publishStoryBusy) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                )
                            } else {
                                Text("Опубликовать историю", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
