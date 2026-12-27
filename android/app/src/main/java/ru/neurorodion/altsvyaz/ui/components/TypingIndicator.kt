package ru.neurorodion.altsvyaz.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.neurorodion.altsvyaz.ui.theme.AltType
import ru.neurorodion.altsvyaz.ui.theme.CardBorder
import ru.neurorodion.altsvyaz.ui.theme.Paper
import ru.neurorodion.altsvyaz.ui.theme.RoyalBlue

/** Фирменный синий индикатора набора (#2563EB). */
val TypingBlue: Color = Color(0xFF2563EB)

/**
 * Плавный индикатор набора в стиле Telegram / iOS: три синие точки,
 * волнообразно подпрыгивающие одна за другой (анимация на graphicsLayer,
 * без пересчёта layout — стабильные 60 FPS).
 */
@Composable
fun TypingDotsIndicator(
    modifier: Modifier = Modifier,
    dotSize: Dp = 7.dp,
    color: Color = TypingBlue,
    bounce: Dp = 5.dp,
) {
    val transition = rememberInfiniteTransition(label = "typing-dots")
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(dotSize * 0.45f),
    ) {
        for (index in 0 until 3) {
            val delayMs = index * 150
            val wave by transition.animateFloat(
                initialValue = 0f,
                targetValue = 0f,
                animationSpec = infiniteRepeatable(
                    animation = keyframes {
                        durationMillis = 1050
                        0f at 0 using FastOutSlowInEasing
                        0f at delayMs using FastOutSlowInEasing
                        1f at delayMs + 200 using FastOutSlowInEasing
                        0f at delayMs + 430 using FastOutSlowInEasing
                        0f at 1050 using FastOutSlowInEasing
                    },
                    repeatMode = RepeatMode.Restart,
                ),
                label = "typing-dot-$index",
            )
            Box(
                modifier = Modifier
                    .size(dotSize)
                    .graphicsLayer {
                        translationY = -bounce.toPx() * wave
                        val baseScale = 1f + 0.18f * wave
                        scaleX = baseScale
                        scaleY = baseScale
                        alpha = 0.55f + 0.45f * wave
                    }
                    .background(color, CircleShape),
            )
        }
    }
}

/** Компактная анимированная строка «• • • печатает...» для списка чатов и шапки диалога. */
@Composable
fun TypingStatusRow(
    modifier: Modifier = Modifier,
    text: String = "печатает...",
    dotSize: Dp = 6.dp,
    textColor: Color = TypingBlue,
    bounce: Dp = 4.dp,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TypingDotsIndicator(dotSize = dotSize, bounce = bounce)
        Spacer(Modifier.width(1.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text,
            style = AltType.Caption.copy(fontWeight = FontWeight.Medium),
            color = textColor,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}

/**
 * Плавно выезжающий компактный белый баббл с тремя прыгающими точками
 * прямо внизу ленты сообщений. Появляется при вводе собеседника и мгновенно
 * исчезает при получении сообщения или событии typing_stop.
 */
@Composable
fun TypingBubble(
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(150)) +
            slideInVertically(tween(180)) { it / 2 } +
            scaleIn(tween(180), initialScale = 0.88f),
        exit = fadeOut(tween(110)) +
            slideOutVertically(tween(140)) { it / 3 } +
            scaleOut(tween(140), targetScale = 0.9f),
        modifier = modifier,
    ) {
        Surface(
            color = Paper,
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomEnd = 20.dp, bottomStart = 4.dp),
            shadowElevation = 2.dp,
            border = BorderStroke(0.6.dp, CardBorder),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TypingDotsIndicator(dotSize = 7.dp, bounce = 5.dp, color = RoyalBlue)
            }
        }
    }
}
