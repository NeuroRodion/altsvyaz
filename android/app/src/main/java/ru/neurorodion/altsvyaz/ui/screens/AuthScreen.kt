package ru.neurorodion.altsvyaz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONObject
import ru.neurorodion.altsvyaz.data.Account
import ru.neurorodion.altsvyaz.data.CryptoE2EE
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.components.BrandAvatar
import ru.neurorodion.altsvyaz.ui.components.BrandKind
import java.io.File

// Современный светлый дизайн входа (Telegram / iOS): фиксированная светлая палитра.
private val AuthBg = Color(0xFFF5F7FB)
private val AuthCard = Color(0xFFFFFFFF)
private val AuthInk = Color(0xFF0F172A)
private val AuthInkSecondary = Color(0xFF64748B)
private val AuthInkTertiary = Color(0xFF94A3B8)
private val AuthBorder = Color(0xFFDDE3EC)
private val AuthBlue = Color(0xFF1A6DFF)
private val AuthGreen = Color(0xFF10B981)
private val AuthRed = Color(0xFFDC2626)

private val NICK_REGEX = Regex("^[a-z0-9_.]{3,24}$")

/** Очистка @username: нижний регистр, без пробелов и ведущих «@», максимум 24 символа. */
private fun cleanUsername(raw: String): String =
    raw.lowercase().replace(Regex("\\s+"), "").removePrefix("@").take(24)

