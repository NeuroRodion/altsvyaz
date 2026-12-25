package ru.neurorodion.altsvyaz.ui.screens

import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import ru.neurorodion.altsvyaz.data.NetworkRepository
import ru.neurorodion.altsvyaz.data.Session
import ru.neurorodion.altsvyaz.net.Json
import ru.neurorodion.altsvyaz.ui.components.centerCrop
import ru.neurorodion.altsvyaz.ui.components.compressJpeg
import ru.neurorodion.altsvyaz.ui.components.loadImageFromUri
import ru.neurorodion.altsvyaz.ui.components.scaleTo256
import ru.neurorodion.altsvyaz.ui.theme.Hairline
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.InkTertiary
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.paletteFor
import ru.neurorodion.altsvyaz.ui.theme.AltThemeState
import java.io.File

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    session: Session,
    repository: NetworkRepository,
    onClose: () -> Unit,
    onSaved: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val palette = paletteFor(AltThemeState.mode)

    // Имя/Фамилия: текущее отображаемое имя разбиваем на первое и остальные слова.
    val initialParts = session.displayName.split(Regex("\\s+")).filter { it.isNotBlank() }
    var firstName by remember { mutableStateOf(initialParts.firstOrNull() ?: "") }
    var lastName by remember {
        mutableStateOf(if (initialParts.size > 1) initialParts.drop(1).joinToString(" ") else "")
    }
    var bio by remember { mutableStateOf(session.bio) }
    var username by remember { mutableStateOf(session.username) }
    var avatarBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var avatarB64 by remember { mutableStateOf(session.avatarB64) }
    var avatarChanged by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    fun avatarFile(): File {
        val path = session.avatarPath.ifEmpty { "avatar_${username.ifEmpty { "default" }}.jpg" }
        return File(context.filesDir, path)
    }

    LaunchedEffect(Unit) {
        try {
            val f = avatarFile()
            if (f.exists()) avatarBitmap = android.graphics.BitmapFactory.decodeFile(f.absolutePath)
        } catch (_: Exception) { }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: android.net.Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val bmp = loadImageFromUri(context, uri) ?: return@launch
                val cropped = centerCrop(bmp)
                val scaled = scaleTo256(cropped)
                if (cropped !== bmp) cropped.recycle()
                val jpeg = compressJpeg(scaled, 85)
                val path = "avatar_${username.ifEmpty { "default" }}.jpg"
                File(context.filesDir, path).writeBytes(jpeg)
                session.avatarPath = path
                session.updateAccountAvatar(username, path)
                avatarBitmap = scaled
                avatarB64 = Base64.encodeToString(jpeg, Base64.NO_WRAP)
                avatarChanged = true
                session.avatarB64 = avatarB64
            } catch (_: Exception) { }
        }
    }

    fun save() {
        if (saving) return
        val newFirst = firstName.trim()
        val newLast = lastName.trim()
        val newDisplay = listOf(newFirst, newLast).filter { it.isNotEmpty() }.joinToString(" ")
        val newUsername = username.trim().lowercase().removePrefix("@")
        if (newUsername.length < 3 || newUsername.length > 24 || !Regex("^[a-z0-9_.]+$").matches(newUsername)) {
            error = "Имя пользователя: 3–24 символа (латиница, цифры, _ или .)"
            return
        }
        if (bio.length > 120) bio = bio.take(120)
        saving = true
        error = ""
        scope.launch {
            try {
                session.displayName = newDisplay
                session.bio = bio.trim()
                session.username = newUsername
                if (avatarChanged && avatarB64.isNotEmpty()) session.avatarB64 = avatarB64
                session.syncCurrentAccount()
                val (_, ok) = repository.updateProfile(
                    displayName = newDisplay,
                    bio = session.bio,
                    username = newUsername,
                    avatarB64 = if (avatarChanged) avatarB64 else session.avatarB64,
                )
                if (ok) {
                    onSaved()
                    onClose()
                } else {
                    error = "Не удалось сохранить профиль — проверьте интернет-соединение"
                }
            } catch (_: Exception) {
                error = "Не удалось сохранить профиль — проверьте интернет-соединение"
            } finally {
                saving = false
            }
        }
    }

    Scaffold(
        containerColor = Paper,
        topBar = {
            Surface(color = Paper, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(Color(0xFFF1F4FA), CircleShape)
                            .clickable { onClose() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = InkMain, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        "Редактировать профиль",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkMain,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                    )
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(palette.accent, CircleShape)
                            .clickable { if (!saving) save() },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (saving) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Rounded.Check, contentDescription = "Сохранить", tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Аватар + «Новое фото»
            Box(
                modifier = Modifier
                    .size(96.dp)
                    .clip(CircleShape)
                    .clickable { galleryLauncher.launch("image/*") },
                contentAlignment = Alignment.Center,
            ) {
                if (avatarBitmap != null) {
                    Image(
                        bitmap = avatarBitmap!!.asImageBitmap(),
                        contentDescription = "Аватар",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize().clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .background(palette.accent.copy(0.18f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = palette.accent, modifier = Modifier.size(30.dp))
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Surface(
                color = palette.accent.copy(0.10f),
                shape = RoundedCornerShape(999.dp),
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.accent.copy(0.35f)),
                modifier = Modifier.clickable { galleryLauncher.launch("image/*") },
            ) {
                Text(
                    "Новое фото",
                    color = palette.accent,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp),
                )
            }
            Spacer(Modifier.height(22.dp))

            // Первая карточка: имя и фамилия
            Surface(
                color = Paper,
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Hairline),
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 1.dp,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Text("Имя", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
                        OutlinedTextField(
                            value = firstName,
                            onValueChange = { if (it.length <= 60) firstName = it },
                            singleLine = true,
                            placeholder = { Text("Как хотите, чтобы вас называли", color = InkTertiary) },
                            shape = RoundedCornerShape(0.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = InkMain,
                                unfocusedTextColor = InkMain,
                                cursorColor = palette.accent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    HorizontalDivider(color = Hairline, thickness = 0.5.dp, modifier = Modifier.padding(horizontal = 16.dp))
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        Text("Фамилия", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
                        OutlinedTextField(
                            value = lastName,
                            onValueChange = { if (it.length <= 60) lastName = it },
                            singleLine = true,
                            placeholder = { Text("Необязательно", color = InkTertiary) },
                            shape = RoundedCornerShape(0.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color.Transparent,
                                unfocusedBorderColor = Color.Transparent,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = InkMain,
                                unfocusedTextColor = InkMain,
                                cursorColor = palette.accent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
            Text(
                "Введите имя и при желании добавьте фото профиля",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp),
            )

            Spacer(Modifier.height(18.dp))

            // Вторая карточка: «О себе»
            Surface(
                color = Paper,
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Hairline),
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 1.dp,
            ) {
                Column(modifier = Modifier.padding(16.dp).fillMaxWidth()) {
                    OutlinedTextField(
                        value = bio,
                        onValueChange = { if (it.length <= 120) bio = it },
                        label = { Text("О себе") },
                        placeholder = { Text("Пара строк о себе…", color = InkTertiary) },
                        maxLines = 5,
                        minLines = 3,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = Hairline,
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White,
                            focusedTextColor = InkMain,
                            unfocusedTextColor = InkMain,
                            cursorColor = palette.accent,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${bio.length}/120",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                        modifier = Modifier.align(Alignment.End),
                    )
                }
            }
            Text(
                "Можно добавить несколько строк о себе",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, start = 4.dp, end = 4.dp),
            )

            Spacer(Modifier.height(18.dp))

            // Третья карточка: имя пользователя
            Surface(
                color = Paper,
                shape = RoundedCornerShape(20.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Hairline),
                modifier = Modifier.fillMaxWidth(),
                shadowElevation = 1.dp,
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    Text("Имя пользователя", style = MaterialTheme.typography.labelMedium, color = InkTertiary)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("@", color = palette.accent, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.padding(end = 4.dp, top = 4.dp))
                        OutlinedTextField(
                            value = username,
                            onValueChange = { if (it.length <= 24) username = it.removePrefix("@").trim().lowercase() },
                            singleLine = true,
                            placeholder = { Text("username", color = InkTertiary) },
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.accent,
                                unfocusedBorderColor = Hairline,
                                focusedContainerColor = Color.White,
                                unfocusedContainerColor = Color.White,
                                focusedTextColor = InkMain,
                                unfocusedTextColor = InkMain,
                                cursorColor = palette.accent,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            if (error.isNotEmpty()) {
                Spacer(Modifier.height(14.dp))
                Text(error, color = Color(0xFFDC2626), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
