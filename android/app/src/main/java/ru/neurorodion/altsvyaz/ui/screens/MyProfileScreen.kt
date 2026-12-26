package ru.neurorodion.altsvyaz.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.neurorodion.altsvyaz.DeviceUtils
import ru.neurorodion.altsvyaz.data.CryptoE2EE
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.data.Story
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import ru.neurorodion.altsvyaz.ui.components.QrCameraScanner
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.loadImageFromUri
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg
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
    "Книги", "Фото", "Дизайн", "Наука", "Отдых", "Семья",
)

/**
 * «Мой профиль» — строгий взрослый минимализм (iOS 18 / Telegram):
 *  • чистая шапка: аватар 92.dp, имя + синяя галочка, строка «@username • ID: …»;
 *  • два белых блока (RoundedCornerShape(16.dp)) со строками-пунктами
 *    и тонкими разделителями 0.5.dp.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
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
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()

    // ---------- Профиль: «О себе», живой статус, интересы ----------
    var bioText by remember { mutableStateOf("") }
    var moodStatus by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf<String>()) }
    var verified by remember { mutableStateOf(session.isVerified) }
    var detailsSaving by remember { mutableStateOf(false) }

    // ---------- Диалоги и шторки ----------
    var bioDialogOpen by remember { mutableStateOf(false) }
    var bioDraft by remember { mutableStateOf("") }
    var moodDialogOpen by remember { mutableStateOf(false) }
    var interestsSheetOpen by remember { mutableStateOf(false) }
    var interestsDraft by remember { mutableStateOf(setOf<String>()) }
    var qrDialogOpen by remember { mutableStateOf(false) }
    var scanDialogOpen by remember { mutableStateOf(false) }
    var scanResult by remember { mutableStateOf("") }
    var securityDialogOpen by remember { mutableStateOf(false) }
    var postsDialogOpen by remember { mutableStateOf(false) }
    var archiveDialogOpen by remember { mutableStateOf(false) }
    var publications by remember { mutableStateOf<List<Story>>(emptyList()) }
    var publicationsLoading by remember { mutableStateOf(false) }

    val displayName = session.displayName.ifEmpty { session.username }
    val isCreator = session.isCreator || DeviceUtils.isCreator(session.username, session.displayName)
    val inviteLink = "https://neurorodion.github.io/altsvyaz/?ref=${session.username}"
    val qrPayload = "altsvyaz://profile?username=${session.username}"

    fun loadLocalAvatar(): android.graphics.Bitmap? = try {
        val path = session.avatarPath.ifEmpty { "avatar_${session.username.ifEmpty { "default" }}.jpg" }
        val f = File(context.filesDir, path)
        if (f.exists() && f.length() > 0) BitmapFactory.decodeFile(f.absolutePath) else null
    } catch (_: Exception) { null }

    var avatarBitmap by remember { mutableStateOf(loadLocalAvatar()) }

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
                                    bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true,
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
                        repository.uploadAvatar(result.second)
                    }
                } catch (_: Exception) { }
            }
        }
    }

    LaunchedEffect(Unit) {
        try { repository.presencePing() } catch (_: Exception) { }
    }

    // Загружаем сохранённые детали профиля (статус, «О себе», интересы) и актуальный профиль.
    LaunchedEffect(refreshKey) {
        try { repository.syncMe() } catch (_: Exception) { }
        avatarBitmap = loadLocalAvatar()
        try {
            val p = repository.userProfile()
            if (p != null && p.optBoolean("ok", false)) {
                moodStatus = Json.get(p, "mood_status")
                bioText = Json.get(p, "bio")
                val arr = p.optJSONArray("interests")
                if (arr != null) {
                    val loaded = mutableSetOf<String>()
                    for (i in 0 until arr.length()) {
                        val t = arr.optString(i, "").trim()
                        if (t.isNotEmpty()) loaded.add(t)
                    }
                    selectedInterests = loaded
                }
                val v = p.optBoolean("is_verified", false) || p.optBoolean("verified", false)
                if (v) {
                    verified = true
                    session.isVerified = true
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
        if (detailsSaving) return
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
            // ===== Верхняя панель =====
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 8.dp, top = 4.dp),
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
                Text(
                    "Мой профиль",
                    style = AltType.ScreenTitle,
                    color = InkMain,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onOpenEditProfile) {
                    Icon(
                        Icons.Rounded.Edit,
                        contentDescription = "Редактировать профиль",
                        tint = InkSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            // ===== Чистая шапка профиля =====
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AvatarCircle(
                        seed = displayName,
                        size = 92,
                        bitmap = avatarBitmap,
                        modifier = Modifier
                            .size(92.dp)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest.Builder()
                                        .setMediaType(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/*"))
                                        .build(),
                                )
                            },
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        displayName,
                        style = MaterialTheme.typography.titleLarge,
                        color = InkMain,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (verified || isCreator) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge(size = 20.dp, tint = RoyalBlue)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clickable {
                            clipboard.setText(AnnotatedString("@${session.username}"))
                            android.widget.Toast.makeText(context, "Имя пользователя скопировано", android.widget.Toast.LENGTH_SHORT).show()
                        }
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        "@${session.username} • ID: ${session.userKey.take(8).uppercase()}",
                        style = AltType.Caption,
                        color = InkSecondary,
                        maxLines = 1,
                    )
                }
            }

            // ===== Блок 1: О себе · Живой статус · Интересы · Шифрование =====
            ProfileBlock(modifier = Modifier.padding(horizontal = 16.dp)) {
                ProfileRow(
                    title = "О себе",
                    subtitle = bioText.ifEmpty { "Добавить" },
                    onClick = {
                        bioDraft = bioText
                        bioDialogOpen = true
                    },
                )
                ProfileDivider()
                ProfileRow(
                    title = "Живой статус",
                    subtitle = moodStatus.ifEmpty { "Не выбран" },
                    onClick = { moodDialogOpen = true },
                )
                ProfileDivider()
                ProfileRow(
                    title = "Интересы",
                    subtitle = if (selectedInterests.isEmpty()) "Не выбраны" else selectedInterests.joinToString(", "),
                    onClick = {
                        interestsDraft = selectedInterests
                        interestsSheetOpen = true
                    },
                )
                ProfileDivider()
                ProfileRow(
                    title = "Шифрование и безопасность",
                    subtitle = "E2EE · отпечаток ключа устройства",
                    onClick = { securityDialogOpen = true },
                )
            }

            Spacer(Modifier.height(14.dp))

            // ===== Блок 2: QR-код профиля · Мои публикации · Архив чатов =====
            ProfileBlock(modifier = Modifier.padding(horizontal = 16.dp)) {
                ProfileRow(
                    title = "QR-код профиля",
                    subtitle = "@${session.username}",
                    onClick = { qrDialogOpen = true },
                )
                ProfileDivider()
                ProfileRow(
                    title = "Мои публикации",
                    subtitle = if (publications.isEmpty()) "Пока нет публикаций" else "${publications.size}",
                    onClick = {
                        postsDialogOpen = true
                        publicationsLoading = true
                        scope.launch {
                            try {
                                publications = repository.stories().filter { it.mine }
                            } catch (_: Exception) { }
                            publicationsLoading = false
                        }
                    },
                )
                ProfileDivider()
                ProfileRow(
                    title = "Архив чатов",
                    subtitle = "Архивированные диалоги",
                    onClick = { archiveDialogOpen = true },
                )
            }

            Spacer(Modifier.height(28.dp))
        }
    }

    // ===== Диалог «О себе» =====
    if (bioDialogOpen) {
        AlertDialog(
            onDismissRequest = { bioDialogOpen = false },
            containerColor = Paper,
            title = { Text("О себе", color = InkMain, fontWeight = FontWeight.SemiBold) },
            text = {
                OutlinedTextField(
                    value = bioDraft,
                    onValueChange = { bioDraft = it.take(120) },
                    placeholder = { Text("Расскажите о себе…", color = InkTertiary) },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    bioText = bioDraft.trim()
                    bioDialogOpen = false
                    persistDetails(newBio = bioText, toast = "Сохранено")
                }) { Text("Сохранить", color = RoyalBlue, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { bioDialogOpen = false }) { Text("Отмена", color = InkSecondary) }
            },
        )
    }

    // ===== Диалог «Живой статус» =====
    if (moodDialogOpen) {
        Dialog(onDismissRequest = { moodDialogOpen = false }) {
            Surface(color = Paper, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Живой статус", style = MaterialTheme.typography.titleMedium, color = InkMain, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    MoodOptions.forEach { option ->
                        val selected = moodStatus == option
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    moodStatus = option
                                    moodDialogOpen = false
                                    persistDetails(newMood = option, toast = "Статус обновлён")
                                }
                                .padding(vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                option,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (selected) RoyalBlue else InkMain,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) {
                                Text("✓", color = RoyalBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            moodStatus = ""
                            moodDialogOpen = false
                            persistDetails(newMood = "", toast = "Статус скрыт")
                        }) { Text("Сбросить", color = InkSecondary) }
                    }
                }
            }
        }
    }

    // ===== Шторка «Интересы» =====
    if (interestsSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { interestsSheetOpen = false },
            sheetState = sheetState,
            containerColor = Paper,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 20.dp),
            ) {
                Text("Интересы", style = MaterialTheme.typography.titleMedium, color = InkMain, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    (InterestOptions + interestsDraft.filter { it !in InterestOptions }).forEach { tag ->
                        val on = tag in interestsDraft
                        Surface(
                            color = if (on) RoyalBlue else SearchBg,
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable {
                                interestsDraft = if (on) interestsDraft - tag else interestsDraft + tag
                            },
                        ) {
                            Text(
                                tag,
                                style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
                                color = if (on) Color.White else InkMain,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        selectedInterests = interestsDraft
                        interestsSheetOpen = false
                        persistDetails(newInterests = selectedInterests, toast = "Интересы сохранены")
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    if (detailsSaving) {
                        Text("Сохранение…", color = Color.White, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Сохранить", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // ===== Диалог «Шифрование и безопасность» =====
    if (securityDialogOpen) {
        val rawFp = remember(session.userKey, securityDialogOpen) {
            try {
                CryptoE2EE.ensureKeys(context, session.userKey)
                CryptoE2EE.deviceFingerprint(context, session.userKey)
            } catch (_: Exception) { "" }
        }.uppercase().replace(" ", "").replace("-", "")
        val fpGroups = if (rawFp.isBlank()) "—" else rawFp.chunked(4).take(4).joinToString(" ")
        Dialog(onDismissRequest = { securityDialogOpen = false }) {
            Surface(color = Paper, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Шифрование и безопасность", style = MaterialTheme.typography.titleMedium, color = InkMain, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(14.dp))
                    Text("ОТПЕЧАТОК КЛЮЧА УСТРОЙСТВА", style = AltType.Meta, color = InkTertiary, letterSpacing = 0.8.sp)
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            fpGroups,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 17.sp,
                            color = InkMain,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(rawFp))
                                android.widget.Toast.makeText(context, "Отпечаток скопирован", android.widget.Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Скопировать отпечаток", tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        }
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
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = {
                            securityDialogOpen = false
                            onOpenSecurity()
                        }) { Text("Подробнее", color = RoyalBlue, fontWeight = FontWeight.SemiBold) }
                        TextButton(onClick = { securityDialogOpen = false }) { Text("Закрыть", color = InkSecondary) }
                    }
                }
            }
        }
    }

    // ===== Диалог «QR-код профиля» =====
    if (qrDialogOpen) {
        Dialog(onDismissRequest = { qrDialogOpen = false }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SearchBg, RoundedCornerShape(24.dp))
                    .padding(0.dp),
            ) {
                // Лёгкий узорчатый фон мессенджера
                Canvas(modifier = Modifier.matchParentSize()) {
                    val step = 22.dp.toPx()
                    var y = 0f
                    var row = 0
                    while (y < size.height + step) {
                        var x = if (row % 2 == 0) 0f else step / 2f
                        while (x < size.width + step) {
                            drawCircle(
                                color = Color(0xFF1A6DFF).copy(alpha = 0.07f),
                                radius = 1.6.dp.toPx(),
                                center = Offset(x, y),
                            )
                            x += step
                        }
                        y += step
                        row++
                    }
                }
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        "QR-код профиля",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkMain,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        shadowElevation = 4.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                ProfileQrCode(data = qrPayload, sizeDp = 204)
                                // Логотип АльтСвязь по центру QR-кода
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .background(Color.White, RoundedCornerShape(12.dp)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    BrandAvatar(
                                        kind = BrandKind.CHANNEL,
                                        size = 44,
                                        modifier = Modifier.size(44.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                AvatarCircle(
                                    seed = displayName,
                                    size = 28,
                                    bitmap = avatarBitmap,
                                    modifier = Modifier.size(28.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "@${session.username}",
                                    style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkMain,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            try {
                                val share = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, "Мой профиль АльтСвязь: @${session.username} · $inviteLink")
                                }
                                context.startActivity(Intent.createChooser(share, "Поделиться QR-кодом"))
                            } catch (_: Exception) { }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Text("Поделиться QR-кодом", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = {
                            qrDialogOpen = false
                            scanResult = ""
                            scanDialogOpen = true
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Text("Сканировать QR-код", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(6.dp))
                    TextButton(onClick = { qrDialogOpen = false }) {
                        Text("Закрыть", color = InkSecondary)
                    }
                }
            }
        }
    }

    // ===== Сканер QR-кода камерой =====
    if (scanDialogOpen) {
        Dialog(onDismissRequest = { scanDialogOpen = false }) {
            Surface(color = Color(0xFF0B0F17), shape = RoundedCornerShape(20.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .background(Color.Black, RoundedCornerShape(14.dp)),
                    ) {
                        QrCameraScanner(
                            modifier = Modifier.fillMaxSize(),
                            onDetected = { raw ->
                                scanResult = raw
                                scanDialogOpen = false
                                val parsedUsername = Regex("username=([A-Za-z0-9_.]+)").find(raw)?.groupValues?.getOrNull(1)
                                val parsedRef = Regex("ref=([A-Za-z0-9_.]+)").find(raw)?.groupValues?.getOrNull(1)
                                val uname = parsedUsername ?: parsedRef
                                android.widget.Toast.makeText(
                                    context,
                                    if (uname != null) "Профиль: @$uname" else "QR-код распознан",
                                    android.widget.Toast.LENGTH_LONG,
                                ).show()
                            },
                            parse = { raw -> raw?.trim()?.takeIf { it.isNotEmpty() } },
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { scanDialogOpen = false }) {
                            Text("Закрыть", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // ===== Диалог «Мои публикации» =====
    if (postsDialogOpen) {
        Dialog(onDismissRequest = { postsDialogOpen = false }) {
            Surface(color = Paper, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Мои публикации", style = MaterialTheme.typography.titleMedium, color = InkMain, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(10.dp))
                    if (publicationsLoading) {
                        Text("Загрузка…", style = AltType.Body, color = InkSecondary)
                    } else if (publications.isEmpty()) {
                        Text("Пока нет публикаций", style = AltType.Body, color = InkSecondary)
                    } else {
                        Column(modifier = Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                            publications.take(20).forEach { story ->
                                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                                    Text(
                                        story.caption.ifBlank { "Публикация" },
                                        style = AltType.Body,
                                        color = InkMain,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        story.createdAt.take(16).replace("T", " "),
                                        style = AltType.Meta,
                                        color = InkTertiary,
                                    )
                                }
                                HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = {
                            postsDialogOpen = false
                            onAddStory()
                        }) { Text("Добавить историю", color = RoyalBlue, fontWeight = FontWeight.SemiBold) }
                        TextButton(onClick = { postsDialogOpen = false }) { Text("Закрыть", color = InkSecondary) }
                    }
                }
            }
        }
    }

    // ===== Диалог «Архив чатов» =====
    if (archiveDialogOpen) {
        Dialog(onDismissRequest = { archiveDialogOpen = false }) {
            Surface(color = Paper, shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Архив чатов", style = MaterialTheme.typography.titleMedium, color = InkMain, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Архив чатов пуст. Диалоги, которые вы архивируете, появятся здесь.",
                        style = AltType.Body,
                        color = InkSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = { archiveDialogOpen = false }) { Text("Закрыть", color = RoyalBlue, fontWeight = FontWeight.SemiBold) }
                    }
                }
            }
        }
    }
}

/** Строгий белый блок профиля (скругление 16.dp, без цветных рамок). */
@Composable
private fun ProfileBlock(
    modifier: Modifier = Modifier,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    Surface(
        color = Paper,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 0.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

/** Строка-пункт профиля с тонкой стрелкой. */
@Composable
private fun ProfileRow(
    title: String,
    subtitle: String = "",
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                color = InkMain,
                fontWeight = FontWeight.Normal,
            )
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = AltType.Caption,
                    color = InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = InkTertiary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun ProfileDivider() {
    HorizontalDivider(
        color = Hairline,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 16.dp),
    )
}

/** Синий QR-код профиля (ZXing), рисуется по модулям. */
@Composable
private fun ProfileQrCode(data: String, sizeDp: Int = 204) {
    val matrix = remember(data) {
        try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
            )
            QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, sizeDp * 2, sizeDp * 2, hints)
        } catch (_: Exception) {
            null
        }
    }
    if (matrix != null) {
        Canvas(modifier = Modifier.size(sizeDp.dp)) {
            val n = matrix.width
            val cell = this.size.width / n
            drawRect(Color.White)
            for (y in 0 until n) {
                for (x in 0 until n) {
                    if (matrix[x, y]) {
                        drawRect(
                            color = Color(0xFF1A6DFF),
                            topLeft = Offset(x * cell, y * cell),
                            size = Size(cell + 0.4f, cell + 0.4f),
                        )
                    }
                }
            }
        }
    } else {
        Box(modifier = Modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
            Text("Не удалось построить QR-код", color = InkSecondary, fontSize = 13.sp)
        }
    }
}
