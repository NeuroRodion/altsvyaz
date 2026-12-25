package ru.neurorodion.altsvyaz.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import ru.neurorodion.altsvyaz.data.CryptoE2EE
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
import ru.neurorodion.altsvyaz.ui.theme.Hairline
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

private val ProtectGreen = Color(0xFF16A34A)
private val ProtectGreenBg = Color(0xFFECFDF3)

/**
 * «Мой профиль» — лёгкий светлый экран:
 *  • сверху по центру аватар 96.dp, имя с галочкой, @username (копируется в 1 тап)
 *    и однострочная капсула реального статуса CryptoE2EE «🛡️ Защита активна»;
 *  • ниже компактные секции: «О себе», «Статус», «Интересы» (FlowRow), QR-код / история.
 */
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
    val tabs = listOf("Публикации", "Архив")

    // ---------- История (сторис) ----------
    var addStoryOpen by remember { mutableStateOf(false) }
    var newStoryB64 by remember { mutableStateOf("") }
    var newStoryCaption by remember { mutableStateOf("") }
    var publishStoryBusy by remember { mutableStateOf(false) }
    // Истории доступны только подписчикам Премиум и создателю.
    var isPro by remember { mutableStateOf(session.profileIsPro) }
    var premiumStoriesDialogOpen by remember { mutableStateOf(false) }
    val canPostStories = isPro || session.isCreator
    LaunchedEffect(session.userKey) {
        try {
            val pro = repository.proStatus()
            isPro = pro
            session.profileIsPro = pro
        } catch (_: Exception) { }
    }

    // ---------- Профиль: статус, «О себе», интересы ----------
    var moodStatus by remember { mutableStateOf("") }
    var bioText by remember { mutableStateOf("") }
    var selectedInterests by remember { mutableStateOf(setOf<String>()) }
    var detailsSaving by remember { mutableStateOf(false) }
    var qrOpen by remember { mutableStateOf(false) }
    var statusPickerOpen by remember { mutableStateOf(false) }
    var usernameCopied by remember { mutableStateOf(false) }

    // ---------- Реальный статус криптозащиты (CryptoE2EE) ----------
    var protectionActive by remember { mutableStateOf(false) }
    var protectionHardware by remember { mutableStateOf(false) }
    var deviceFingerprint by remember { mutableStateOf("") }
    var protectionDialogOpen by remember { mutableStateOf(false) }

    LaunchedEffect(session.userKey) {
        try {
            CryptoE2EE.ensureKeys(context, session.userKey)
            protectionActive = CryptoE2EE.isProtectionActive(context, session.userKey)
            protectionHardware = CryptoE2EE.isHardwareKeyActive(context, session.userKey)
            deviceFingerprint = CryptoE2EE.deviceFingerprint(context, session.userKey)
        } catch (_: Exception) {
            protectionActive = false
            protectionHardware = false
            deviceFingerprint = ""
        }
    }

    val inviteLink = "https://neurorodion.github.io/altsvyaz/?ref=${session.username}"

    LaunchedEffect(Unit) {
        try { repository.presencePing() } catch (_: Exception) { }
    }

    // Загружаем сохранённые детали профиля (статус, «О себе», интересы)
    LaunchedEffect(refreshKey) {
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

    fun loadLocalAvatar(): android.graphics.Bitmap? = try {
        val path = session.avatarPath.ifEmpty { "avatar_${session.username.ifEmpty { "default" }}.jpg" }
        val f = File(context.filesDir, path)
        if (f.exists() && f.length() > 0) BitmapFactory.decodeFile(f.absolutePath) else null
    } catch (_: Exception) { null }

    var avatarBitmap by remember { mutableStateOf(loadLocalAvatar()) }

    // Смена фото профиля через галерею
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

    // Автоматическая проверка личности (синяя галочка)
    var verified by remember { mutableStateOf(session.isVerified) }
    var verifyCode by remember { mutableStateOf(session.verifyCode) }
    var officialUrl by remember { mutableStateOf("") }
    var checking by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    var verifyMessage by remember { mutableStateOf("") }
    var verifyError by remember { mutableStateOf(false) }
    var verifyExpanded by remember { mutableStateOf(false) }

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
    val isCreator = session.isCreator || DeviceUtils.isCreator(session.username, session.displayName)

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
            // ===== Верхняя панель (светлая) =====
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

            // ===== Шапка профиля по центру =====
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    AvatarCircle(
                        seed = displayName,
                        size = 96,
                        bitmap = avatarBitmap,
                        modifier = Modifier
                            .size(96.dp)
                            .border(2.5.dp, Paper, CircleShape),
                    )
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(RoyalBlue)
                            .border(2.dp, Paper, CircleShape)
                            .clickable {
                                avatarPicker.launch(
                                    PickVisualMediaRequest.Builder()
                                        .setMediaType(ActivityResultContracts.PickVisualMedia.SingleMimeType("image/*"))
                                        .build(),
                                )
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "Сменить фото",
                            tint = Color.White,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Имя + синяя галочка
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        displayName,
                        style = AltType.SectionTitle.copy(fontSize = 22.sp, fontWeight = FontWeight.Bold),
                        color = InkMain,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (verified || isCreator) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge(
                            size = 19.dp,
                            tint = Color(0xFF1D9BF0),
                            onLightChip = true,
                        )
                    }
                }

                Spacer(Modifier.height(3.dp))

                // @username — копируется в 1 тап
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable {
                            clipboard.setText(AnnotatedString("@${session.username}"))
                            usernameCopied = true
                            android.widget.Toast.makeText(
                                context,
                                "@${session.username} скопирован",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                            scope.launch {
                                kotlinx.coroutines.delay(1600)
                                usernameCopied = false
                            }
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "@${session.username}",
                        style = AltType.Caption,
                        color = RoyalBlue,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(5.dp))
                    Icon(
                        if (usernameCopied) Icons.Rounded.Verified else Icons.Rounded.ContentCopy,
                        contentDescription = "Копировать @username",
                        tint = RoyalBlue,
                        modifier = Modifier.size(14.dp),
                    )
                }

                Spacer(Modifier.height(8.dp))

                // Однострочная капсула реального статуса защиты (текст не обрезается).
                val capsuleBg = if (protectionActive) ProtectGreenBg else SearchBg
                val capsuleBorder = if (protectionActive) ProtectGreen.copy(alpha = 0.45f) else Hairline
                val capsuleFg = if (protectionActive) Color(0xFF14532D) else InkSecondary
                Surface(
                    color = capsuleBg,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, capsuleBorder),
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable { protectionDialogOpen = true },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = if (protectionActive) ProtectGreen else InkSecondary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (protectionActive) "🛡️ Защита активна" else "🛡️ Защита не активна",
                            style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = capsuleFg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Visible,
                        )
                    }
                }
            }

            // ===== Компактные секции =====
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // --- О себе ---
                ProfileLightCard {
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
                        minLines = 2,
                        maxLines = 4,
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
                    Spacer(Modifier.height(6.dp))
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
                                persistDetails(newBio = bioText, toast = "Описание сохранено")
                            },
                            enabled = !detailsSaving,
                            shape = RoundedCornerShape(11.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp),
                            modifier = Modifier.height(38.dp),
                        ) {
                            if (detailsSaving) {
                                CircularProgressIndicator(
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(14.dp),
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

                // --- Статус: одна аккуратная строка выбора ---
                ProfileLightCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { statusPickerOpen = true }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Живой статус",
                            style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                            color = InkMain,
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            moodStatus.ifBlank { "Не выбран" },
                            style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
                            color = if (moodStatus.isNotBlank()) RoyalBlue else InkTertiary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            Icons.Rounded.ChevronRight,
                            contentDescription = "Выбрать статус",
                            tint = InkTertiary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                // --- Интересы (FlowRow, без обрезки) ---
                val allInterestOptions = remember(selectedInterests) {
                    (InterestOptions + selectedInterests.filter { it !in InterestOptions }).distinct()
                }
                ProfileLightCard {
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
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        allInterestOptions.forEach { tag ->
                            val active = tag in selectedInterests
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (active) RoyalBlue else SearchBg)
                                    .clickable {
                                        val next = if (active) selectedInterests - tag else selectedInterests + tag
                                        selectedInterests = next
                                        persistDetails(newInterests = next)
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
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

                // --- Кнопки «QR-код» и «Добавить историю» ---
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = { qrOpen = true },
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.30f)),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1f).height(46.dp),
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "QR-код",
                            color = RoyalBlue,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Button(
                        onClick = {
                            if (canPostStories) {
                                launchStoryPicker()
                            } else {
                                premiumStoriesDialogOpen = true
                            }
                        },
                        shape = RoundedCornerShape(13.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier.weight(1.25f).height(46.dp),
                    ) {
                        Text(
                            "📸 Истории",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            maxLines = 1,
                            softWrap = false,
                        )
                        if (!canPostStories) {
                            Spacer(Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .padding(horizontal = 6.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    "Премиум",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                )
                            }
                        }
                    }
                }

                // Информационное окно для пользователей без подписки Премиум.
                if (premiumStoriesDialogOpen) {
                    Dialog(onDismissRequest = { premiumStoriesDialogOpen = false }) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Paper,
                            shadowElevation = 8.dp,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(52.dp)
                                        .background(RoyalBlue.copy(alpha = 0.12f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text("👑", fontSize = 26.sp)
                                }
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    "Истории — для Премиум",
                                    style = AltType.SectionTitle,
                                    color = InkMain,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Публикация историй на 24 часа доступна с подпиской АльтСвязь Премиум. Оформите её на нашем сайте — статус включится в мессенджере автоматически после оплаты.",
                                    style = AltType.Body,
                                    color = InkSecondary,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 20.sp,
                                )
                                Spacer(Modifier.height(16.dp))
                                Button(
                                    onClick = {
                                        premiumStoriesDialogOpen = false
                                        try {
                                            val intent = Intent(
                                                Intent.ACTION_VIEW,
                                                android.net.Uri.parse("https://neurorodion.github.io/altsvyaz/#pro"),
                                            )
                                            context.startActivity(intent)
                                        } catch (_: Exception) { }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                    modifier = Modifier.fillMaxWidth().height(46.dp),
                                ) {
                                    Text(
                                        "👑 Оформить Премиум на сайте",
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        softWrap = false,
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                TextButton(onClick = { premiumStoriesDialogOpen = false }) {
                                    Text("Позже", color = InkSecondary, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                // --- Компактная проверка личности (раскрывается по нажатию) ---
                if (!verified && !isCreator) {
                    ProfileLightCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { verifyExpanded = !verifyExpanded },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.Verified, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Получить синюю галочку",
                                style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                                color = InkMain,
                                modifier = Modifier.weight(1f),
                            )
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = InkTertiary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (verifyExpanded) {
                            Spacer(Modifier.height(10.dp))
                            Text(
                                "Разместите код в описании официальной страницы или канала и нажмите «Проверить автоматически».",
                                style = AltType.Caption,
                                color = InkSecondary,
                            )
                            Spacer(Modifier.height(8.dp))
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
                                        fontSize = 15.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = {
                                        if (verifyCode.isNotEmpty()) {
                                            clipboard.setText(AnnotatedString(verifyCode))
                                            copied = true
                                        }
                                    }) {
                                        Icon(
                                            if (copied) Icons.Rounded.Verified else Icons.Rounded.ContentCopy,
                                            contentDescription = "Копировать код",
                                            tint = RoyalBlue,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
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
                            Spacer(Modifier.height(8.dp))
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
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            ) {
                                if (checking) {
                                    CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                } else {
                                    Text("Проверить автоматически", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                }
                            }
                            if (verifyMessage.isNotEmpty()) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    verifyMessage,
                                    color = if (verifyError) Color(0xFFDC2626) else OnlineGreen,
                                    style = AltType.Caption,
                                )
                            }
                        }
                    }
                }

                // --- Публикации / Архив ---
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tabs.forEachIndexed { index, label ->
                        val active = selectedTab == index
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (active) RoyalBlue.copy(alpha = 0.12f) else Paper)
                                .clickable { selectedTab = index },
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

                ProfileLightCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            Icons.Rounded.Person,
                            contentDescription = null,
                            tint = InkTertiary,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            if (selectedTab == 0) "Пока нет публикаций" else "Архив публикаций пуст",
                            style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
                            color = InkSecondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                Spacer(Modifier.height(16.dp).navigationBarsPadding())
            }
        }
    }

    // ===== Диалог реального отпечатка ключа устройства =====
    if (protectionDialogOpen) {
        AlertDialog(
            onDismissRequest = { protectionDialogOpen = false },
            containerColor = Paper,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    if (protectionActive) "🛡️ Защита активна" else "🛡️ Защита не активна",
                    color = InkMain,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column {
                    Text(
                        "Сквозное шифрование E2EE: ECDH P-256 + HKDF-SHA256 + AES-256-GCM. " +
                            "У каждого сообщения своя случайная 16-байтная соль.",
                        style = AltType.Caption,
                        color = InkSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Приватный ключ: " + when {
                            protectionHardware -> "аппаратный AndroidKeyStore"
                            protectionActive -> "защищённое хранилище устройства"
                            else -> "не создан"
                        },
                        style = AltType.Caption,
                        color = InkMain,
                    )
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        color = SearchBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            Text("Отпечаток ключа устройства", style = AltType.Meta, color = InkTertiary)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                deviceFingerprint.ifEmpty { "—" }.uppercase().chunked(4).joinToString(" "),
                                style = AltType.Body.copy(fontWeight = FontWeight.Bold, fontSize = 18.sp),
                                color = RoyalBlue,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    protectionDialogOpen = false
                    onOpenSecurity()
                }) {
                    Text("Подробнее", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { protectionDialogOpen = false }) {
                    Text("Закрыть", color = InkSecondary)
                }
            },
        )
    }

    // ===== Диалог выбора статуса =====
    if (statusPickerOpen) {
        AlertDialog(
            onDismissRequest = { statusPickerOpen = false },
            containerColor = Paper,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Живой статус", color = InkMain, fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    MoodOptions.forEach { option ->
                        val active = moodStatus == option
                        Surface(
                            color = if (active) RoyalBlue.copy(alpha = 0.10f) else SearchBg,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp)
                                .clickable {
                                    val next = if (active) "" else option
                                    moodStatus = next
                                    statusPickerOpen = false
                                    persistDetails(newMood = next)
                                },
                        ) {
                            Text(
                                option,
                                style = AltType.Body.copy(fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal),
                                color = if (active) RoyalBlue else InkMain,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    moodStatus = ""
                    statusPickerOpen = false
                    persistDetails(newMood = "")
                }) {
                    Text("Сбросить", color = InkSecondary)
                }
            },
        )
    }

    // ===== Диалог «QR-код» =====
    if (qrOpen) {
        Dialog(onDismissRequest = { qrOpen = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Paper) {
                Column(modifier = Modifier.padding(22.dp).fillMaxWidth()) {
                    Text("QR-код профиля", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                    Spacer(Modifier.height(12.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(190.dp)
                            .background(SearchBg, RoundedCornerShape(16.dp))
                            .border(1.dp, RoyalBlue.copy(alpha = 0.20f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.QrCode2, contentDescription = "QR-код профиля", tint = palette.accent, modifier = Modifier.size(140.dp))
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
                                Text("Опубликовать", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Лёгкая светлая карточка секции профиля. */
@Composable
private fun ProfileLightCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Surface(
        color = Paper,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Hairline),
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp), content = content)
    }
}
