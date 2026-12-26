package ru.neurorodion.altsvyaz.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import ru.neurorodion.altsvyaz.data.avatarColor
import ru.neurorodion.altsvyaz.data.darken
import ru.neurorodion.altsvyaz.data.initialsOf
import java.io.File
import java.io.FileOutputStream

/**
 * Полноэкранный просмотр фото профиля (АльтСвязь 2.0.9).
 *
 *  • Сплошной чёрный фон Color.Black, фото на всю ширину экрана (ContentScale.Fit,
 *    без обрезки краёв и без маленькой квадратной рамки).
 *  • Свайп вниз для плавного закрытия (как в Telegram), пинч-зум 1f..4f,
 *    двойной тап — увеличение 2.5x / сброс.
 *  • Кнопка закрытия ✕ сверху слева, «Сохранить в галерею» сверху справа.
 *  • Снизу на полупрозрачной подложке — имя и реальный @username.
 */
@Composable
fun AvatarViewerDialog(
    visible: Boolean,
    name: String,
    username: String = "",
    avatarUrl: String = "",
    seed: String = name,
    isChannel: Boolean = false,
    bitmap: Bitmap? = null,
    onDismiss: () -> Unit = {},
) {
    if (!visible) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenHeightPx = with(density) { configuration.screenHeightDp.dp.toPx() }
        .coerceAtLeast(1f)
    val dismissThresholdPx = with(density) { 110.dp.toPx() }

    val photo: Bitmap? = remember(avatarUrl, bitmap) {
        bitmap ?: if (avatarUrl.isNotBlank()) decodeBase64Image(avatarUrl) else null
    }

    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var closing by remember { mutableStateOf(false) }
    var lastTapTime by remember { mutableLongStateOf(0L) }
    var saving by remember { mutableStateOf(false) }
    val realUsername = remember(username) { humanUsername(username) }

    LaunchedEffect(visible) {
        scale = 1f
        offset = Offset.Zero
        dragY = 0f
        closing = false
        lastTapTime = 0L
    }
    LaunchedEffect(closing) {
        if (closing) {
            delay(190)
            onDismiss()
        }
    }

    val animatedTranslateY by animateFloatAsState(
        targetValue = if (closing) screenHeightPx * 1.1f else dragY,
        animationSpec = if (closing) androidx.compose.animation.core.tween(180)
        else spring(dampingRatio = 0.8f, stiffness = 500f),
        label = "avatarViewerTranslate",
    )
    val dimAlpha = (1f - (animatedTranslateY / screenHeightPx).coerceIn(0f, 0.65f))

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = dimAlpha.coerceIn(0.35f, 1f))),
        ) {
            // Фото на всю ширину экрана: ContentScale.Fit, без обрезки краёв.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clipToBounds()
                    .graphicsLayer { translationY = animatedTranslateY }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTime = down.uptimeMillis
                            var lastCentroid = down.position
                            var lastDistance = 0f
                            var moved = false
                            var multitouch = false
                            while (true) {
                                val event = awaitPointerEvent()
                                val pressed = event.changes.filter { it.pressed }
                                if (pressed.isEmpty()) break
                                if (pressed.size >= 2) {
                                    multitouch = true
                                    moved = true
                                    val p1 = pressed[0].position
                                    val p2 = pressed[1].position
                                    val dist = (p1 - p2).getDistance()
                                    if (lastDistance > 0f && dist > 0f) {
                                        val newScale = (scale * (dist / lastDistance)).coerceIn(1f, 4f)
                                        scale = newScale
                                        if (newScale <= 1.01f) offset = Offset.Zero
                                    }
                                    lastDistance = dist
                                    val centroid = (p1 + p2) / 2f
                                    val pan = centroid - lastCentroid
                                    if (scale > 1.01f) {
                                        offset = Offset(offset.x + pan.x, offset.y + pan.y)
                                    }
                                    lastCentroid = centroid
                                    pressed.forEach { it.consume() }
                                } else {
                                    val change = pressed[0]
                                    val delta = change.position - lastCentroid
                                    if (delta.getDistance() > 8f) moved = true
                                    if (scale > 1.01f) {
                                        offset = Offset(offset.x + delta.x, offset.y + delta.y)
                                        change.consume()
                                    } else if (delta.y > 0f && kotlin.math.abs(delta.y) >= kotlin.math.abs(delta.x)) {
                                        // Свайп вниз для плавного закрытия.
                                        dragY = (dragY + delta.y).coerceIn(0f, screenHeightPx)
                                        change.consume()
                                    }
                                    lastCentroid = change.position
                                    lastDistance = 0f
                                }
                            }
                            if (!moved && !multitouch && System.currentTimeMillis() - downTime < 280L) {
                                val now = System.currentTimeMillis()
                                if (now - lastTapTime < 320L) {
                                    if (scale > 1.01f) {
                                        scale = 1f
                                        offset = Offset.Zero
                                    } else {
                                        scale = 2.5f
                                        offset = Offset.Zero
                                    }
                                    lastTapTime = 0L
                                } else {
                                    lastTapTime = now
                                }
                            } else if (dragY > dismissThresholdPx) {
                                closing = true
                            } else {
                                dragY = 0f
                            }
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                if (photo != null) {
                    Image(
                        bitmap = photo.asImageBitmap(),
                        contentDescription = name.ifBlank { "Фото профиля" },
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                    )
                } else {
                    val initials = initialsOf(seed.ifBlank { name.ifBlank { "?" } })
                    val isSupport = name.contains("Поддержк", ignoreCase = true) ||
                        seed.contains("support", ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offset.x
                                translationY = offset.y
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isChannel) {
                            // Фирменная эмблема канала на всю ширину экрана (без мелкого кружка).
                            BrandAvatar(
                                kind = BrandKind.CHANNEL,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                stretch = true,
                            )
                        } else if (isSupport) {
                            // Фирменная иконка поддержки на всю ширину экрана.
                            SupportAvatar(
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                                stretch = true,
                            )
                        } else {
                            val base = avatarColor(seed.ifBlank { "alt" })
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(base), Color(darken(base))),
                                        )
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = initials,
                                    color = Color.White,
                                    fontSize = 148.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            // Верхняя панель: ✕ слева, «Сохранить в галерею» справа.
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .pressSpring { onDismiss() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (photo != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Black.copy(alpha = 0.45f))
                            .pressSpring {
                                if (!saving) {
                                    saving = true
                                    val bmp = photo
                                    scope.launch {
                                        val ok = withContext(Dispatchers.IO) {
                                            saveBitmapToGallery(context, bmp, name.ifBlank { "altsvyaz" })
                                        }
                                        saving = false
                                        Toast.makeText(
                                            context,
                                            if (ok) "Сохранено в галерею" else "Не удалось сохранить фото",
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = "Сохранить в галерею",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (saving) "Сохранение…" else "Сохранить в галерею",
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                }
            }

            // Нижняя полупрозрачная подложка: имя и реальный @username.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = name.ifBlank { realUsername.ifBlank { "АльтСвязь" } },
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (realUsername.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "@$realUsername",
                        color = Color(0xFFB9C7DD),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/** Сохраняет фото профиля в системную галерею (Pictures/АльтСвязь). */
private fun saveBitmapToGallery(context: Context, bitmap: Bitmap, name: String): Boolean {
    val safeName = "altsvyaz_" + System.currentTimeMillis() + ".jpg"
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/АльтСвязь")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return false
            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            } ?: return false
            values.clear()
            values.put(MediaStore.Images.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            true
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "АльтСвязь",
            )
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, safeName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
            }
            MediaScannerConnection.scanFile(
                context, arrayOf(file.absolutePath), arrayOf("image/jpeg"), null,
            )
            true
        }
    } catch (_: Throwable) {
        false
    }
}

/**
 * Упрощённый вариант для каналов/системных чатов (без @username).
 */
@Composable
fun ChannelAvatarViewerDialog(
    visible: Boolean,
    title: String,
    isChannel: Boolean = true,
    onDismiss: () -> Unit = {},
) {
    AvatarViewerDialog(
        visible = visible,
        name = title,
        username = "",
        avatarUrl = "",
        seed = title,
        isChannel = isChannel,
        onDismiss = onDismiss,
    )
}