@Composable
fun AuthScreen(
    session: Session,
    repository: NetworkRepository,
    onSuccess: (username: String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var username by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var savedProfiles by remember { mutableStateOf(session.savedProfiles()) }

    // Живая подсказка по @username: "" | "checking" | "free" | "exists"
    var usernameCheck by remember { mutableStateOf("") }
    var existingName by remember { mutableStateOf("") }

    // Сброс пароля по резервному коду ALT-XXXX-XXXX
    var resetOpen by remember { mutableStateOf(false) }
    var recoveryCode by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var resetError by remember { mutableStateOf("") }
    var resetBusy by remember { mutableStateOf(false) }
    var resetDone by remember { mutableStateOf("") }
    var showResetPass by remember { mutableStateOf(false) }
    var lastRecoveryCode by remember { mutableStateOf("") }

    // Возрастной барьер 18+: ограничивает только раздел «Знакомства 18+».
    var ageInput by remember { mutableStateOf("") }

    // Вход по QR-коду (настоящая генерация QR + опрос link_poll каждые 2 сек)
    var qrOpen by remember { mutableStateOf(false) }
    var qrBusy by remember { mutableStateOf(false) }
    var qrCode by remember { mutableStateOf("") }
    var qrData by remember { mutableStateOf("") }
    var qrSecondsLeft by remember { mutableStateOf(0) }
    var qrStatus by remember { mutableStateOf("") }
    var qrNonce by remember { mutableStateOf(0) }

    // Восстановление ключа E2EE после QR-входа (пароль нужен только для расшифровки истории)
    var restorePromptOpen by remember { mutableStateOf(false) }
    var restoreAuthObj by remember { mutableStateOf<JSONObject?>(null) }
    var restorePass by remember { mutableStateOf("") }
    var restoreError by remember { mutableStateOf("") }
    var restoreBusy by remember { mutableStateOf(false) }

    // Ограничиваем только раздел «Знакомства 18+», не блокируя вход, чаты и настройки.
    // Для создателя ограничение не применяется.
    fun restrictDating() {
        if (session.isCreator) return
        session.isUnderageBlocked = true
        session.ageOk = true
    }

    // ---------- Живая проверка @username (свободен / вход в существующий аккаунт) ----------
    LaunchedEffect(username) {
        usernameCheck = ""
        existingName = ""
        val u = username.trim()
        if (!NICK_REGEX.matches(u)) return@LaunchedEffect
        usernameCheck = "checking"
        delay(350)
        try {
            val o = repository.checkUsername(u)
            if (o != null && o.optBoolean("ok", false)) {
                if (o.optBoolean("exists", false)) {
                    usernameCheck = "exists"
                    existingName = Json.get(o, "display_name")
                } else {
                    usernameCheck = "free"
                }
            } else {
                usernameCheck = ""
            }
        } catch (_: Exception) {
            usernameCheck = ""
        }
    }

    // ---------- Общая обработка успешного входа ----------
    fun persistSession(obj: JSONObject, fallbackUsername: String): String {
        val u = Json.get(obj, "username").ifEmpty { fallbackUsername }
        val dn = Json.get(obj, "display_name").ifEmpty { u }
        val token = Json.get(obj, "session_token").ifEmpty { Json.get(obj, "token") }
        val email = Json.get(obj, "email")
        val uk = Json.get(obj, "user_key")
        val isPro = obj.optBoolean("is_pro", false)
        val verified = obj.optBoolean("verified", false) || obj.optBoolean("is_verified", false)
        // Строго серверный флаг текущего пользователя (без локальных эвристик).
        val creator = obj.optBoolean("is_creator", false)
        val verifyCode = Json.get(obj, "verify_code")
        val recovery = Json.get(obj, "recovery_code")
        if (uk.isNotEmpty()) session.userKey = uk
        session.username = u
        session.displayName = dn
        if (email.isNotEmpty()) session.email = email
        if (token.isNotEmpty()) session.sessionToken = token
        session.profileIsPro = isPro
        session.isVerified = verified
        session.isCreator = creator
        if (creator) session.resetAgeBlockIfCreator()
        if (verifyCode.isNotEmpty()) session.verifyCode = verifyCode
        if (recovery.isNotEmpty()) session.recoveryCode = recovery
        lastRecoveryCode = recovery
        session.needsAutoVerify = obj.optBoolean("needs_auto_verify", false)
        // Аватар с сервера: если пустой — локальное фото не затираем, а доотправляем.
        val serverAvatar = Json.get(obj, "avatar_b64")
            .ifEmpty { Json.get(obj, "avatar_url") }
            .ifEmpty { Json.get(obj, "avatar") }
        val avatarUrlValue = Json.get(obj, "avatar_url").ifEmpty {
            if (serverAvatar.isNotEmpty()) "data:image/jpeg;base64,$serverAvatar" else ""
        }
        val needUpload = session.applyServerAvatar(serverAvatar)
        if (avatarUrlValue.isNotEmpty()) session.avatarUrl = avatarUrlValue
        session.onboarded = true
        // Немедленная фиксация на диск (commit) + запись в saved_profiles:
        // после перезагрузки телефона или закрытия приложения аккаунт не слетает.
        session.persistAccountOnDisk(
            token = session.sessionToken,
            userId = session.userKey,
            usernameValue = u,
            displayNameValue = dn,
            avatarUrlValue = session.avatarUrl,
            verified = verified,
            creator = creator,
        )
        session.syncCurrentAccount()
        if (needUpload.isNotEmpty()) {
            scope.launch {
                try { repository.uploadAvatar(needUpload) } catch (_: Exception) { }
            }
        }
        return session.userKey
    }

    /**
     * E2EE-ключ: если на сервере есть encrypted_key_backup — восстанавливаем
     * приватный ключ мастер-ключом из пароля (PBKDF2-SHA256 -> AES-256-GCM).
     * Если бэкапа нет — шифруем текущий ключ паролем и сохраняем через /api/e2ee/backup_key.
     */
    fun secureE2ee(uk: String, plainPassword: String, serverBackup: String): Boolean {
        if (plainPassword.isEmpty() || uk.isBlank()) return false
        return try {
            if (serverBackup.isNotEmpty()) {
                // Не затираем серверный бэкап, если расшифровать не удалось.
                CryptoE2EE.restoreKeyFromPasswordBackup(context, uk, plainPassword, serverBackup)
            } else {
                val blob = CryptoE2EE.createPasswordBackup(context, uk, plainPassword)
                if (blob != null) {
                    scope.launch {
                        try { repository.backupE2eeKey(blob) } catch (_: Exception) { }
                    }
                    true
                } else false
            }
        } catch (_: Exception) {
            false
        }
    }

    fun completeLogin(obj: JSONObject, fallbackUsername: String, plainPassword: String) {
        val serverBackup = Json.get(obj, "encrypted_key_backup")
        val uk = persistSession(obj, fallbackUsername)
        secureE2ee(uk, plainPassword, serverBackup)
        onSuccess(session.username)
    }

    // ---------- QR-вход ----------
    fun startQr() {
        qrBusy = true
        qrCode = ""
        qrData = ""
        qrSecondsLeft = 0
        qrStatus = "Создаём QR-код…"
        scope.launch {
            try {
                val o = repository.deviceLinkInit()
                if (o != null && o.optBoolean("ok", false)) {
                    val c = Json.get(o, "code")
                    val data = Json.get(o, "qr_data").ifEmpty { "altsvyaz://login?code=$c" }
                    qrCode = c
                    qrData = data
                    qrSecondsLeft = o.optInt("expires_in_seconds", 180).let { if (it <= 0) 180 else it }
                    qrStatus = "QR-код готов. Отсканируйте его камерой в АльтСвязь на телефоне, где вы уже вошли."
                } else {
                    qrStatus = Json.get(o, "error").ifEmpty { "Не удалось создать QR-код. Проверьте подключение к интернету." }
                }
            } catch (_: Exception) {
                qrStatus = "Нет связи с сервером"
            }
            qrBusy = false
        }
    }

    LaunchedEffect(qrOpen) {
        if (qrOpen) {
            startQr()
        } else {
            qrCode = ""
            qrData = ""
            qrStatus = ""
            qrSecondsLeft = 0
        }
    }

    // Опрос link_poll каждые 2 секунды, пока открыт QR-экран.
    LaunchedEffect(qrOpen, qrCode, qrNonce) {
        if (!qrOpen || qrCode.isEmpty()) return@LaunchedEffect
        val startedAt = System.currentTimeMillis()
        while (qrOpen && qrCode.isNotEmpty()) {
            val elapsed = ((System.currentTimeMillis() - startedAt) / 1000L).toInt()
            qrSecondsLeft = (180 - elapsed).coerceAtLeast(0)
            if (qrSecondsLeft <= 0) {
                qrStatus = "Срок действия QR-кода истёк. Нажмите «Обновить QR-код»."
                break
            }
            delay(2000)
            try {
                val o = repository.deviceLinkPoll(qrCode)
                if (o == null) continue
                val st = Json.get(o, "status")
                if (o.optBoolean("ok", false) && st == "confirmed" && Json.get(o, "session_token").isNotEmpty()) {
                    qrOpen = false
                    val backup = Json.get(o, "encrypted_key_backup")
                    if (backup.isNotEmpty()) {
                        // Сначала сохраняем сессию, затем просим пароль только для расшифровки ключа E2EE.
                        persistSession(o, "")
                        restoreAuthObj = o
                        restorePass = ""
                        restoreError = ""
                        restorePromptOpen = true
                    } else {
                        completeLogin(o, "", "")
                        onSuccess(session.username)
                    }
                    break
                }
                if (st == "expired" || st == "consumed" || st == "not_found") {
                    qrStatus = when (st) {
                        "expired" -> "Срок действия QR-кода истёк. Нажмите «Обновить QR-код»."
                        "consumed" -> "QR-код уже использован. Нажмите «Обновить QR-код»."
                        else -> "QR-код не найден. Нажмите «Обновить QR-код»."
                    }
                    break
                }
            } catch (_: Exception) { }
        }
    }

    // ---------- Экран входа ----------
    Surface(modifier = Modifier.fillMaxSize(), color = AuthBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            // Фирменная иконка АльтСвязь
            BrandAvatar(kind = BrandKind.CHANNEL, size = 76, modifier = Modifier.size(76.dp))
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Добро пожаловать в АльтСвязь",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = AuthInk,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Войдите по @username и паролю или отсканируйте QR-код",
                fontSize = 14.sp,
                color = AuthInkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp).fillMaxWidth(),
            )

            // Плашка реальной криптозащиты: PBKDF2-SHA256 для пароля + E2EE для переписки.
            Spacer(Modifier.height(12.dp))
            Surface(
                color = Color(0xFFECFDF3),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, AuthGreen.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "🛡️ Защита PBKDF2-SHA256 + сквозное шифрование E2EE активны",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF14532D),
                        textAlign = TextAlign.Center,
                    )
                }
            }

            // «Быстрый вход»: сохранённые на устройстве аккаунты (saved_profiles)
            if (savedProfiles.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Surface(
                    color = AuthCard,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, AuthBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                        Text(
                            text = "Быстрый вход",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = AuthInk,
                            modifier = Modifier.padding(start = 4.dp, bottom = 2.dp),
                        )
                        savedProfiles.forEachIndexed { idx, acc ->
                            SavedAccountRow(acc = acc, enabled = !busy) {
                                if (!busy) {
                                    error = ""
                                    val restored = session.quickLogin(acc.username)
                                    if (restored == null) {
                                        error = "Сохранённый аккаунт не найден"
                                        savedProfiles = session.savedProfiles()
                                    } else {
                                        busy = true
                                        scope.launch {
                                            val me = try { repository.syncMe() } catch (_: Exception) { null }
                                            val okMe = me != null && Json.bool(me, "ok")
                                            if (!okMe) {
                                                val err = Json.get(me, "error")
                                                if (err.isNotEmpty()) {
                                                    session.logout()
                                                    if (err.contains("не найден", ignoreCase = true) ||
                                                        err.contains("удал", ignoreCase = true)
                                                    ) {
                                                        session.removeSavedAccount(acc.username, acc.userId)
                                                    }
                                                    savedProfiles = session.savedProfiles()
                                                    busy = false
                                                    error = "Не удалось войти: $err"
                                                    return@launch
                                                }
                                            }
                                            busy = false
                                            onSuccess(session.username)
                                        }
                                    }
                                }
                            }
                            if (idx < savedProfiles.size - 1) {
                                HorizontalDivider(color = AuthBorder, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // Карточка формы: вкладки «Войти» / «Регистрация» (АльтСвязь 2.0.6)
            var authTab by remember { mutableStateOf(0) } // 0 — Войти, 1 — Регистрация
            var loginValue by remember { mutableStateOf("") }
            var regName by remember { mutableStateOf("") }
            var regUsername by remember { mutableStateOf("") }
            var regEmail by remember { mutableStateOf("") }

            Surface(
                color = AuthCard,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, AuthBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Вкладки «Войти» / «Регистрация»
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFEDF2FA))
                            .padding(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        listOf("Войти", "Регистрация").forEachIndexed { idx, label ->
                            val selected = authTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(if (selected) AuthBlue else Color.Transparent)
                                    .clickable(enabled = !busy) {
                                        authTab = idx
                                        error = ""
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    label,
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else AuthInkSecondary,
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(14.dp))

                    if (authTab == 0) {
                        // ===================== ВХОД (POST /api/auth/login) =====================
                        OutlinedTextField(
                            value = loginValue,
                            onValueChange = { loginValue = it; error = "" },
                            label = { Text("Email или @username") },
                            placeholder = { Text("например, ivan@mail.ru или ivan_dev") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; error = "" },
                            label = { Text("Пароль") },
                            placeholder = { Text("ваш пароль") },
                            singleLine = true,
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        if (showPass) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = if (showPass) "Скрыть пароль" else "Показать пароль",
                                        tint = AuthInkSecondary,
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = authFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        )

                        if (error.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(error, color = AuthRed, fontSize = 13.sp, modifier = Modifier.fillMaxWidth())
                        }

                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                error = ""
                                val login = loginValue.trim().removePrefix("@").trim()
                                if (login.isEmpty()) { error = "Введите email или @username"; return@Button }
                                if (password.length < 4) { error = "Пароль минимум 4 символа"; return@Button }
                                busy = true
                                scope.launch {
                                    try {
                                        val (obj, ok) = repository.authLogin(login, password)
                                        busy = false
                                        if (ok && obj != null) {
                                            session.ageOk = true
                                            completeLogin(obj, Json.get(obj, "username").ifEmpty { login }, password)
                                        } else {
                                            error = Json.get(obj, "error").ifEmpty { "Не удалось войти" }
                                        }
                                    } catch (_: Exception) {
                                        busy = false
                                        error = "Нет связи с сервером"
                                    }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AuthBlue, contentColor = Color.White),
                        ) {
                            if (busy) CircularProgressIndicator(
                                color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp),
                            ) else Text("Войти", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }

                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = {
                                resetOpen = true
                                resetError = ""
                                resetDone = ""
                                recoveryCode = ""
                                newPassword = ""
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, AuthBlue),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = AuthBlue),
                        ) {
                            Text(
                                "Забыли пароль? Войти по резервному коду",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                            )
                        }
                    } else {
                        // ===================== РЕГИСТРАЦИЯ (POST /api/auth/register) =====================
                        OutlinedTextField(
                            value = regName,
                            onValueChange = { regName = it.take(40); error = "" },
                            label = { Text("Имя") },
                            placeholder = { Text("как вас показывать в чате") },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            colors = authFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = regUsername,
                            onValueChange = { regUsername = cleanUsername(it); error = "" },
                            label = { Text("@username") },
                            placeholder = { Text("например, rodion_dev") },
                            singleLine = true,
                            isError = regUsername.isNotBlank() && !NICK_REGEX.matches(regUsername),
                            supportingText = {
                                if (regUsername.isNotBlank() && !NICK_REGEX.matches(regUsername)) {
                                    Text("3–24 символа: a-z, 0-9, _ или .", color = AuthRed, fontSize = 12.sp)
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = authFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = regEmail,
                            onValueChange = { regEmail = it.trim().lowercase(); error = "" },
                            label = { Text("Email") },
                            placeholder = { Text("name@example.com") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            shape = RoundedCornerShape(16.dp),
                            colors = authFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it; error = "" },
                            label = { Text("Пароль") },
                            placeholder = { Text("минимум 6 символов") },
                            singleLine = true,
                            isError = password.isNotEmpty() && password.length < 6,
                            trailingIcon = {
                                IconButton(onClick = { showPass = !showPass }) {
                                    Icon(
                                        if (showPass) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                        contentDescription = if (showPass) "Скрыть пароль" else "Показать пароль",
                                        tint = AuthInkSecondary,
                                    )
                                }
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = authFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                            visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = ageInput,
                            onValueChange = { v ->
                                ageInput = v.filter { it.isDigit() }.take(3)
                                error = ""
                            },
                            label = { Text("Возраст (18+)") },
                            placeholder = { Text("полных лет, например 21") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(16.dp),
                            colors = authFieldColors(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(6.dp))
                        // «Мне нет 18 лет» ограничивает только раздел «Знакомства 18+».
                        AgeChoiceButton(
                            title = "Мне нет 18 лет",
                            selected = false,
                            accent = AuthRed,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            restrictDating()
                        }

                        if (error.isNotBlank()) {
                            Spacer(Modifier.height(10.dp))
                            Text(error, color = AuthRed, fontSize = 13.sp, modifier = Modifier.fillMaxWidth())
                        }

                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = {
                                error = ""
                                val name = regName.trim()
                                val nick = cleanUsername(regUsername)
                                val mail = regEmail.trim().lowercase()
                                if (name.isEmpty()) { error = "Введите имя"; return@Button }
                                if (!NICK_REGEX.matches(nick)) {
                                    error = "Никнейм: 3–24 символа, латиница a-z, цифры 0-9, _ или ."
                                    return@Button
                                }
                                if (!mail.contains("@") || !mail.contains(".")) {
                                    error = "Введите корректный email"
                                    return@Button
                                }
                                if (password.length < 6) { error = "Пароль минимум 6 символов"; return@Button }
                                val enteredAge = ageInput.trim().toIntOrNull()
                                if (ageInput.isBlank() || enteredAge == null) {
                                    error = "Укажите возраст цифрами (полных лет, 18+)"
                                    return@Button
                                }
                                if (enteredAge < 18) { restrictDating() }
                                if (enteredAge > 120) { error = "Проверьте указанный возраст"; return@Button }
                                session.ageOk = true
                                busy = true
                                scope.launch {
                                    try {
                                        val (obj, ok) = repository.authRegister(name, nick, mail, password)
                                        busy = false
                                        if (ok && obj != null) {
                                            completeLogin(obj, nick, password)
                                        } else {
                                            error = Json.get(obj, "error").ifEmpty { "Не удалось зарегистрироваться" }
                                        }
                                    } catch (_: Exception) {
                                        busy = false
                                        error = "Нет связи с сервером"
                                    }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AuthBlue, contentColor = Color.White),
                        ) {
                            if (busy) CircularProgressIndicator(
                                color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp),
                            ) else Text("Зарегистрироваться", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        HorizontalDivider(color = AuthBorder, thickness = 1.dp, modifier = Modifier.weight(1f))
                        Text("или", color = AuthInkTertiary, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 10.dp))
                        HorizontalDivider(color = AuthBorder, thickness = 1.dp, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = { qrOpen = true },
                        enabled = !busy,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, AuthBlue),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AuthBlue),
                    ) {
                        Text("Войти по QR-коду", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Text(
                text = "Приложение строго 18+. Аккаунт, профиль, чаты и переписка сохраняются в облаке — после переустановки просто войдите снова.",
                fontSize = 12.sp,
                color = AuthInkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 14.dp, start = 8.dp, end = 8.dp).fillMaxWidth(),
            )
        }
    }

    // ---------- Диалог входа по QR-коду ----------
    if (qrOpen) {
        Dialog(onDismissRequest = { qrOpen = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = AuthCard,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Вход по QR-коду",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = AuthInk,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = { qrOpen = false }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = AuthInkSecondary)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    if (qrBusy) {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 40.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(color = AuthBlue, strokeWidth = 3.dp)
                        }
                    } else if (qrCode.isNotEmpty() && qrData.isNotEmpty()) {
                        QrCodeView(data = qrData, sizeDp = 260)
                        Spacer(Modifier.height(12.dp))
                        Column(
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF1F5FB)).padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Text("Как войти на этом устройстве:", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AuthInk)
                            Spacer(Modifier.height(4.dp))
                            Text("1. Возьмите телефон, где уже выполнен вход в АльтСвязь.", fontSize = 12.sp, color = AuthInkSecondary)
                            Text("2. Откройте Настройки → Устройства → «Подключить устройство».", fontSize = 12.sp, color = AuthInkSecondary)
                            Text("3. Наведите камеру на этот QR-код.", fontSize = 12.sp, color = AuthInkSecondary)
                            Text("4. На телефоне нажмите «Подтвердить вход» — вход произойдёт автоматически.", fontSize = 12.sp, color = AuthInkSecondary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "или введите код на телефоне:",
                            fontSize = 12.sp,
                            color = AuthInkSecondary,
                        )
                        Text(
                            qrCode.chunked(3).joinToString(" "),
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = AuthInk,
                            letterSpacing = 3.sp,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                        Text(
                            "Код действует ещё ${qrSecondsLeft / 60}:${(qrSecondsLeft % 60).toString().padStart(2, '0')}",
                            fontSize = 13.sp,
                            color = if (qrSecondsLeft <= 30) AuthRed else AuthBlue,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            qrStatus,
                            fontSize = 12.sp,
                            color = AuthInkSecondary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { qrNonce++; startQr() },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.5.dp, AuthBlue),
                        ) {
                            Text("Обновить QR-код", color = AuthBlue, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Text(
                            qrStatus.ifEmpty { "Не удалось создать QR-код" },
                            fontSize = 13.sp,
                            color = AuthInkSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 16.dp),
                        )
                        Button(
                            onClick = { qrNonce++; startQr() },
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AuthBlue, contentColor = Color.White),
                        ) {
                            Text("Повторить", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    // ---------- Восстановление ключа E2EE после QR-входа ----------
    if (restorePromptOpen) {
        val obj = restoreAuthObj
        Dialog(onDismissRequest = { /* нельзя закрыть случайно: выберите действие */ }) {
            Surface(shape = RoundedCornerShape(22.dp), color = AuthCard, modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp)) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text("История сообщений", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = AuthInk)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Введите пароль от аккаунта, чтобы восстановить ключ шифрования и сразу читать всю историю E2EE-чатов на этом устройстве.",
                        fontSize = 13.sp, color = AuthInkSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = restorePass,
                        onValueChange = { restorePass = it; restoreError = "" },
                        label = { Text("Пароль") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (restoreError.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(restoreError, color = AuthRed, fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            val o = obj ?: run { restorePromptOpen = false; onSuccess(session.username); return@Button }
                            val backup = Json.get(o, "encrypted_key_backup")
                            restoreBusy = true
                            restoreError = ""
                            try {
                                val ok = CryptoE2EE.restoreKeyFromPasswordBackup(
                                    context, session.userKey, restorePass, backup,
                                )
                                restoreBusy = false
                                if (ok) {
                                    restorePromptOpen = false
                                    restoreAuthObj = null
                                    onSuccess(session.username)
                                } else {
                                    restoreError = "Неверный пароль. Попробуйте ещё раз."
                                }
                            } catch (_: Exception) {
                                restoreBusy = false
                                restoreError = "Не удалось восстановить ключ"
                            }
                        },
                        enabled = !restoreBusy && restorePass.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = AuthBlue, contentColor = Color.White),
                    ) {
                        if (restoreBusy) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        else Text("Восстановить историю", fontWeight = FontWeight.SemiBold)
                    }
                    TextButton(
                        onClick = {
                            restorePromptOpen = false
                            restoreAuthObj = null
                            onSuccess(session.username)
                        },
                        enabled = !restoreBusy,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Пропустить (создать новый ключ)", color = AuthInkSecondary, fontSize = 13.sp)
                    }
                }
            }
        }
    }

    // ---------- Сброс забытого пароля по резервному коду ALT-XXXX-XXXX ----------
    if (resetOpen) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { if (!resetBusy) resetOpen = false },
            containerColor = AuthCard,
            title = {
                Text("Восстановление по резервному коду", color = AuthInk, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Забыли пароль? Укажите @username, резервный код ALT-XXXX-XXXX из раздела «Настройки → Профиль» и новый пароль. После смены войдите с новым паролем.",
                        color = AuthInkSecondary,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = cleanUsername(it) },
                        label = { Text("@username") },
                        placeholder = { Text("например, rodion_dev") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = recoveryCode,
                        onValueChange = { recoveryCode = it.uppercase().filter { ch -> ch.isLetterOrDigit() || ch == '-' }.take(12) },
                        label = { Text("Резервный код") },
                        placeholder = { Text("ALT-XXXX-XXXX") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = { newPassword = it },
                        label = { Text("Новый пароль") },
                        placeholder = { Text("минимум 4 символа") },
                        singleLine = true,
                        visualTransformation = if (showResetPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showResetPass = !showResetPass }) {
                                Icon(
                                    if (showResetPass) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (showResetPass) "Скрыть" else "Показать",
                                    tint = AuthInkSecondary,
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = authFieldColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (resetError.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(resetError, color = AuthRed, fontSize = 12.sp)
                    }
                    if (resetDone.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(resetDone, color = AuthGreen, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !resetBusy,
                    onClick = {
                        val nick = cleanUsername(username)
                        if (nick.length < 3) { resetError = "Введите @username"; return@TextButton }
                        if (recoveryCode.trim().length < 8) { resetError = "Введите резервный код ALT-XXXX-XXXX"; return@TextButton }
                        if (newPassword.length < 4) { resetError = "Пароль минимум 4 символа"; return@TextButton }
                        resetBusy = true
                        resetError = ""
                        scope.launch {
                            try {
                                val (resp, ok) = repository.resetPassword(nick, recoveryCode.trim(), newPassword)
                                if (ok) {
                                    resetDone = Json.get(resp, "note").ifEmpty { "Пароль изменён. Войдите с новым паролем." }
                                    password = newPassword
                                    resetError = ""
                                } else {
                                    resetError = Json.get(resp, "error").ifEmpty { "Не удалось сбросить пароль" }
                                }
                            } catch (_: Exception) {
                                resetError = "Нет связи с сервером"
                            }
                            resetBusy = false
                        }
                    },
                ) {
                    Text(if (resetBusy) "…" else "Изменить пароль", color = AuthBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { resetOpen = false }, enabled = !resetBusy) {
                    Text("Закрыть", color = AuthInkSecondary)
                }
            },
        )
    }
}

@Composable
private fun authFieldColors() = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
    focusedContainerColor = AuthCard,
    unfocusedContainerColor = AuthCard,
    disabledContainerColor = AuthCard,
    focusedBorderColor = AuthBlue,
    unfocusedBorderColor = AuthBorder,
    cursorColor = AuthBlue,
    focusedLabelColor = AuthBlue,
    unfocusedLabelColor = AuthInkSecondary,
    focusedTextColor = AuthInk,
    unfocusedTextColor = AuthInk,
    focusedPlaceholderColor = AuthInkTertiary,
    unfocusedPlaceholderColor = AuthInkTertiary,
)

/** Настоящий чёткий квадратный QR-код через ZXing QRCodeWriter (рисуется по модулям). */
@Composable
private fun QrCodeView(data: String, sizeDp: Int = 236) {
    val matrix = remember(data) {
        try {
            val hints = mapOf(
                EncodeHintType.MARGIN to 1,
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            )
            QRCodeWriter().encode(data, BarcodeFormat.QR_CODE, sizeDp * 2, sizeDp * 2, hints)
        } catch (_: Exception) {
            null
        }
    }
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, AuthBorder),
        modifier = Modifier.padding(2.dp),
    ) {
        if (matrix != null) {
            Canvas(modifier = Modifier.padding(10.dp).size(sizeDp.dp)) {
                val n = matrix.width
                val cell = this.size.width / n
                drawRect(Color.White)
                for (y in 0 until n) {
                    for (x in 0 until n) {
                        if (matrix[x, y]) {
                            drawRect(
                                color = AuthInk,
                                topLeft = Offset(x * cell, y * cell),
                                size = Size(cell + 0.4f, cell + 0.4f),
                            )
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.size(sizeDp.dp), contentAlignment = Alignment.Center) {
                Text("Не удалось построить QR-код", color = AuthRed, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun SavedAccountRow(
    acc: Account,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    var avatarBitmap by remember(acc.username, acc.avatarPath) {
        mutableStateOf<android.graphics.Bitmap?>(null)
    }
    LaunchedEffect(acc.username, acc.avatarPath) {
        try {
            val path = acc.avatarPath.ifEmpty { "avatar_${acc.username.ifEmpty { "default" }}.jpg" }
            val f = File(context.filesDir, path)
            avatarBitmap = if (f.exists()) android.graphics.BitmapFactory.decodeFile(f.absolutePath) else null
        } catch (_: Exception) {
            avatarBitmap = null
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 4.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AvatarCircle(
            seed = acc.displayName.ifEmpty { acc.username },
            size = 44,
            bitmap = avatarBitmap,
            modifier = Modifier.size(44.dp),
        )
        Spacer(Modifier.size(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                acc.displayName.ifEmpty { acc.username },
                fontWeight = FontWeight.SemiBold,
                color = AuthInk,
                maxLines = 1,
            )
            Text(
                "@${acc.username}",
                fontSize = 13.sp,
                color = AuthInkSecondary,
                maxLines = 1,
            )
        }
        Text("Войти", color = AuthBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}
