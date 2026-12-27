package ru.neurorodion.altsvyaz.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhoneDisabled
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.BuildConfig
import ru.neurorodion.altsvyaz.DeviceUtils
import android.widget.Toast
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.IconButton
import ru.neurorodion.altsvyaz.data.Account
import ru.neurorodion.altsvyaz.data.CryptoE2EE
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.PrefsManager
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.push.AltSvyazPushService
import ru.neurorodion.altsvyaz.push.BootReceiver
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.VerifiedBadge
import ru.neurorodion.altsvyaz.ui.components.centerCrop
import ru.neurorodion.altsvyaz.ui.components.compressJpeg
import ru.neurorodion.altsvyaz.ui.components.loadImageFromUri
import ru.neurorodion.altsvyaz.ui.components.scaleTo256
import ru.neurorodion.altsvyaz.ui.theme.AllAltPalettes
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.Background
import ru.neurorodion.altsvyaz.ui.theme.Error
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.SearchBg
import ru.neurorodion.altsvyaz.ui.theme.paletteFor
import java.io.File
import java.util.UUID

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    session: Session,
    repository: NetworkRepository,
    onLogout: () -> Unit,
    onOpenMyProfile: () -> Unit = {},
    onOpenEditProfile: () -> Unit = {},
    onOpenPrivacy: () -> Unit = {},
    onOpenPro: () -> Unit = {},
    onOpenSupport: () -> Unit = {},
    onOpenChat: (code: String, title: String) -> Unit = { _, _ -> },
    onAccountSwitched: () -> Unit = {},
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = paletteFor(AltThemeState.mode)
    val screenHaptic = LocalHapticFeedback.current

    fun avatarFile(): File {
        val path = session.avatarPath.ifEmpty { "avatar_${session.username.ifEmpty { "default" }}.jpg" }
        return File(context.filesDir, path)
    }

    fun loadLocalAvatar(): android.graphics.Bitmap? = try {
        val f = avatarFile()
        if (f.exists() && f.length() > 0) android.graphics.BitmapFactory.decodeFile(f.absolutePath) else null
    } catch (_: Exception) { null }

    var displayName by remember { mutableStateOf(session.displayName) }
    var username by remember { mutableStateOf(session.username) }
    // Сразу показываем локальное фото, чтобы аватарка не мигала при открытии экрана.
    var avatarBitmap by remember { mutableStateOf(loadLocalAvatar()) }
    var avatarVersion by remember { mutableStateOf(0L) }
    var avatarBusy by remember { mutableStateOf(false) }
    var refreshNonce by remember { mutableIntStateOf(0) }

    var accountsOpen by remember { mutableStateOf(false) }
    var accountsTick by remember { mutableIntStateOf(0) }
    var addAccountOpen by remember { mutableStateOf(false) }
    var favoritesOpen by remember { mutableStateOf(false) }
    var notifOpen by remember { mutableStateOf(false) }
    var pushEnabled by remember { mutableStateOf(session.pushEnabled) }
    var appearanceOpen by remember { mutableStateOf(false) }
    var dataOpen by remember { mutableStateOf(false) }
    var policyOpen by remember { mutableStateOf(false) }
    var logoutConfirm by remember { mutableStateOf(false) }
    var dmPrivacyOpen by remember { mutableStateOf(false) }
    var dmPrivacy by remember { mutableStateOf(session.dmPrivacy) }
    var notifyNewLogins by remember { mutableStateOf(session.notifyNewLogins) }
    // АльтСвязь PRO: расширенная приватность (невидимка, скрытие фото, звонки от знакомых).
    var isPro by remember { mutableStateOf(session.profileIsPro) }
    var invisible by remember { mutableStateOf(session.isInvisible) }
    var hidePhotoFromStrangers by remember { mutableStateOf(session.hidePhotoFromStrangers) }
    var denyStrangersCalls by remember { mutableStateOf(session.denyStrangersCalls) }
    // Информационная шторка для сборки RuStore (без сторонних кнопок оплаты).
    var proSheetTitle by remember { mutableStateOf("") }
    val proUnlocked = isPro || session.isCreator

    LaunchedEffect(Unit) {
        if (!session.isCreator) {
            try { repository.proStatus() } catch (_: Exception) { }
        }
        isPro = session.profileIsPro
        invisible = session.isInvisible
        hidePhotoFromStrangers = session.hidePhotoFromStrangers
        denyStrangersCalls = session.denyStrangersCalls
    }

    fun onProPrivacyRequested(featureTitle: String) {
        if (proUnlocked) return
        if (BuildConfig.IS_RUSTORE) {
            // RuStore-сборка: экран оплаты ProScreen строго не открываем —
            // только информационная шторка о подписке.
            proSheetTitle = featureTitle
        } else {
            // Оплата PRO доступна только в site-сборке.
            if (!BuildConfig.IS_RUSTORE) onOpenPro()
        }
    }

    fun saveProPrivacy(
        invisibleValue: Boolean,
        hidePhotoValue: Boolean,
        denyCallsValue: Boolean,
    ) {
        val prevInvisible = session.isInvisible
        val prevHide = session.hidePhotoFromStrangers
        val prevDeny = session.denyStrangersCalls
        invisible = invisibleValue
        hidePhotoFromStrangers = hidePhotoValue
        denyStrangersCalls = denyCallsValue
        session.isInvisible = invisibleValue
        session.hidePhotoFromStrangers = hidePhotoValue
        session.denyStrangersCalls = denyCallsValue
        scope.launch {
            try {
                val (resp, ok) = repository.updatePrivacy(
                    invisible = invisibleValue,
                    hidePhotoFromStrangers = hidePhotoValue,
                    denyStrangersCalls = denyCallsValue,
                )
                if (!ok) {
                    invisible = prevInvisible
                    hidePhotoFromStrangers = prevHide
                    denyStrangersCalls = prevDeny
                    session.isInvisible = prevInvisible
                    session.hidePhotoFromStrangers = prevHide
                    session.denyStrangersCalls = prevDeny
                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "Не удалось сохранить настройку"
                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                }
            } catch (_: Exception) {
                invisible = prevInvisible
                hidePhotoFromStrangers = prevHide
                denyStrangersCalls = prevDeny
                session.isInvisible = prevInvisible
                session.hidePhotoFromStrangers = prevHide
                session.denyStrangersCalls = prevDeny
                Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_LONG).show()
            }
        }
    }
    var devicesOpen by remember { mutableStateOf(false) }
    var devices by remember { mutableStateOf<List<ru.neurorodion.altsvyaz.data.DeviceInfo>>(emptyList()) }
    var devicesBusy by remember { mutableStateOf(false) }
    var devicesMsg by remember { mutableStateOf("") }
    // Подключение нового устройства: сканер QR камерой / скриншот из галереи / 6-значный код вручную
    var linkOpen by remember { mutableStateOf(false) }
    var linkCode by remember { mutableStateOf("") }
    var linkBusy by remember { mutableStateOf(false) }
    var linkMsg by remember { mutableStateOf("") }
    var linkConfirmed by remember { mutableStateOf(false) }
    var linkScanning by remember { mutableStateOf(false) }
    // Код из отсканированного QR входа: показываем диалог «Разрешить вход на новом устройстве?».
    var linkAskCode by remember { mutableStateOf("") }
    var antiScamEnabled by remember { mutableStateOf(session.antiScamEnabled) }
    var recoveryCopied by remember { mutableStateOf(false) }
    var pinEnabled by remember { mutableStateOf(session.pinEnabled) }
    var biometricEnabled by remember { mutableStateOf(session.biometricEnabled) }
    var pinDialogOpen by remember { mutableStateOf(false) }
    var pinDialogForBiometric by remember { mutableStateOf(false) }
    var securityDialogOpen by remember { mutableStateOf(false) }
    // АльтСвязь 2.0.6: полноэкранный просмотр своей аватарки и удаление аккаунта навсегда.
    var avatarViewerOpen by remember { mutableStateOf(false) }
    var deleteAccountConfirm by remember { mutableStateOf(false) }
    var deleteAccountBusy by remember { mutableStateOf(false) }
    val biometricAvailable = remember { ru.neurorodion.altsvyaz.ui.components.isBiometricAvailable(context) }

    // Включение фоновых уведомлений: сначала разрешение Android 13+, затем запуск сервиса
    // и запрос отключения энергосбережения батареи (Xiaomi / Honor / Huawei / Samsung).
    val pushPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pushEnabled = granted
        session.pushEnabled = granted
        if (granted) {
            AltSvyazPushService.start(context)
            BootReceiver.scheduleWatchdog(context)
            AltSvyazPushService.requestBatteryExemption(context)
        }
    }

    fun enableBackgroundPush() {
        val needsPerm = Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        if (needsPerm) {
            pushPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            pushEnabled = true
            session.pushEnabled = true
            AltSvyazPushService.start(context)
            BootReceiver.scheduleWatchdog(context)
            AltSvyazPushService.requestBatteryExemption(context)
        }
    }

    LaunchedEffect(refreshNonce) {
        displayName = session.displayName
        username = session.username
        // Подтягиваем актуальный профиль/аватар с сервера (GET /api/me).
        // Пустой avatar_url с сервера не затирает локальное фото — оно доотправляется.
        try { repository.syncMe() } catch (_: Exception) { }
        displayName = session.displayName
        username = session.username
        try {
            val f = avatarFile()
            if (f.exists() && f.length() > 0) {
                avatarBitmap = android.graphics.BitmapFactory.decodeFile(f.absolutePath)
                avatarVersion = f.lastModified()
            } else if (avatarBitmap == null) {
                avatarBitmap = null
            }
        } catch (_: Exception) { }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            avatarBusy = true
            try {
                val bmp = loadImageFromUri(context, uri) ?: return@launch
                val cropped = centerCrop(bmp)
                val scaled = scaleTo256(cropped)
                if (cropped !== bmp) cropped.recycle()
                val jpeg = compressJpeg(scaled, 85)
                val path = "avatar_${session.username.ifEmpty { "default" }}.jpg"
                File(context.filesDir, path).writeBytes(jpeg)
                session.avatarPath = path
                session.updateAccountAvatar(session.username, path)
                avatarBitmap = scaled
                avatarVersion = System.currentTimeMillis()
                val b64 = Base64.encodeToString(jpeg, Base64.NO_WRAP)
                session.avatarB64 = b64
                repository.uploadAvatar(b64)
            } catch (_: Exception) { } finally {
                avatarBusy = false
            }
        }
    }

    val isCreator = remember(username, displayName, session.isCreator) { session.isCreator }

    // Подтверждение кода с авторизованного телефона (вызывается сканером/галереей/вручную).
    fun confirmLinkCode(raw: String) {
        val code = ru.neurorodion.altsvyaz.ui.components.parseLinkCode(raw)
            ?: raw.filter { it.isDigit() }.take(6)
        if (!Regex("^\\d{6}$").matches(code)) {
            linkMsg = "Нужен 6-значный код или QR-код АльтСвязь"
            return
        }
        linkCode = code
        linkScanning = false
        linkBusy = true
        linkMsg = "Подтверждаем устройство…"
        scope.launch {
            try {
                val (_, ok) = repository.deviceLinkConfirm(code)
                linkConfirmed = ok
                if (ok) {
                    linkMsg = "Устройство подключено ✓ Новое устройство войдёт автоматически"
                    try { devices = repository.devices() } catch (_: Exception) { }
                } else {
                    linkMsg = "Не удалось подтвердить. Возможно, код истёк — обновите QR на новом устройстве."
                }
            } catch (_: Exception) {
                linkMsg = "Нет связи с сервером"
            }
            linkBusy = false
        }
    }

    // QR-код входа (altsvyaz://login?code=…): сначала спрашиваем разрешение владельца.
    fun askLinkCode(raw: String) {
        val code = ru.neurorodion.altsvyaz.ui.components.parseLinkCode(raw)
            ?: raw.filter { it.isDigit() }.take(6)
        if (!Regex("^\\d{6}$").matches(code)) {
            linkMsg = "Нужен 6-значный код или QR-код АльтСвязь"
            return
        }
        linkCode = code
        linkScanning = false
        linkAskCode = code
    }

    // Скриншот QR-кода из галереи → ML Kit распознаёт код → подтверждаем устройство.
    val linkQrGalleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        linkBusy = true
        linkMsg = "Распознаём QR-код из изображения…"
        ru.neurorodion.altsvyaz.ui.components.scanQrFromUri(context, uri) { code ->
            scope.launch {
                if (code == null) {
                    linkBusy = false
                    linkMsg = "На изображении не найден QR-код АльтСвязь (altsvyaz://login?code=…)"
                } else {
                    askLinkCode(code)
                }
            }
        }
    }

    Scaffold(
        containerColor = Background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Background)
                    .statusBarsPadding()
                    .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            ) {
                Text("Настройки", style = AltType.ScreenTitle, color = InkMain)
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            // ---------- Карточка профиля (не кликабельная: «Мой профиль» открывается
            // только пунктом списка ниже) ----------
            item {
                SectionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable { avatarViewerOpen = true },
                            contentAlignment = Alignment.Center,
                        ) {
                            AvatarCircle(
                                seed = displayName.ifEmpty { username },
                                size = 64,
                                bitmap = avatarBitmap,
                                modifier = Modifier.size(64.dp),
                            )
                            if (avatarBusy) {
                                Box(
                                    modifier = Modifier.size(64.dp).background(Color.Black.copy(0.35f), CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                                }
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    displayName.ifEmpty { username },
                                    style = AltType.SectionTitle,
                                    color = InkMain,
                                    maxLines = 2,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                val showMyBadge = session.isVerified || isCreator
                                if (showMyBadge) {
                                    VerifiedBadge(
                                        size = 16.dp,
                                        tint = RoyalBlue,
                                        modifier = Modifier.padding(start = 4.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "@$username",
                                    style = AltType.Caption,
                                    color = RoyalBlue,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Spacer(Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(OnlineGreen, CircleShape),
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "в сети",
                                    style = AltType.Caption,
                                    color = OnlineGreen,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text("ID: ${session.userKey.take(8).uppercase()}", style = AltType.Meta, color = InkTertiary)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            color = RoyalBlue.copy(alpha = 0.10f),
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.clickable {
                                try {
                                    screenHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                } catch (_: Exception) { }
                                accountsOpen = true
                            },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.AccountCircle,
                                    contentDescription = null,
                                    tint = RoyalBlue,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "Аккаунты",
                                    style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = RoyalBlue,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }

            // ---------- Аккаунт ----------
            item {
                SettingsSectionLabel("Аккаунт")
                SectionCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.AccountCircle,
                        title = "Мой профиль",
                        onClick = onOpenMyProfile,
                    )
                    // Резервный код восстановления пароля ALT-XXXX-XXXX
                    SettingsDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionIcon(Icons.Rounded.Key)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Код восстановления",
                                style = AltType.Body,
                                color = InkMain,
                                maxLines = 2,
                            )
                            Text(
                                session.recoveryCode.ifEmpty { "Появится после входа в аккаунт" },
                                style = AltType.Caption,
                                color = if (session.recoveryCode.isNotEmpty()) RoyalBlue else InkSecondary,
                                maxLines = 2,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        if (session.recoveryCode.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .background(RoyalBlue.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                                    .clickable {
                                        try {
                                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cm.setPrimaryClip(ClipData.newPlainText("Код восстановления", session.recoveryCode))
                                            recoveryCopied = true
                                        } catch (_: Exception) { }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    if (recoveryCopied) "Скопировано" else "Скопировать",
                                    style = AltType.Caption.copy(fontWeight = FontWeight.SemiBold),
                                    color = RoyalBlue,
                                )
                            }
                        }
                    }
                }
            }

            // ---------- Основное ----------
            item {
                SettingsSectionLabel("Основное")
                SectionCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.Favorite,
                        title = "Избранное",
                        subtitle = "Заметки и файлы",
                        onClick = { onOpenChat(session.userKey, "Избранное") },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.VolumeUp,
                        title = "Уведомления и звуки",
                        onClick = { notifOpen = true },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Palette,
                        title = "Оформление",
                        subtitle = if (AltThemeState.dark) "Тёмная" else "Светлая",
                        onClick = { appearanceOpen = true },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Folder,
                        title = "Данные и память",
                        onClick = { dataOpen = true },
                    )
                }
            }

            // ---------- Конфиденциальность и безопасность ----------
            item {
                SettingsSectionLabel("Конфиденциальность и безопасность")
                SectionCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        title = "Безопасность и защита",
                        subtitle = "E2EE, отпечаток ключа, антифрод",
                        onClick = { securityDialogOpen = true },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Shield,
                        title = "Конфиденциальность",
                        onClick = onOpenPrivacy,
                    )
                    SettingsDivider()
                    // ----- АльтСвязь PRO: расширенная приватность -----
                    ProPrivacyToggleRow(
                        icon = Icons.Rounded.VisibilityOff,
                        title = "Скрыть статус «в сети» и время захода (Режим невидимки)",
                        subtitle = "Другие видят вас офлайн и не видят время последнего визита",
                        checked = invisible && proUnlocked,
                        proBadge = !proUnlocked,
                        accent = palette.accent,
                        onToggle = {
                            if (!proUnlocked) {
                                onProPrivacyRequested("Режим невидимки")
                            } else {
                                saveProPrivacy(!invisible, hidePhotoFromStrangers, denyStrangersCalls)
                            }
                        },
                    )
                    SettingsDivider()
                    ProPrivacyToggleRow(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Скрыть фотографию профиля от посторонних",
                        subtitle = "Фото профиля видят только собеседники и контакты",
                        checked = hidePhotoFromStrangers && proUnlocked,
                        proBadge = !proUnlocked,
                        accent = palette.accent,
                        onToggle = {
                            if (!proUnlocked) {
                                onProPrivacyRequested("Скрытие фото профиля")
                            } else {
                                saveProPrivacy(invisible, !hidePhotoFromStrangers, denyStrangersCalls)
                            }
                        },
                    )
                    SettingsDivider()
                    ProPrivacyToggleRow(
                        icon = Icons.Rounded.PhoneDisabled,
                        title = "Запретить звонки от незнакомцев",
                        subtitle = "Звонки смогут совершать только собеседники из ваших чатов",
                        checked = denyStrangersCalls && proUnlocked,
                        proBadge = !proUnlocked,
                        accent = palette.accent,
                        onToggle = {
                            if (!proUnlocked) {
                                onProPrivacyRequested("Запрет звонков от незнакомцев")
                            } else {
                                saveProPrivacy(invisible, hidePhotoFromStrangers, !denyStrangersCalls)
                            }
                        },
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Lock,
                        title = "Кто может писать мне",
                        subtitle = when (dmPrivacy) {
                            "contacts" -> "Только собеседники"
                            "nobody" -> "Никто"
                            else -> "Все"
                        },
                        subtitleAccent = true,
                        onClick = { dmPrivacyOpen = true },
                    )
                    SettingsDivider()
                    // Усиленный щит от мошенников и фишинга (включается пользователем)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionIcon(Icons.Rounded.Shield)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Усиленный щит от мошенников и фишинга",
                                style = AltType.Body,
                                color = InkMain,
                                maxLines = 2,
                            )
                            Text(
                                "Проверка входящих ссылок и попыток выманить коды и деньги",
                                style = AltType.Caption,
                                color = InkSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = antiScamEnabled,
                            onCheckedChange = { checked ->
                                antiScamEnabled = checked
                                session.antiScamEnabled = checked
                            },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = RoyalBlue,
                            ),
                        )
                    }
                    SettingsDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionIcon(Icons.Rounded.Verified)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Уведомлять о новых входах",
                                style = AltType.Body,
                                color = InkMain,
                                maxLines = 2,
                            )
                            Text(
                                "Push и баннер при входе с нового устройства",
                                style = AltType.Caption,
                                color = InkSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = notifyNewLogins,
                            onCheckedChange = { checked ->
                                notifyNewLogins = checked
                                scope.launch {
                                    try { repository.updatePrivacy(notifyNewLogins = checked) } catch (_: Exception) { }
                                }
                            },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.accent,
                            ),
                        )
                    }
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Devices,
                        title = "Устройства",
                        onClick = {
                            devicesOpen = true
                            devicesMsg = ""
                            devicesBusy = true
                            scope.launch {
                                try {
                                    devices = repository.devices()
                                } catch (_: Exception) {
                                    devices = emptyList()
                                    devicesMsg = "Не удалось загрузить устройства"
                                }
                                devicesBusy = false
                            }
                        },
                    )
                    SettingsDivider()
                    // Код-пароль на вход (4 цифры)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Код-пароль на вход (4 цифры)",
                                style = AltType.Body.copy(fontWeight = FontWeight.Medium),
                                color = InkMain,
                            )
                            Text(
                                if (pinEnabled) "При запуске приложение запросит ПИН-код перед открытием чатов"
                                else "Защитите вход в приложение кодом из 4 цифр",
                                style = AltType.Caption,
                                color = InkSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = pinEnabled,
                            onCheckedChange = { checked ->
                                if (checked) {
                                    pinDialogForBiometric = false
                                    pinDialogOpen = true
                                } else {
                                    session.clearPin()
                                    pinEnabled = false
                                    biometricEnabled = false
                                }
                            },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = palette.accent,
                            ),
                        )
                    }
                    if (biometricAvailable) {
                        SettingsDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Биометрия на вход",
                                    style = AltType.Body.copy(fontWeight = FontWeight.Medium),
                                    color = InkMain,
                                )
                                Text(
                                    "Отпечаток пальца или лицо вместо ввода ПИН-кода",
                                    style = AltType.Caption,
                                    color = InkSecondary,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = biometricEnabled && pinEnabled,
                                enabled = pinEnabled,
                                onCheckedChange = { checked ->
                                    if (checked) {
                                        biometricEnabled = true
                                        session.biometricEnabled = true
                                    } else {
                                        biometricEnabled = false
                                        session.biometricEnabled = false
                                    }
                                },
                                colors = androidx.compose.material3.SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = palette.accent,
                                ),
                            )
                        }
                    }
                    SettingsDivider()
                    // Удаление аккаунта навсегда (POST /api/users/delete + очистка локальной сессии)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { deleteAccountConfirm = true }
                            .padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionIcon(Icons.Rounded.Delete)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Удалить аккаунт навсегда",
                                style = AltType.Body.copy(fontWeight = FontWeight.Medium),
                                color = Color(0xFFDC2626),
                            )
                            Text(
                                "Аккаунт, чаты и личные данные будут безвозвратно удалены",
                                style = AltType.Caption,
                                color = InkSecondary,
                            )
                        }
                    }
                }
            }

            // ---------- Помощь ----------
            item {
                SettingsSectionLabel("Помощь")
                SectionCard(modifier = Modifier.padding(horizontal = 16.dp)) {
                    SettingsRow(
                        icon = Icons.Rounded.SupportAgent,
                        title = "Помощь и поддержка",
                        onClick = onOpenSupport,
                    )
                    SettingsDivider()
                    SettingsRow(
                        icon = Icons.Rounded.Info,
                        title = "Политика конфиденциальности",
                        onClick = { policyOpen = true },
                    )
                }
            }

            // ---------- Выход ----------
            item {
                Spacer(Modifier.height(20.dp))
                SectionCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .clickable { logoutConfirm = true },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Logout, contentDescription = null, tint = Error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Выйти из аккаунта", style = AltType.Body.copy(fontWeight = FontWeight.Medium), color = Error)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    "АльтСвязь · версия ${BuildConfig.VERSION_NAME}",
                    style = AltType.Meta,
                    color = InkTertiary,
                    modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }

    // Полноэкранный просмотр своей аватарки.
    if (avatarViewerOpen) {
        ru.neurorodion.altsvyaz.ui.components.AvatarViewerDialog(
            visible = true,
            name = displayName.ifEmpty { username },
            username = username,
            avatarUrl = "",
            seed = displayName.ifEmpty { username },
            bitmap = avatarBitmap,
            onDismiss = { avatarViewerOpen = false },
        )
    }

    // Подтверждение удаления аккаунта навсегда.
    if (deleteAccountConfirm) {
        AlertDialog(
            onDismissRequest = { if (!deleteAccountBusy) deleteAccountConfirm = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Удалить аккаунт навсегда?", color = InkMain) },
            text = { Text("Аккаунт, профиль, переписки, подписки и устройства будут удалены с сервера без возможности восстановления.") },
            confirmButton = {
                TextButton(
                    enabled = !deleteAccountBusy,
                    onClick = {
                        if (deleteAccountBusy) return@TextButton
                        deleteAccountBusy = true
                        scope.launch {
                            try {
                                val (resp, ok) = repository.deleteAccount()
                                deleteAccountBusy = false
                                deleteAccountConfirm = false
                                if (ok) {
                                    Toast.makeText(context, "Аккаунт удалён навсегда", Toast.LENGTH_LONG).show()
                                    try { session.logout() } catch (_: Exception) { }
                                    onLogout()
                                } else {
                                    val err = resp?.optString("error", "")?.ifBlank { null } ?: "Не удалось удалить аккаунт"
                                    Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                                }
                            } catch (_: Exception) {
                                deleteAccountBusy = false
                                deleteAccountConfirm = false
                                Toast.makeText(context, "Нет связи с сервером", Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                ) {
                    Text(
                        if (deleteAccountBusy) "Удаляем…" else "Удалить навсегда",
                        color = Color(0xFFDC2626),
                        fontWeight = FontWeight.Bold,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { if (!deleteAccountBusy) deleteAccountConfirm = false }) {
                    Text("Отмена", color = InkSecondary)
                }
            },
            containerColor = Paper,
        )
    }

    // ===== Диалоги =====

    // Список аккаунтов — плавная нижняя шторка (безлимитное количество профилей)
    if (accountsOpen) {
        val haptic = LocalHapticFeedback.current
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val list = remember(accountsOpen, accountsTick, session.activeAccountIndex(), session.username) {
            session.accounts()
        }
        val active = session.activeAccountIndex().coerceIn(0, (list.size - 1).coerceAtLeast(0))
        ModalBottomSheet(
            onDismissRequest = { accountsOpen = false },
            sheetState = sheetState,
            containerColor = Paper,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 20.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Аккаунты (${list.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkMain,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { accountsOpen = false }) {
                        Text("Готово", color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
                Spacer(Modifier.height(4.dp))
                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp)) {
                    itemsIndexed(list, key = { _, acc -> acc.username.ifEmpty { acc.userId } + "_" + acc.token.hashCode() }) { index, acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (index != active) {
                                        session.switchAccount(index)
                                        refreshNonce++
                                        onAccountSwitched()
                                    }
                                    accountsOpen = false
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AvatarCircle(
                                seed = acc.displayName.ifEmpty { acc.username },
                                size = 42,
                                modifier = Modifier,
                            )
                            Spacer(Modifier.size(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        acc.displayName.ifEmpty { acc.username },
                                        fontWeight = FontWeight.SemiBold,
                                        color = InkMain,
                                        maxLines = 2,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                    val accCreator = acc.isCreator && DeviceUtils.isCreator(acc.username)
                                    if (acc.isVerified || accCreator) {
                                        Spacer(Modifier.size(4.dp))
                                        VerifiedBadge(size = 16.dp, tint = RoyalBlue)
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "@${acc.username}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                        maxLines = 2,
                                    )
                                    if (index == active) {
                                        Spacer(Modifier.size(8.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(palette.accent.copy(alpha = 0.12f), RoundedCornerShape(999.dp))
                                                .padding(horizontal = 7.dp, vertical = 1.dp),
                                        ) {
                                            Text(
                                                "Активный",
                                                style = AltType.Meta,
                                                color = palette.accent,
                                                fontWeight = FontWeight.SemiBold,
                                            )
                                        }
                                    }
                                }
                            }
                            if (index == active) {
                                Icon(
                                    Icons.Rounded.Check,
                                    contentDescription = "Активен",
                                    tint = palette.accent,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.size(4.dp))
                            }
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = "Удалить профиль",
                                tint = InkTertiary,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        val wasActive = index == active
                                        session.removeSavedAccount(acc.username, acc.userId)
                                        accountsTick++
                                        if (wasActive) {
                                            val remaining = session.accounts()
                                            if (remaining.isNotEmpty()) {
                                                val newIdx = index.coerceIn(0, remaining.size - 1)
                                                session.switchAccount(newIdx)
                                                refreshNonce++
                                                onAccountSwitched()
                                            } else {
                                                accountsOpen = false
                                                onLogout()
                                            }
                                        }
                                    }
                                    .padding(5.dp),
                            )
                        }
                        HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        addAccountOpen = true
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("+ Добавить аккаунт", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Добавить аккаунт (поверх шторки; после входа — мгновенное переключение)
    if (addAccountOpen) {
        AddAccountDialog(
            session = session,
            repository = repository,
            palette = palette,
            onDismiss = { addAccountOpen = false },
            onAdded = {
                addAccountOpen = false
                accountsOpen = false
                accountsTick++
                refreshNonce++
                onAccountSwitched()
            },
        )
    }

    // ===== «Безопасность и защита»: строгий инженерный экран =====
    if (securityDialogOpen) {
        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
        val rawFp = remember(session.userKey, securityDialogOpen) {
            try {
                CryptoE2EE.ensureKeys(context, session.userKey)
                CryptoE2EE.deviceFingerprint(context, session.userKey)
            } catch (_: Exception) { "" }
        }.uppercase().replace(" ", "").replace("-", "")
        val fpGroups = if (rawFp.isBlank()) "—" else rawFp.chunked(4).take(4).joinToString(" ")
        Dialog(onDismissRequest = { securityDialogOpen = false }) {
            Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        "Безопасность и защита",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkMain,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        "ОТПЕЧАТОК КЛЮЧА УСТРОЙСТВА",
                        style = AltType.Meta,
                        color = InkTertiary,
                        letterSpacing = 0.8.sp,
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            fpGroups,
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            fontSize = 17.sp,
                            color = InkMain,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = {
                                clipboard.setText(androidx.compose.ui.text.AnnotatedString(rawFp))
                                Toast.makeText(context, "Отпечаток скопирован", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                Icons.Rounded.ContentCopy,
                                contentDescription = "Скопировать отпечаток",
                                tint = RoyalBlue,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Протокол", "ECDH P-256 + AES-256-GCM")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Резервная копия", "PBKDF2-SHA256")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Антифрод-фильтр", if (antiScamEnabled) "Включён" else "Выключен")
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    SecureParamRow("Код-пароль на вход", if (pinEnabled) "Включён" else "Выключен")
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = { securityDialogOpen = false }) {
                            Text("Закрыть", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // «Кто может писать мне» — красивый выбор из 3 вариантов
    if (dmPrivacyOpen) {
        Dialog(onDismissRequest = { dmPrivacyOpen = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("Кто может писать мне", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                    Spacer(Modifier.height(4.dp))
                    Text("Выберите, кто сможет отправлять вам личные сообщения", style = AltType.Caption, color = InkSecondary)
                    Spacer(Modifier.height(14.dp))
                    val options = listOf(
                        Triple("all", "Все", "Любой пользователь АльтСвязь"),
                        Triple("contacts", "Только собеседники", "Кто уже писал вам или кому писали вы"),
                        Triple("nobody", "Никто", "Личные сообщения отключены"),
                    )
                    options.forEach { (value, title, desc) ->
                        val selected = dmPrivacy == value
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .background(
                                    if (selected) palette.accent.copy(alpha = 0.10f) else SearchBg,
                                    RoundedCornerShape(14.dp),
                                )
                                .border(
                                    1.dp,
                                    if (selected) palette.accent else Color.Transparent,
                                    RoundedCornerShape(14.dp),
                                )
                                .clickable {
                                    dmPrivacy = value
                                    session.dmPrivacy = value
                                    dmPrivacyOpen = false
                                    scope.launch {
                                        try { repository.updatePrivacy(dmPrivacy = value) } catch (_: Exception) { }
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = selected, onClick = null)
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(title, style = AltType.Body.copy(fontWeight = FontWeight.SemiBold), color = InkMain)
                                Text(desc, style = AltType.Caption, color = InkSecondary)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    TextButton(onClick = { dmPrivacyOpen = false }, modifier = Modifier.fillMaxWidth()) {
                        Text("Закрыть", color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // RuStore: аккуратная информационная шторка вместо сторонних кнопок оплаты.
    if (proSheetTitle.isNotEmpty() && BuildConfig.IS_RUSTORE) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { proSheetTitle = "" },
            sheetState = sheetState,
            containerColor = Paper,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .background(palette.accent.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "АльтСвязь PRO",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkMain,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    proSheetTitle,
                    style = AltType.Caption,
                    color = palette.accent,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Функция доступна с подпиской АльтСвязь PRO (активируется в профиле на сайте)",
                    style = AltType.Body,
                    color = InkSecondary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = { proSheetTitle = "" },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Понятно", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }

    // Устройства и активные сеансы
    if (devicesOpen) {
        Dialog(onDismissRequest = { devicesOpen = false }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Устройства и активные сеансы",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkMain,
                            modifier = Modifier.weight(1f),
                        )
                        IconButtonSmall({ devicesOpen = false })
                    }
                    Spacer(Modifier.height(8.dp))
                    // Текущее устройство показываем всегда сверху, даже если сервер
                    // ещё не вернул список сеансов: «Активных сеансов не найдено» не пишем.
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        SectionIcon(Icons.Rounded.Devices)
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Это устройство",
                                style = AltType.Body.copy(fontWeight = FontWeight.Medium),
                                color = InkMain,
                                maxLines = 2,
                            )
                            Text(
                                "Android · в сети",
                                style = AltType.Caption,
                                color = InkSecondary,
                                maxLines = 2,
                            )
                        }
                        Icon(Icons.Rounded.Check, contentDescription = "Текущее", tint = palette.accent, modifier = Modifier.size(18.dp))
                    }
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    if (devicesBusy) {
                        Box(modifier = Modifier.fillMaxWidth().padding(18.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                        }
                    } else if (devices.any { !it.isCurrent }) {
                        Column(modifier = Modifier.fillMaxWidth().heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                            devices.filter { !it.isCurrent }.forEach { d ->
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    SectionIcon(Icons.Rounded.Devices)
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            d.device.ifEmpty { "Устройство" },
                                            style = AltType.Body.copy(fontWeight = FontWeight.Medium),
                                            color = InkMain,
                                            maxLines = 2,
                                        )
                                        Text(
                                            listOf(d.os, d.city, d.onlineLabel).filter { it.isNotBlank() }.joinToString(" · "),
                                            style = AltType.Caption,
                                            color = InkSecondary,
                                            maxLines = 2,
                                        )
                                    }
                                }
                                HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                            }
                        }
                    }
                    if (devicesMsg.isNotEmpty() && devices.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(devicesMsg, style = AltType.Caption, color = palette.accent)
                    }
                    Spacer(Modifier.height(12.dp))
                    // Подключение нового устройства: QR камерой / галерея / 6-значный код
                    Button(
                        onClick = {
                            linkOpen = true
                            linkCode = ""
                            linkMsg = ""
                            linkConfirmed = false
                            linkBusy = false
                            linkScanning = false
                        },
                        enabled = !devicesBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth().height(46.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Add,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Подключить устройство", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            devicesBusy = true
                            devicesMsg = ""
                            scope.launch {
                                try {
                                    val (resp, ok) = repository.terminateOtherSessions()
                                    devicesMsg = if (ok) {
                                        val n = resp?.optInt("terminated", 0) ?: 0
                                        if (n > 0) "Завершено сеансов: $n" else "Других сеансов нет"
                                    } else "Не удалось завершить сеансы"
                                    devices = repository.devices()
                                } catch (_: Exception) {
                                    devicesMsg = "Нет связи с сервером"
                                }
                                devicesBusy = false
                            }
                        },
                        enabled = !devicesBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 50.dp),
                    ) {
                        Text(
                            "Завершить все остальные сеансы",
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    // Подключить устройство: сканер QR камерой (CameraX + ML Kit), скриншот из галереи, код вручную
    if (linkOpen) {
        Dialog(onDismissRequest = { if (!linkBusy) { linkScanning = false; linkOpen = false } }) {
            Surface(shape = RoundedCornerShape(20.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (linkScanning) "Сканирование QR-кода" else "Подключить устройство",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkMain,
                            modifier = Modifier.weight(1f),
                        )
                        IconButtonSmall({ if (!linkBusy) { linkScanning = false; linkOpen = false } })
                    }
                    Spacer(Modifier.height(6.dp))

                    if (linkScanning) {
                        // Живая камера: навели на QR-код с экрана входа нового устройства — сразу подтверждаем.
                        Text(
                            "Наведите камеру на QR-код с экрана входа нового устройства (altsvyaz://link?code=…).",
                            style = AltType.Caption,
                            color = InkSecondary,
                        )
                        Spacer(Modifier.height(10.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(290.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF0B0F17)),
                            contentAlignment = Alignment.Center,
                        ) {
                            ru.neurorodion.altsvyaz.ui.components.QrCameraScanner(
                                modifier = Modifier.fillMaxSize(),
                                onDetected = { code -> askLinkCode(code) },
                                onPermissionDenied = {
                                    linkScanning = false
                                    linkMsg = "Без разрешения на камеру сканирование недоступно — введите код вручную или выберите скриншот."
                                },
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "При наведении на QR-код вход на новом устройстве подтвердится автоматически.",
                            style = AltType.Caption,
                            color = InkTertiary,
                        )
                        Spacer(Modifier.height(10.dp))
                        TextButton(
                            onClick = { linkScanning = false },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Ввести код вручную", color = palette.accent, fontWeight = FontWeight.SemiBold)
                        }
                    } else if (linkConfirmed) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "✓ Устройство подключено",
                                style = AltType.Body.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFF16A34A),
                            )
                        }
                        Text(
                            linkMsg.ifEmpty { "Новое устройство войдёт в аккаунт автоматически." },
                            style = AltType.Caption,
                            color = InkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { linkOpen = false },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                        ) {
                            Text("Готово", color = Color.White, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Text(
                            "Отсканируйте QR-код с экрана входа на новом устройстве (АльтСвязь или сайт) или введите 6-значный код вручную. Код действует 3 минуты.",
                            style = AltType.Caption,
                            color = InkSecondary,
                        )
                        Spacer(Modifier.height(12.dp))
                        // 1) Сканер камерой
                        Button(
                            onClick = { linkScanning = true; linkMsg = "" },
                            enabled = !linkBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
                        ) {
                            Text(
                                "📷 Сканировать QR-код камерой",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        // 2) Скриншот QR из галереи
                        Button(
                            onClick = { linkQrGalleryLauncher.launch("image/*") },
                            enabled = !linkBusy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = SearchBg, contentColor = InkMain),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp),
                        ) {
                            Text(
                                "🖼 Выбрать скриншот QR из галереи",
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        // 3) Ручной ввод 6-значного кода
                        OutlinedTextField(
                            value = linkCode,
                            onValueChange = { v -> linkCode = v.filter { it.isDigit() }.take(6); linkMsg = "" },
                            label = { Text("6-значный код с нового устройства") },
                            placeholder = { Text("например, 482913") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        if (linkBusy) {
                            Box(modifier = Modifier.fillMaxWidth().padding(10.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = palette.accent, modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                            }
                        } else {
                            Button(
                                onClick = { confirmLinkCode(linkCode) },
                                enabled = linkCode.length == 6,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                modifier = Modifier.fillMaxWidth().height(46.dp),
                            ) {
                                Text("✓ Подтвердить подключение", color = Color.White, fontWeight = FontWeight.SemiBold)
                            }
                        }
                        if (linkMsg.isNotBlank()) {
                            Spacer(Modifier.height(8.dp))
                            Text(linkMsg, style = AltType.Caption, color = palette.accent)
                        }
                    }
                }
            }
        }
    }

    // Диалог подтверждения входа на новом устройстве (после сканирования QR входа).
    if (linkAskCode.isNotBlank()) {
        AlertDialog(
            onDismissRequest = { linkAskCode = "" },
            containerColor = Paper,
            shape = RoundedCornerShape(20.dp),
            title = { Text("Разрешить вход на новом устройстве?", color = InkMain, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Кто-то пытается войти в ваш аккаунт по QR-коду (код ${linkAskCode.chunked(3).joinToString(" ")}). " +
                        "Если это вы прямо сейчас открыли АльтСвязь на новом устройстве, нажмите «Подтвердить вход».",
                    color = InkSecondary,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val c = linkAskCode
                        linkAskCode = ""
                        confirmLinkCode(c)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                ) { Text("Подтвердить вход", color = Color.White, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = {
                TextButton(onClick = { linkAskCode = "" }) {
                    Text("Отмена", color = InkSecondary, fontWeight = FontWeight.SemiBold)
                }
            },
        )
    }

    // Избранное (личные заметки)
    if (favoritesOpen) {
        Dialog(onDismissRequest = { favoritesOpen = false }) {
            Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Избранное", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                    Text("Личные заметки", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    Spacer(Modifier.height(12.dp))
                    var notes by remember { mutableStateOf(session.favorites) }
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        placeholder = { Text("Например: номер телефона, важные мысли…", color = InkTertiary) },
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        maxLines = 8,
                        shape = RoundedCornerShape(14.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        TextButton(onClick = { favoritesOpen = false }, modifier = Modifier.weight(0.85f)) {
                            Text(
                                "Отмена",
                                color = InkSecondary,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = { session.favorites = notes; refreshNonce++; favoritesOpen = false },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1.15f),
                        ) {
                            Text(
                                "Сохранить",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }

    // Уведомления и звуки
    if (notifOpen) {
        var notificationsOn by remember { mutableStateOf(session.notificationsOn) }
        var soundsOn by remember { mutableStateOf(session.soundsOn) }
        LaunchedEffect(notifOpen) { pushEnabled = session.pushEnabled }
        Dialog(onDismissRequest = { notifOpen = false }) {
            Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Column(modifier = Modifier.padding(18.dp).verticalScroll(rememberScrollState())) {
                    Text("Уведомления и звуки", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                    Spacer(Modifier.height(12.dp))
                    ToggleRow(
                        label = "Уведомления",
                        subtitle = "Показывать бейдж и звук входящих",
                        checked = notificationsOn,
                        onCheckedChange = { notificationsOn = it; session.notificationsOn = it },
                    )
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    ToggleRow(
                        label = "Звуки сообщений",
                        subtitle = "Анимация и звук при входящих",
                        checked = soundsOn,
                        onCheckedChange = { soundsOn = it; session.soundsOn = it },
                    )
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (pushEnabled) { pushEnabled = false; session.pushEnabled = false; AltSvyazPushService.stop(context) } else enableBackgroundPush() }
                            .padding(horizontal = 4.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Мгновенные фоновые уведомления (прямой канал связи)",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = InkMain,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                if (pushEnabled)
                                    "Приходят, даже когда приложение закрыто. Разрешите работу в фоне без энергосбережения — особенно важно на Xiaomi, Honor, Huawei и Samsung."
                                else
                                    "Включите, чтобы получать сообщения, взаимные симпатии и ответы поддержки в любое время",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = pushEnabled,
                            onCheckedChange = { checked ->
                                if (checked) enableBackgroundPush()
                                else {
                                    pushEnabled = false
                                    session.pushEnabled = false
                                    AltSvyazPushService.stop(context)
                                }
                            },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = paletteAccent(),
                                uncheckedThumbColor = InkSecondary,
                                uncheckedTrackColor = InkSecondary.copy(0.20f),
                            ),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { notifOpen = false },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Готово", color = Color.White, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }

    // Оформление
    if (appearanceOpen) {
        AppearanceDialog(
            session = session,
            palette = palette,
            onDismiss = { appearanceOpen = false },
        )
    }

    // Данные и память
    if (dataOpen) {
        DataStorageDialog(
            context = context,
            palette = palette,
            onDismiss = { dataOpen = false },
        )
    }

    // Политика конфиденциальности
    if (policyOpen) {
        Dialog(onDismissRequest = { policyOpen = false }) {
            Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Column(modifier = Modifier.padding(20.dp).verticalScroll(rememberScrollState())) {
                    Text("Политика конфиденциальности", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "АльтСвязь — нативный мессенджер. Мы не передаём ваши личные сообщения третьим лицам: все сообщения защищены шифрованием AES-256-GCM и передаются по TLS.\n\nДанные: номер телефона и @username, фото профиля, статус и заряд батареи (по вашему выбору). Данные используются только для работы приложения.\n\nХранение: все локальные данные хранятся на устройстве; сервер хранит только необходимые метаданные для доставки сообщений.\n\nВы можете удалить аккаунт в разделе «Конфиденциальность и безопасность». Это необратимо.\n\nВозрастная категория: 18+",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                        lineHeight = 20.sp,
                    )
                    Spacer(Modifier.height(12.dp))
                    TextButton(onClick = { policyOpen = false }, modifier = Modifier.fillMaxWidth()) {
                        Text("Закрыть", color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // ===== Диалог настройки 4-значного ПИН-кода =====
    if (pinDialogOpen) {
        PinSetupDialog(
            title = if (pinDialogForBiometric) "Задайте ПИН-код для биометрии" else "Задайте код-пароль на вход",
            subtitle = "Код из 4 цифр. Он проверяется при каждом запуске приложения.",
            onConfirm = { pin ->
                val ok = session.setPin(pin)
                if (ok) {
                    session.biometricEnabled = biometricEnabled && biometricAvailable
                    if (!biometricAvailable) biometricEnabled = false
                    pinEnabled = true
                    pinDialogOpen = false
                }
                ok
            },
            onDismiss = { pinDialogOpen = false },
        )
    }

    // Подтверждение выхода
    if (logoutConfirm) {
        AlertDialog(
            onDismissRequest = { logoutConfirm = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Выйти из аккаунта?", color = InkMain) },
            text = { Text("Вы выйдете из аккаунта на этом устройстве. Данные не удаляются.") },
            confirmButton = {
                TextButton(onClick = { logoutConfirm = false; onLogout() }) {
                    Text("Выйти", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { logoutConfirm = false }) { Text("Отмена", color = InkSecondary) }
            },
            containerColor = Paper,
        )
    }
}

// ===== Компоненты =====

@Composable
private fun SettingsSectionLabel(text: String) {
    Text(
        text,
        style = AltType.SectionLabel,
        color = InkSecondary,
        modifier = Modifier.fillMaxWidth().padding(start = 28.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
    )
}

@Composable
private fun SectionIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .background(RoyalBlue.copy(alpha = 0.10f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun SectionCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(
        color = Paper,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = Hairline,
        thickness = 0.5.dp,
        modifier = Modifier.padding(start = 60.dp),
    )
}

@Composable
private fun SettingsRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String = "",
    subtitleAccent: Boolean = false,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = AltType.Body,
                color = InkMain,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(1.dp))
                Text(
                    subtitle,
                    style = AltType.Caption,
                    color = if (subtitleAccent) RoyalBlue else InkTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(4.dp))
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun ToggleRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().clickable { onCheckedChange(!checked) }.padding(horizontal = 4.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = InkMain)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = paletteAccent(),
                uncheckedThumbColor = InkSecondary,
                uncheckedTrackColor = InkSecondary.copy(0.20f),
            ),
        )
    }
}

@Composable
private fun ProPrivacyToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    proBadge: Boolean,
    accent: Color,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggle() }
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SectionIcon(icon)
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = AltType.Body,
                    color = InkMain,
                    maxLines = 3,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (proBadge) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .background(accent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "PRO",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                        )
                    }
                }
            }
            Text(subtitle, style = AltType.Caption, color = InkSecondary)
        }
        Spacer(Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = androidx.compose.material3.SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = accent,
            ),
        )
    }
}

private fun paletteAccent() = paletteFor(AltThemeState.mode).accent

@Composable
private fun AddAccountDialog(
    session: Session,
    repository: NetworkRepository,
    palette: ru.neurorodion.altsvyaz.ui.theme.AltPalette,
    onDismiss: () -> Unit,
    onAdded: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var u by remember { mutableStateOf("") }
    var d by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Добавить аккаунт", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain, modifier = Modifier.weight(1f))
                    IconButtonSmall(onDismiss)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = u,
                    onValueChange = { u = it.removePrefix("@").trim().lowercase() },
                    label = { Text("@username") },
                    placeholder = { Text("например: my_account", color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = d,
                    onValueChange = { d = it },
                    label = { Text("Имя") },
                    placeholder = { Text("Как хотите, чтобы вас называли", color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Пароль") },
                    placeholder = { Text("минимум 4 символа", color = InkTertiary) },
                    singleLine = true,
                    visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButtonSmall(onClick = { showPass = !showPass }, icon = if (showPass) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, contentDescription = if (showPass) "Скрыть пароль" else "Показать пароль")
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(error, color = Color(0xFFDC2626), style = MaterialTheme.typography.bodySmall)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, enabled = !busy, modifier = Modifier.weight(1f)) {
                        Text("Отмена", color = InkSecondary, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = {
                            val normalized = u.trim()
                            if (normalized.length < 3) {
                                error = "Имя пользователя должно быть не короче 3 символов"
                                return@Button
                            }
                            if (password.length < 4) {
                                error = "Пароль минимум 4 символа"
                                return@Button
                            }
                            busy = true
                            error = ""
                            scope.launch {
                                try {
                                    val (obj, ok) = repository.authQuick(normalized, password, d.trim())
                                    if (ok && obj != null) {
                                        val uName = Json.get(obj, "username").ifEmpty { normalized }
                                        val dn = Json.get(obj, "display_name").ifEmpty { uName }
                                        val token = Json.get(obj, "session_token")
                                        val uk = Json.get(obj, "user_key")
                                        val serverAvatar = Json.get(obj, "avatar_b64")
                                            .ifEmpty { Json.get(obj, "avatar_url") }
                                            .ifEmpty { Json.get(obj, "avatar") }
                                        var avatarPath = ""
                                        if (serverAvatar.isNotEmpty()) {
                                            val clean = if (serverAvatar.startsWith("data:") && serverAvatar.contains(","))
                                                serverAvatar.substringAfter(",").trim() else serverAvatar.trim()
                                            try {
                                                avatarPath = session.saveAvatarBytesFor(uName, Base64.decode(clean, Base64.DEFAULT))
                                            } catch (_: Exception) { avatarPath = "" }
                                        }
                                        val acc = Account(
                                            userId = uk,
                                            username = uName,
                                            displayName = dn,
                                            token = token,
                                            avatarPath = avatarPath,
                                            avatarB64 = if (serverAvatar.isNotEmpty())
                                                serverAvatar.substringAfter(",").trim() else "",
                                            isVerified = Json.bool(obj, "is_verified") || Json.bool(obj, "verified"),
                                            isCreator = Json.bool(obj, "is_creator"),
                                            isPro = Json.bool(obj, "is_pro"),
                                            recoveryCode = Json.get(obj, "recovery_code"),
                                        )
                                        if (session.addAccount(acc)) {
                                            busy = false
                                            onAdded()
                                        } else {
                                            busy = false
                                            error = "Аккаунт с таким @username уже добавлен"
                                        }
                                    } else {
                                        busy = false
                                        error = Json.get(obj, "error").ifEmpty { "Ошибка входа" }
                                    }
                                } catch (e: Exception) {
                                    busy = false
                                    error = "Нет связи с сервером"
                                }
                            }
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.weight(1f),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                        } else {
                            Text("Добавить", color = Color.White, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IconButtonSmall(
    onClick: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector = Icons.Rounded.Close,
    contentDescription: String = "Закрыть",
) {
    Box(
        modifier = Modifier.size(40.dp).clickable { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = InkSecondary, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun AppearanceDialog(
    session: Session,
    palette: ru.neurorodion.altsvyaz.ui.theme.AltPalette,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableStateOf(session.fontScale) }
    var dark by remember { mutableStateOf(session.darkTheme) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Закреплённый сверху заголовок и живой предпросмотр мини-диалога:
                // при выборе фона или цвета пузырей предпросмотр меняется мгновенно и всегда виден.
                Text(
                    "Оформление",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = InkMain,
                    modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 18.dp),
                )
                Spacer(Modifier.height(10.dp))
                ChatPreviewCard(modifier = Modifier.padding(horizontal = 18.dp))
                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = Hairline, thickness = 0.5.dp)

                // Прокручиваемая часть настроек; кнопка «Готово» закреплена снизу и не уезжает.
                Column(
                    modifier = Modifier
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(start = 18.dp, end = 18.dp, top = 12.dp),
                ) {
                Spacer(Modifier.height(2.dp))
                Text("ТЕМА", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            dark = !dark
                            session.darkTheme = dark
                            AltThemeState.dark = dark
                        }
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (dark) "Тёмная тема" else "Светлая тема",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = InkMain,
                        )
                        Text(
                            if (dark) "Фон #0B0F17, карточки #151B26" else "Светлый фон и белые карточки",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                    }
                    Switch(
                        checked = dark,
                        onCheckedChange = {
                            dark = it
                            session.darkTheme = it
                            AltThemeState.dark = it
                        },
                        colors = androidx.compose.material3.SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = palette.accent,
                        ),
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text("ОСНОВНОЙ ЦВЕТ", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AllAltPalettes.forEach { p ->
                        val selected = AltThemeState.mode == p.key
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(p.gradientStart, p.gradientEnd)))
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) InkMain else Hairline,
                                        shape = CircleShape,
                                    )
                                    .clickable {
                                        AltThemeState.mode = p.key
                                        session.themeMode = p.key
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Rounded.Check,
                                        contentDescription = "Выбран",
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                p.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (selected) InkMain else InkSecondary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Text("РАЗМЕР ТЕКСТА", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val options = listOf(0.88f to "Мелкий", 1.0f to "Средний", 1.18f to "Крупный")
                    options.forEach { (value, label) ->
                        val selected = scale == value
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .background(
                                    if (selected) palette.accent else Paper,
                                    RoundedCornerShape(12.dp),
                                )
                                .border(1.dp, if (selected) palette.accent else Hairline, RoundedCornerShape(12.dp))
                                .clickable {
                                    scale = value
                                    session.fontScale = value
                                    AltThemeState.fontScale = value
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) Color.White else InkMain,
                                fontSize = (14 * value).sp,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(18.dp))
                ChatAppearanceSection(
                    context = androidx.compose.ui.platform.LocalContext.current,
                    accent = palette.accent,
                )
                Spacer(Modifier.height(12.dp))
                }
                HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                // Кнопка «Готово» закреплена снизу экрана и не уезжает при прокрутке.
                Button(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
                ) { Text("Готово", color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
        }
    }
}

/** Живой предпросмотр мини-диалога: мгновенно отражает выбранный фон и цвет пузырей. */
@Composable
private fun ChatPreviewCard(modifier: Modifier = Modifier) {
    val bgTheme = PrefsManager.bgTheme
    val currentTheme = PrefsManager.currentTheme()
    val bubbleColor = Color(PrefsManager.bubbleColorArgb())
    val photoPath = PrefsManager.bgPhotoPath
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(118.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(chatPreviewBrush(currentTheme, photoPath)),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
                Text(
                    "Привет! Как дела?",
                    fontSize = 14.sp,
                    color = if (bgTheme == 4) Color(0xFF0F172A) else Color(0xFF0F172A),
                )
            }
            Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(bubbleColor)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text("Всё отлично, спасибо!", fontSize = 14.sp, color = Color.White)
                }
            }
        }
    }
}

/**
 * «Оформление чатов» с живым предпросмотром мини-диалога сверху:
 *  - Фон / обои чатов: 5 готовых тем + «Выбрать фото из галереи» (GetContent);
 *  - Цвет своих сообщений: Синий / Изумрудный / Индиго / Графит.
 * Выбор сохраняется в PrefsManager через .commit() и применяется во всех чатах сразу.
 */
@Composable
private fun ChatAppearanceSection(
    context: Context,
    accent: Color,
) {
    LaunchedEffect(Unit) { PrefsManager.init(context) }
    val bgTheme = PrefsManager.bgTheme
    val bubbleAccentKey = PrefsManager.bubbleAccentKey
    val photoPath = PrefsManager.bgPhotoPath

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val dir = File(context.filesDir, "chat_bg").apply { mkdirs() }
                val dest = File(dir, "chat_bg_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    dest.outputStream().use { out -> input.copyTo(out) }
                }
                PrefsManager.setBgPhoto(dest.absolutePath)
                Toast.makeText(context, "Обои чатов обновлены", Toast.LENGTH_SHORT).show()
            } catch (_: Exception) {
                Toast.makeText(context, "Не удалось выбрать фото", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text("ОФОРМЛЕНИЕ ЧАТОВ", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
        Spacer(Modifier.height(8.dp))

        Text("ФОН / ОБОИ ЧАТОВ", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
        Spacer(Modifier.height(6.dp))
        PrefsManager.bgThemes.forEach { theme ->
            val selected = photoPath.isBlank() && theme.id == bgTheme
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) accent.copy(alpha = 0.08f) else Color.Transparent)
                    .clickable { PrefsManager.selectBgTheme(theme.id) }
                    .padding(horizontal = 8.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(chatPreviewBrush(theme, "")),
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(theme.title, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = InkMain)
                    Text(theme.subtitle, fontSize = 12.sp, color = InkSecondary)
                }
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = "Выбран", tint = accent, modifier = Modifier.size(20.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        OutlinedButton(
            onClick = { try { galleryLauncher.launch("image/*") } catch (_: Exception) { } },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                if (photoPath.isNotBlank()) "Фото из галереи выбрано · заменить" else "Выбрать фото из галереи",
                color = accent,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
            )
        }

        Spacer(Modifier.height(12.dp))
        Text("ЦВЕТ СВОИХ СООБЩЕНИЙ", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrefsManager.bubbleAccents.forEach { item ->
                val selected = bubbleAccentKey == item.key
                val c = Color(android.graphics.Color.parseColor(item.hex))
                Column(
                    modifier = Modifier.weight(1f).clickable { PrefsManager.setBubbleAccent(item.key) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(c)
                            .border(if (selected) 2.5.dp else 1.dp, if (selected) InkMain else Hairline, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (selected) Icon(Icons.Rounded.Check, contentDescription = "Выбран", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        item.title,
                        fontSize = 11.sp,
                        color = if (selected) InkMain else InkSecondary,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Фон предпросмотра/чата для выбранной темы (0..4) или фото из галереи. */
@Composable
fun chatPreviewBrush(theme: PrefsManager.BgTheme, photoPath: String): Brush {
    if (photoPath.isNotBlank()) {
        val bmp = remember(photoPath) {
            try {
                android.graphics.BitmapFactory.decodeFile(photoPath)
            } catch (_: Exception) { null }
        }
        if (bmp != null) {
            return Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.35f))
            )
        }
    }
    return when (theme.id) {
        1 -> Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFFFFF)))
        2 -> Brush.linearGradient(listOf(Color(0xFFE3F2FF), Color(0xFFF4F8FF), Color(0xFFDCEBFF)))
        3 -> Brush.linearGradient(listOf(Color(0xFFE6F7F1), Color(0xFFF3FBF8), Color(0xFFD9F2E8)))
        4 -> Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
        else -> Brush.linearGradient(
            listOf(Color(0xFFEAF1FF), Color(0xFFF4F6FA), Color(0xFFE7EEFB), Color(0xFFF4F6FA))
        )
    }
}

@Composable
private fun DataStorageDialog(
    context: Context,
    palette: ru.neurorodion.altsvyaz.ui.theme.AltPalette,
    onDismiss: () -> Unit,
) {
    var size by remember { mutableStateOf(cacheSize(context)) }
    var cleaning by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(16.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Данные и память", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Размер кэша приложения: ${formatBytes(size)}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = InkMain,
                )
                Text(
                    "Файлы кэша передержим, если приложение не будет пользоваться хранилищем длительно.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    modifier = Modifier.padding(top = 4.dp),
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        cleaning = true
                        clearCache(context)
                        size = 0L
                        cleaning = false
                    },
                    enabled = !cleaning && size > 0,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        if (cleaning) "Очищаю…" else "Очистить кэш",
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Закрыть", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

// ===== Утилиты =====

private fun cacheSize(context: Context): Long = context.cacheDir.totalSize()

private fun clearCache(context: Context) {
    context.cacheDir.deleteRecursively()
}

@Composable
private fun PinSetupDialog(
    title: String,
    subtitle: String,
    onConfirm: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var step by remember { mutableStateOf(1) }
    var error by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Paper,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        ) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🔒", fontSize = 26.sp)
                Spacer(Modifier.height(6.dp))
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = InkMain, textAlign = TextAlign.Center)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = InkSecondary, textAlign = TextAlign.Center)
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = if (step == 1) first else second,
                    onValueChange = {
                        if (step == 1) first = it else second = it
                        error = ""
                    },
                    placeholder = { Text(if (step == 1) "Введите 4 цифры" else "Повторите 4 цифры", color = InkTertiary) },
                    singleLine = true,
                    isError = error.isNotEmpty(),
                    maxLines = 1,
                    textStyle = MaterialTheme.typography.headlineMedium,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                )
                if (error.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(error, style = MaterialTheme.typography.bodySmall, color = Error, textAlign = TextAlign.Center)
                }
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = {
                        val current = if (step == 1) first else second
                        if (current.length != 4 || !current.all { it.isDigit() }) {
                            error = "Нужны ровно 4 цифры"
                            return@Button
                        }
                        if (step == 1) {
                            step = 2
                        } else {
                            if (first != second) {
                                error = "Коды не совпадают"
                                second = ""
                                step = 1
                                first = ""
                                return@Button
                            }
                            val ok = onConfirm(first)
                            if (ok) { /* замкнут вызывающим хозяином */ }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (step == 1) "Продолжить" else "Сохранить", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                    Text("Отмена", color = InkSecondary)
                }
            }
        }
    }
}

private fun File.totalSize(): Long = when {
    isFile -> length()
    isDirectory -> listFiles()?.sumOf { it.totalSize() } ?: 0L
    else -> 0L
}

private fun formatBytes(bytes: Long): String = when {
    bytes < 1024 -> "$bytes Б"
    bytes < 1024 * 1024 -> "${bytes / 1024} КБ"
    else -> "${bytes / (1024.0 * 1024.0)} МБ"
}
