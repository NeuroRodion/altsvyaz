package ru.neurorodion.altsvyaz.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import ru.neurorodion.altsvyaz.data.darken
import ru.neurorodion.altsvyaz.data.initialsOf
import ru.neurorodion.altsvyaz.data.avatarColor

/** Фон полноэкранного просмотрщика аватарок. */
private val ViewerBackground = Color(0xFF090D16)

/**
 * Полноэкранный просмотр аватарки (АльтСвязь 2.0.6).
 *
 *  • Тёмный фон #090D16, плавное раскрытие (fadeIn + scaleIn).
 *  • Приближение пальцами (pinch-to-zoom 1f..4f) и перетаскивание увеличенного фото.
 *  • Кнопка закрытия ✕ в правом верхнем углу.
 *  • Снизу — имя и @username владельца.
 *  • Если фото ещё не загружено — крупный фирменный градиент с инициалами.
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
    // Декодируем base64-фото один раз на открытие/смену источника.
    val photo: Bitmap? = remember(avatarUrl, bitmap) {
        bitmap ?: if (avatarUrl.isNotBlank()) decodeBase64Image(avatarUrl) else null
    }
    var scale by remember { mutableFloatStateOf(1f) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { appeared = true }
    LaunchedEffect(visible) { scale = 1f; offsetX = 0f; offsetY = 0f }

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
                .background(ViewerBackground),
        ) {
            AnimatedVisibility(
                visible = appeared,
                enter = fadeIn(tween(200)) + scaleIn(tween(240), initialScale = 0.86f),
                exit = fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.9f),
                modifier = Modifier.fillMaxSize(),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val newScale = (scale * zoom).coerceIn(1f, 4f)
                                if (newScale <= 1.01f) {
                                    offsetX = 0f
                                    offsetY = 0f
                                } else {
                                    offsetX += pan.x
                                    offsetY += pan.y
                                }
                                scale = newScale
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    val initials = initialsOf(seed.ifBlank { name.ifBlank { "?" } })
                    Box(
                        modifier = Modifier
                            .size(300.dp)
                            .graphicsLayer {
                                scaleX = scale
                                scaleY = scale
                                translationX = offsetX
                                translationY = offsetY
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (photo != null) {
                            Image(
                                bitmap = photo.asImageBitmap(),
                                contentDescription = name.ifBlank { "Фото профиля" },
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(32.dp)),
                            )
                        } else if (isChannel) {
                            BrandAvatar(
                                kind = BrandKind.CHANNEL,
                                size = 300,
                                modifier = Modifier.size(300.dp),
                            )
                        } else {
                            val base = avatarColor(seed.ifBlank { "alt" })
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(32.dp))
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
                                    fontSize = 108.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                )
                            }
                        }
                    }
                }
            }

            // Кнопка закрытия ✕
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(12.dp)
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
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

            // Имя и @username владельца снизу
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = name.ifBlank { username.ifBlank { "АльтСвязь" } },
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (username.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "@" + username.removePrefix("@"),
                        color = Color(0xFF9FB3D1),
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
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
