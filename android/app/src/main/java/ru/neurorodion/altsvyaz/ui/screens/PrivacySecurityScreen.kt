package ru.neurorodion.altsvyaz.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.BuildConfig
import ru.neurorodion.altsvyaz.data.CryptoE2EE
import ru.neurorodion.altsvyaz.data.DeviceInfo
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.paletteFor

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PrivacySecurityScreen(
    session: Session,
    repository: NetworkRepository,
    onClose: () -> Unit,
    onDeleted: () -> Unit = {},
) {
    val palette = paletteFor(AltThemeState.mode)

    var pinCode by remember { mutableStateOf(session.pinCode) }
    var autoDeleteHours by remember { mutableStateOf(session.autoDeleteHours) }
    var focusMode by remember { mutableStateOf(session.focusMode) }
    var showBattery by remember { mutableStateOf(session.showBattery) }
    var profilePhotoVisible by remember { mutableStateOf(session.profilePhotoVisible) }

    var pinDialogOpen by remember { mutableStateOf(false) }
    var autoDeleteOpen by remember { mutableStateOf(false) }
    var blockedOpen by remember { mutableStateOf(false) }
    var devicesOpen by remember { mutableStateOf(false) }
    var deleteConfirm by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = Paper,
        topBar = {
            TopAppBar(
                title = { Text("Конфиденциальность и безопасность", style = MaterialTheme.typography.titleLarge, color = InkMain) },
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
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 28.dp),
        ) {
            // ---------- Инженерный блок «Безопасность и защита» ----------
            item {
                val ctx = LocalContext.current
                val clipboard = LocalClipboardManager.current
                val rawFp = remember(session.userKey) {
                    try {
                        CryptoE2EE.ensureKeys(ctx, session.userKey)
                        CryptoE2EE.deviceFingerprint(ctx, session.userKey)
                    } catch (_: Exception) { "" }
                }.uppercase().replace(" ", "").replace("-", "")
                val fpGroups = if (rawFp.isBlank()) "—" else rawFp.chunked(4).take(4).joinToString(" ")
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                    SectionLabel("Безопасность и защита")
                    SectionCard {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                            Text(
                                "ОТПЕЧАТОК КЛЮЧА УСТРОЙСТВА",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkTertiary,
                                letterSpacing = 0.8.sp,
                            )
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
                                        Toast.makeText(ctx, "Отпечаток скопирован", Toast.LENGTH_SHORT).show()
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
                        }
                        HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            SecureParamRow("Протокол", "ECDH P-256 + AES-256-GCM")
                            HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                            SecureParamRow("Резервная копия", "PBKDF2-SHA256")
                            HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                            SecureParamRow("Антифрод-фильтр", if (session.antiScamEnabled) "Включён" else "Выключен")
                            HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                            SecureParamRow("Код-пароль на вход", if (session.pinEnabled) "Включён" else "Выключен")
                        }
                    }
                }
            }

            // ---------- Безопасность ----------
            item {
                SectionLabel("Безопасность")
                SectionCard {
                    // Блокировка код-паролем
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { pinDialogOpen = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp).background(palette.accent.copy(0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Блокировка код-паролем", fontWeight = FontWeight.SemiBold, color = InkMain)
                            Text(
                                if (pinCode.isNotEmpty()) "PIN включён · ${"•".repeat(pinCode.length)}" else "Не задан — нужен для входа в приложение",
                                style = MaterialTheme.typography.bodySmall, color = InkSecondary,
                            )
                        }
                    }
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)

                    // Автоудаление сообщений
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { autoDeleteOpen = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp).background(palette.accent.copy(0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Timer, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Автоудаление сообщений", fontWeight = FontWeight.SemiBold, color = InkMain)
                            Text(autoDeleteLabel(autoDeleteHours), style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                    }
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)

                    // Активные устройства
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { devicesOpen = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp).background(palette.accent.copy(0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Apps, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Активные устройства", fontWeight = FontWeight.SemiBold, color = InkMain)
                            Text("Текущее устройство и другие сеансы", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(20.dp))
                    }
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)

                    // Заблокированные пользователи
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { blockedOpen = true }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp).background(palette.accent.copy(0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Block, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Заблокированные пользователи", fontWeight = FontWeight.SemiBold, color = InkMain)
                            Text("Пока никого не заблокировано", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                    }
                }
            }

            // ---------- Конфиденциальность ----------
            item {
                SectionLabel("Конфиденциальность")
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            showBattery = !showBattery
                            session.showBattery = showBattery
                        }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp).background(palette.accent.copy(0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.BatteryFull, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Статус и заряд батареи", fontWeight = FontWeight.SemiBold, color = InkMain)
                            Text("Собеседники видят ваш статус и %", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Switch(checked = showBattery, onCheckedChange = {
                            showBattery = it; session.showBattery = it
                        })
                    }
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            profilePhotoVisible = !profilePhotoVisible
                            session.profilePhotoVisible = profilePhotoVisible
                        }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp).background(palette.accent.copy(0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Camera, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Фото профиля", fontWeight = FontWeight.SemiBold, color = InkMain)
                            Text("Собеседники видят ваше фото", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Switch(checked = profilePhotoVisible, onCheckedChange = {
                            profilePhotoVisible = it; session.profilePhotoVisible = it
                        })
                    }
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp)

                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            focusMode = !focusMode
                            session.focusMode = focusMode
                        }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.size(40.dp).background(palette.accent.copy(0.12f), RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.TouchApp, contentDescription = null, tint = palette.accent, modifier = Modifier.size(21.dp))
                        }
                        Spacer(Modifier.size(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Режим Фокуса (Тихий час)", fontWeight = FontWeight.SemiBold, color = InkMain)
                            Text("В тихом часе уведомления молчат", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                        }
                        Switch(checked = focusMode, onCheckedChange = {
                            focusMode = it; session.focusMode = it
                        })
                    }
                }
            }

            // ---------- Версия + Удалить аккаунт ----------
            item {
                Text(
                    "АльтСвязь · версия ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkTertiary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 8.dp),
                )
                Surface(
                    color = Color(0xFFFEF2F2),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).clickable { deleteConfirm = true },
                    border = BorderStroke(0.5.dp, Color(0xFFFECDD3)),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.size(10.dp))
                        Text("Удалить мой аккаунт", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // ---------- PIN диалог ----------
    if (pinDialogOpen) {
        PinDialog(
            initial = pinCode,
            palette = palette,
            onDismiss = { pinDialogOpen = false },
            onSave = { pin ->
                pinCode = pin
                session.pinCode = pin
                pinDialogOpen = false
            },
        )
    }

    // ---------- Автоудаление диалог ----------
    if (autoDeleteOpen) {
        AutoDeleteDialog(
            current = autoDeleteHours,
            palette = palette,
            onDismiss = { autoDeleteOpen = false },
            onSelect = { h ->
                autoDeleteHours = h
                session.autoDeleteHours = h
                autoDeleteOpen = false
            },
        )
    }

    // ---------- Активные устройства ----------
    if (devicesOpen) {
        ActiveDevicesDialog(
            session = session,
            repository = repository,
            palette = palette,
            onDismiss = { devicesOpen = false },
        )
    }

    // ---------- Заблокированные (пустой список) ----------
    if (blockedOpen) {
        Dialog(onDismissRequest = { blockedOpen = false }) {
            Surface(shape = RoundedCornerShape(22.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Заблокированные пользователи", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        "Пока никого не заблокировано. Когда вы заблокируете пользователя, он появится здесь.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { blockedOpen = false },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Закрыть", color = Color.White) }
                }
            }
        }
    }

    // ---------- Подтверждение удаления аккаунта ----------
    if (deleteConfirm) {
        AlertDialog(
            onDismissRequest = { deleteConfirm = false },
            shape = RoundedCornerShape(20.dp),
            title = { Text("Удалить аккаунт?", color = InkMain) },
            text = { Text("Вся история и настройки будут удалены с устройства. Действие необратимо. Требуется подтверждение модерации RuStore.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteConfirm = false
                    onDeleted()
                }) {
                    Text("Удалить", color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirm = false }) { Text("Отмена", color = InkSecondary) }
            },
            containerColor = Paper,
        )
    }
}

