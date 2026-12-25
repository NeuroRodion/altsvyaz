package ru.neurorodion.altsvyaz.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.Account
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.AvatarCircle
import ru.neurorodion.altsvyaz.ui.theme.ChatBg
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import java.io.File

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
    var resetOpen by remember { mutableStateOf(false) }
    var recoveryCode by remember { mutableStateOf("") }
    var newPassword by remember { mutableStateOf("") }
    var resetError by remember { mutableStateOf("") }
    var resetBusy by remember { mutableStateOf(false) }
    var resetDone by remember { mutableStateOf("") }
    var showResetPass by remember { mutableStateOf(false) }
    var lastRecoveryCode by remember { mutableStateOf("") }
    var ageInput by remember { mutableStateOf("") }
    var ageConfirmed by remember { mutableStateOf(false) }
    var underageBlocked by remember { mutableStateOf(session.isUnderageBlocked) }

    fun blockUnderage() {
        session.isUnderageBlocked = true
        session.ageOk = false
        underageBlocked = true
    }

    if (underageBlocked || session.isUnderageBlocked) {
        UnderageBlockedScreen(onExit = { (context as? android.app.Activity)?.finish() })
        return
    }

    Surface(modifier = Modifier.fillMaxSize(), color = ChatBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = "АльтСвязь",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = InkMain,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = "Вход в АльтСвязь",
                fontSize = 14.sp,
                color = InkSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp).fillMaxWidth(),
            )
            Text(
                text = "Введите никнейм и пароль — новый аккаунт создастся автоматически",
                fontSize = 12.sp,
                color = InkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp).fillMaxWidth(),
            )

            // «Быстрый вход»: сохранённые на устройстве аккаунты (saved_profiles)
            if (savedProfiles.isNotEmpty()) {
                Spacer(Modifier.height(18.dp))
                Surface(
                    color = Paper,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(0.5.dp, Hairline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
                        Text(
                            text = "Быстрый вход",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = InkMain,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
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
                                                    // Аккаунт удалён/недоступен — убираем из быстрого входа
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
                                HorizontalDivider(color = Hairline, thickness = 0.5.dp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(32.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.lowercase().trim() },
                label = { Text("Никнейм") },
                placeholder = { Text("например, rodion_dev") },
                singleLine = true,
                isError = error.isNotBlank() && !error.startsWith("Пароль"),
                supportingText = {
                    if (error.isNotBlank() && !error.startsWith("Пароль")) Text(error, color = Color(0xFFDC2626))
                },
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Paper,
                    unfocusedContainerColor = Paper,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it },
                label = { Text("Ваше имя (необязательно)") },
                placeholder = { Text("как вас показывать в чате") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Paper,
                    unfocusedContainerColor = Paper,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = ageInput,
                onValueChange = { v ->
                    ageInput = v.filter { it.isDigit() }.take(3)
                    ageConfirmed = false
                    error = ""
                },
                label = { Text("Возраст (18+)") },
                placeholder = { Text("полных лет, например 21") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Paper,
                    unfocusedContainerColor = Paper,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                AgeChoiceButton(
                    title = "Мне уже исполнилось 18 лет",
                    selected = ageConfirmed,
                    accent = RoyalBlue,
                    modifier = Modifier.weight(1f),
                ) {
                    val entered = ageInput.trim().toIntOrNull()
                    if (ageInput.isNotBlank() && entered == null) {
                        error = "Введите возраст цифрами"
                    } else if (entered != null && entered < 18) {
                        blockUnderage()
                    } else {
                        ageConfirmed = true
                        error = ""
                    }
                }
                AgeChoiceButton(
                    title = "Мне меньше 18 лет",
                    selected = false,
                    accent = Color(0xFFDC2626),
                    modifier = Modifier.weight(1f),
                ) {
                    blockUnderage()
                }
            }
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = password,
                onValueChange = { password = it },
                label = { Text("Пароль") },
                placeholder = { Text("минимум 4 символа") },
                singleLine = true,
                isError = password.isNotEmpty() && password.length < 4,
                supportingText = {
                    if (password.isNotEmpty() && password.length < 4) Text("Пароль минимум 4 символа", color = Color(0xFFDC2626))
                    else if (error.isNotBlank() && error.startsWith("Пароль")) Text(error, color = Color(0xFFDC2626))
                    else if (error.isNotBlank() && !error.startsWith("Ник") && !error.startsWith("Введите")) Text(error, color = Color(0xFFDC2626))
                },
                trailingIcon = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(
                            if (showPass) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                            contentDescription = if (showPass) "Скрыть" else "Показать",
                            tint = InkSecondary,
                        )
                    }
                },
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Paper,
                    unfocusedContainerColor = Paper,
                ),
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
            )
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = {
                    error = ""
                    val nick = username.trim()
                    if (nick.isEmpty()) { error = "Введите никнейм"; return@Button }
                    if (!nick.matches(Regex("^[a-z0-9_.]{3,24}$"))) {
                        error = "Никнейм: 3–24 символа, латин a-z, цифры 0-9, _ или ."
                        return@Button
                    }
                    if (password.length < 4) { error = "Пароль минимум 4 символа"; return@Button }
                    val enteredAge = ageInput.trim().toIntOrNull()
                    if (ageInput.isNotBlank()) {
                        if (enteredAge == null) { error = "Введите возраст цифрами"; return@Button }
                        if (enteredAge < 18) { blockUnderage(); return@Button }
                        ageConfirmed = true
                    }
                    if (!ageConfirmed) {
                        error = "Подтвердите, что вам исполнилось 18 лет (18+)"
                        return@Button
                    }
                    busy = true
                    scope.launch {
                        val (obj, ok) = repository.authQuick(nick, password, displayName.trim(), enteredAge ?: 18)
                        busy = false
                        if (ok && obj != null) {
                            val u = Json.get(obj, "username").ifEmpty { nick }
                            val dn = Json.get(obj, "display_name").ifEmpty { u }
                            val token = Json.get(obj, "session_token")
                            val email = Json.get(obj, "email")
                            val uk = Json.get(obj, "user_key")
                            val isPro = obj.optBoolean("is_pro", false)
                            val verified = obj.optBoolean("verified", false) || obj.optBoolean("is_verified", false)
                            val verifyCode = Json.get(obj, "verify_code")
                            val recovery = Json.get(obj, "recovery_code")
                            if (uk.isNotEmpty()) session.userKey = uk
                            session.username = u
                            session.displayName = dn
                            if (email.isNotEmpty()) session.email = email
                            if (token.isNotEmpty()) session.sessionToken = token
                            session.profileIsPro = isPro
                            session.isVerified = verified
                            if (verifyCode.isNotEmpty()) session.verifyCode = verifyCode
                            if (recovery.isNotEmpty()) session.recoveryCode = recovery
                            lastRecoveryCode = recovery
                            session.needsAutoVerify = obj.optBoolean("needs_auto_verify", false)
                            // Аватар с сервера: если пустой — локальное фото не затираем, а доотправляем.
                            val serverAvatar = Json.get(obj, "avatar_b64")
                                .ifEmpty { Json.get(obj, "avatar_url") }
                                .ifEmpty { Json.get(obj, "avatar") }
                            val needUpload = session.applyServerAvatar(serverAvatar)
                            session.onboarded = true
                            session.syncCurrentAccount()
                            if (needUpload.isNotEmpty()) {
                                try { repository.uploadAvatar(needUpload) } catch (_: Exception) { }
                            }
                            onSuccess(u)
                        } else {
                            error = Json.get(obj, "error").ifEmpty { "Ошибка входа" }
                        }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = RoundedCornerShape(16.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = RoyalBlue,
                    contentColor = Color.White,
                ),
            ) {
                if (busy) CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                else Text("Войти / Создать аккаунт", style = androidx.compose.material3.MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(4.dp))
            androidx.compose.material3.TextButton(
                onClick = {
                    resetOpen = true
                    resetError = ""
                    resetDone = ""
                    recoveryCode = ""
                    newPassword = ""
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Забыли пароль?", color = RoyalBlue, fontWeight = FontWeight.SemiBold)
            }
            Text(
                text = "Вход и регистрация — одна форма. Email не нужен, коды подтверждения не требуются.",
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = InkTertiary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 4.dp).fillMaxWidth(),
            )
        }
    }

    // Сброс забытого пароля по резервному коду ALT-XXXX-XXXX
    if (resetOpen) {
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { if (!resetBusy) resetOpen = false },
            containerColor = Paper,
            title = {
                Text(
                    "Сброс пароля",
                    color = InkMain,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Введите @username, резервный код из Настроек (ALT-XXXX-XXXX) и новый пароль.",
                        color = InkSecondary,
                        fontSize = 13.sp,
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it.lowercase().trim() },
                        label = { Text("Никнейм") },
                        placeholder = { Text("например, rodion_dev") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = recoveryCode,
                        onValueChange = { recoveryCode = it.uppercase().trim() },
                        label = { Text("Резервный код") },
                        placeholder = { Text("ALT-XXXX-XXXX") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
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
                                    tint = InkSecondary,
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (resetError.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(resetError, color = Color(0xFFDC2626), fontSize = 12.sp)
                    }
                    if (resetDone.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Text(resetDone, color = Color(0xFF10B981), fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !resetBusy,
                    onClick = {
                        val nick = username.trim()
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
                    Text(if (resetBusy) "…" else "Изменить пароль", color = RoyalBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { resetOpen = false }, enabled = !resetBusy) {
                    Text("Закрыть", color = InkSecondary)
                }
            },
        )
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
                color = InkMain,
                maxLines = 1,
            )
            Text(
                "@${acc.username}",
                fontSize = 13.sp,
                color = InkSecondary,
                maxLines = 1,
            )
        }
        Text("Войти", color = RoyalBlue, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}
