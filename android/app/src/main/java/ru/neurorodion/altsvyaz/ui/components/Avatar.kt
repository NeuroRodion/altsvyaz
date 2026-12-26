package ru.neurorodion.altsvyaz.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.neurorodion.altsvyaz.data.darken
import ru.neurorodion.altsvyaz.data.initialsOf
import ru.neurorodion.altsvyaz.data.avatarColor
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen

@Composable
fun AvatarCircle(
    seed: String,
    size: Int = 52,
    showOnline: Boolean = false,
    isChannel: Boolean = false,
    modifier: Modifier = Modifier,
    bitmap: Bitmap? = null,
) {
    val baseColor = if (isChannel) 0xFF0284C7 else avatarColor(seed.ifEmpty { "alt" })
    val gradient = Brush.linearGradient(
        colors = listOf(Color(baseColor), Color(darken(baseColor)))
    )
    Box(
        modifier = modifier.size(size.dp).background(gradient, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
        } else {
            // Каналы отображаются через BrandAvatar (бренд-эмблема) — RSS не используется.
            Text(
                text = initialsOf(seed.ifEmpty { "?" }),
                fontSize = (size * 0.34).sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
        }
        // Зелёный кружок — только у фото, не поверх букв инициалов.
        if (showOnline && bitmap != null) {
            Box(
                modifier = Modifier
                    .size(13.dp)
                    .background(OnlineGreen, CircleShape)
                    .border(2.dp, Color.White, CircleShape)
                    .align(Alignment.BottomEnd),
            )
        }
    }
}

@Composable
fun OnlineDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(12.dp)
            .background(OnlineGreen, CircleShape)
            .border(2.dp, ru.neurorodion.altsvyaz.ui.theme.Paper, CircleShape)
    )
}
