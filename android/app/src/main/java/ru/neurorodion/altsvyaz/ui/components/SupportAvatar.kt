package ru.neurorodion.altsvyaz.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * Яркая круглая аватарка «Поддержка»: синий градиент #1A6DFF → #0099FF
 * и белая иконка гарнитуры (SupportAgent). Единая для чата и экрана поддержки.
 */
@Composable
fun SupportAvatar(
    size: Int = 54,
    modifier: Modifier = Modifier,
) {
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF1A6DFF), Color(0xFF0099FF)),
        start = Offset(0f, 0f),
        end = Offset(size.toFloat(), size.toFloat()),
    )
    Box(
        modifier = modifier
            .size(size.dp)
            .shadow(3.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(gradient, CircleShape)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            Icons.Rounded.SupportAgent,
            contentDescription = "Поддержка",
            tint = Color.White,
            modifier = Modifier.size((size * 0.52f).dp),
        )
    }
}
