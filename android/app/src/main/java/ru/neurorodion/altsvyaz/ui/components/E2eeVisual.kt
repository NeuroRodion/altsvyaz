package ru.neurorodion.altsvyaz.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.CardBorder
import ru.neurorodion.altsvyaz.ui.theme.InkMain
import ru.neurorodion.altsvyaz.ui.theme.InkSecondary
import ru.neurorodion.altsvyaz.ui.theme.OnlineGreen
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue
import ru.neurorodion.altsvyaz.ui.theme.WarningAmber

/** 16 эмодзи-маркеров визуального отпечатка (как в Telegram Secret Chats). */
private val E2eeEmojis = listOf(
    "🐶", "🐱", "🦊", "🐼", "🐸", "🐯", "🦁", "🦉",
    "🐙", "🦄", "🐺", "🐨", "🦋", "🐢", "🐳", "🐬",
)

/** 8 мягких цветовых подложек для блоков отпечатка. */
private val E2eeTileColors = listOf(
    Color(0xFF2563EB), Color(0xFF7C3AED), Color(0xFFDB2777), Color(0xFFEA580C),
    Color(0xFFD97706), Color(0xFF16A34A), Color(0xFF0891B2), Color(0xFF4F46E5),
)

private fun hexValue(c: Char): Int = when (c) {
    in '0'..'9' -> c - '0'
    in 'a'..'f' -> c - 'a' + 10
    in 'A'..'F' -> c - 'A' + 10
    else -> 0
}

/**
 * Визуальный отпечаток ключей безопасности E2EE: сетка 4×4 цветных блоков
 * с эмодзи, детерминированно вычисленная из hex-отпечатка ключей пары.
 * Одинаковый отпечаток у обоих собеседников = одинаковые эмодзи.
 */
@Composable
fun E2eeFingerprintGrid(
    fingerprint: String,
    modifier: Modifier = Modifier,
    symbols: List<String> = emptyList(),
) {
    val hex = remember(fingerprint) {
        fingerprint.lowercase().filter { it in '0'..'9' || it in 'a'..'f' }.ifEmpty { "a17c3f92" }
    }
    val cells = remember(hex) {
        (0 until 16).map { i ->
            val v = hexValue(hex[i % hex.length])
            val v2 = hexValue(hex[(i * 3 + 1) % hex.length])
            Triple(
                E2eeEmojis[(v * 5 + v2 + i * 3) % E2eeEmojis.size],
                E2eeTileColors[(v + i) % E2eeTileColors.size],
                i == 0 && symbols.isNotEmpty(),
            )
        }
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        for (row in 0 until 4) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                for (col in 0 until 4) {
                    val (emoji, color, _) = cells[row * 4 + col]
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1.7f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(color.copy(alpha = 0.15f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(emoji, fontSize = 19.sp)
                    }
                }
            }
        }
    }
}

/**
 * Чистая карточка «Шифрование E2EE · Включено» с визуальным отпечатком ключей
 * безопасности (4×4 цветных/символьных блока, как в Telegram Secret Chats).
 */
@Composable
fun E2eeCard(
    fingerprint: String,
    symbols: List<String>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    title: String = "Шифрование E2EE",
    statusText: String = if (enabled) "Включено" else "Ожидание ключа",
    footer: String = "Сверьте эмодзи с собеседником в другом канале связи — так вы убедитесь, что переписку никто не перехватывает.",
    onClick: (() -> Unit)? = null,
) {
    Surface(
        color = Paper,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(0.6.dp, CardBorder),
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clip(RoundedCornerShape(18.dp)).clickable { onClick() } else Modifier),
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(RoyalBlue.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(Modifier.width(11.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        title,
                        style = AltType.Body.copy(fontWeight = FontWeight.SemiBold),
                        color = InkMain,
                        maxLines = 1,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (enabled) OnlineGreen else WarningAmber),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            statusText,
                            style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
                            color = if (enabled) Color(0xFF16A34A) else Color(0xFFB45309),
                            maxLines = 1,
                        )
                    }
                }
                if (onClick != null) {
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = InkSecondary,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            E2eeFingerprintGrid(fingerprint = fingerprint, symbols = symbols)
            if (symbols.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    "Символы проверки: " + symbols.joinToString("  "),
                    style = AltType.Caption,
                    color = InkSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (footer.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    footer,
                    style = AltType.Caption,
                    color = InkSecondary,
                    lineHeight = 17.sp,
                )
            }
        }
    }
}