private fun autoDeleteLabel(hours: Int): String = when (hours) {
    0 -> "Выключено"
    24 -> "24 часа"
    168 -> "7 дней"
    else -> "$hours ч"
}

@Composable
private fun ActiveDevicesDialog(
    session: Session,
    repository: NetworkRepository,
    palette: ru.neurorodion.altsvyaz.ui.theme.AltPalette,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var devices by remember { mutableStateOf<List<DeviceInfo>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val localModel = remember {
        try {
            (android.os.Build.MANUFACTURER.orEmpty().trim() + " " + android.os.Build.MODEL.orEmpty().trim()).trim()
                .ifEmpty { "Смартфон" }
        } catch (_: Exception) { "Смартфон" }
    }
    val localOs = remember {
        try { "Android " + android.os.Build.VERSION.RELEASE } catch (_: Exception) { "Android" }
    }

    fun localCurrent(): DeviceInfo = DeviceInfo(
        id = "current",
        device = localModel,
        os = localOs,
        lastSeenTs = System.currentTimeMillis() / 1000.0,
        isOnline = true,
        onlineLabel = "в сети",
        isCurrent = true,
        badge = "Это устройство",
    )

    suspend fun loadDevices() {
        loading = true
        error = ""
        try {
            val list = repository.devices()
            devices = if (list.isEmpty()) listOf(localCurrent()) else list
        } catch (_: Exception) {
            devices = listOf(localCurrent())
            error = "Нет связи с сервером — показано это устройство"
        }
        loading = false
    }

    LaunchedEffect(Unit) { loadDevices() }

    val others = devices.filter { !it.isCurrent }

    Dialog(onDismissRequest = { if (!busy) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Paper,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Активные устройства",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = InkMain,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { if (!busy) onDismiss() }) {
                        Icon(Icons.Rounded.ArrowBack, contentDescription = "Закрыть", tint = InkSecondary, modifier = Modifier.size(20.dp))
                    }
                }
                Text("Входы в ваш аккаунт АльтСвязь", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Spacer(Modifier.height(12.dp))

                if (loading) {
                    Box(Modifier.fillMaxWidth().padding(vertical = 24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(24.dp))
                    }
                } else {
                    devices.forEach { d ->
                        DeviceRow(d, palette)
                        Spacer(Modifier.height(10.dp))
                    }
                    if (error.isNotEmpty()) {
                        Text(error, color = InkTertiary, style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(8.dp))
                    }
                    if (others.isNotEmpty()) {
                        Button(
                            onClick = {
                                busy = true
                                scope.launch {
                                    try {
                                        val (resp, ok) = repository.terminateOtherSessions()
                                        if (ok) {
                                            loadDevices()
                                        } else {
                                            error = resp?.optString("error", "")?.ifBlank { null } ?: "Не удалось завершить сеансы"
                                        }
                                    } catch (_: Exception) {
                                        error = "Нет связи с сервером"
                                    }
                                    busy = false
                                }
                            },
                            enabled = !busy,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                "Завершить все остальные сеансы",
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                }
                TextButton(onClick = { if (!busy) onDismiss() }, modifier = Modifier.fillMaxWidth()) {
                    Text("Закрыть", color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DeviceRow(d: DeviceInfo, palette: ru.neurorodion.altsvyaz.ui.theme.AltPalette) {
    Surface(
        color = if (d.isCurrent) Color(0xFFECFDF5) else Color(0xFFF4F6F9),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(0.5.dp, if (d.isCurrent) Color(0xFFA7F3D0) else Hairline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Apps, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
                Spacer(Modifier.size(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(d.device.ifBlank { "Смартфон" }, fontWeight = FontWeight.SemiBold, color = InkMain, maxLines = 1)
                    if (d.os.isNotBlank()) {
                        Text(d.os, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                    }
                }
                if (d.isCurrent) {
                    Surface(color = Color(0xFF10B981), shape = RoundedCornerShape(999.dp)) {
                        Text(
                            d.badge.ifBlank { "Это устройство" },
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            val place = listOfNotNull(
                d.city.takeIf { it.isNotBlank() },
                d.ip.takeIf { it.isNotBlank() },
            ).joinToString(" · ")
            if (place.isNotBlank()) {
                Text(place, style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                Spacer(Modifier.height(2.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (d.isOnline) {
                    Box(modifier = Modifier.size(8.dp).background(Color(0xFF10B981), androidx.compose.foundation.shape.CircleShape))
                    Spacer(Modifier.size(5.dp))
                    Text("в сети", style = MaterialTheme.typography.bodySmall, color = Color(0xFF10B981), fontWeight = FontWeight.SemiBold)
                } else {
                    Text(
                        d.onlineLabel.ifBlank { formatDeviceLastSeen(d.lastSeenTs) },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
            }
        }
    }
}

private fun formatDeviceLastSeen(ts: Double): String {
    if (ts <= 0.0) return ""
    return try {
        val fmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
        "был(а) в " + fmt.format(java.util.Date((ts * 1000).toLong()))
    } catch (_: Exception) { "" }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        color = InkTertiary,
        modifier = Modifier.padding(start = 18.dp, top = 16.dp, bottom = 6.dp),
    )
}

@Composable
private fun SectionCard(content: @Composable () -> Unit) {
    Surface(
        color = Paper,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        border = BorderStroke(0.5.dp, Hairline),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            content()
        }
    }
}

@Composable
private fun PinDialog(
    initial: String,
    palette: ru.neurorodion.altsvyaz.ui.theme.AltPalette,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var value by remember { mutableStateOf(initial) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Блокировка код-паролем", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                Text(
                    "4-значный PIN для входа в приложение. Оставьте пустым, чтобы отключить.",
                    style = MaterialTheme.typography.bodySmall, color = InkSecondary, modifier = Modifier.padding(top = 6.dp),
                )
                Spacer(Modifier.height(14.dp))
                OutlinedTextField(
                    value = value,
                    onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) value = it },
                    label = { Text("PIN-код") },
                    placeholder = { Text("••••", color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    textStyle = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp, letterSpacing = 8.sp, textAlign = TextAlign.Center),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                        Text("Отмена", color = InkSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onSave(value) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        modifier = Modifier.weight(1f),
                    ) { Text("Сохранить", color = Color.White, fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}

@Composable
private fun AutoDeleteDialog(
    current: Int,
    palette: ru.neurorodion.altsvyaz.ui.theme.AltPalette,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit,
) {
    val options = listOf(0 to "Выкл.", 24 to "24 ч", 168 to "7 дн")

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(22.dp), color = Paper, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Автоудаление сообщений", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = InkMain)
                Spacer(Modifier.height(10.dp))
                options.forEach { (hours, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onSelect(hours) }.padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = current == hours, onClick = { onSelect(hours) })
                        Spacer(Modifier.size(10.dp))
                        Text(label, style = MaterialTheme.typography.bodyLarge, color = InkMain)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Button(onClick = onDismiss, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = palette.accent), modifier = Modifier.fillMaxWidth()) {
                    Text("Закрыть", color = Color.White)
                }
            }
        }
    }
}
