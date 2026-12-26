package ru.neurorodion.altsvyaz.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Тип фирменной эмблемы. */
enum class BrandKind { CHANNEL }

/**
 * Фирменная аватарка для официального канала «АльтСвязь · Новости».
 * Рисуется векторно (без растровых ресурсов).
 *
 * CHANNEL: глубокий королевско-синий перелив #1A6DFF → #0099FF,
 *   мягкий блик сверху, внутренняя светлая обводка 1.dp и объёмный белый
 *   пузырь диалога с динамической волной-импульсом связи (тот же знак,
 *   что и у иконки приложения).
 */
@Composable
fun BrandAvatar(
    kind: BrandKind,
    modifier: Modifier = Modifier,
    size: Int = 52,
    /** Растянуть эмблему на всю ширину (полноэкранный просмотрщик аватарки). */
    stretch: Boolean = false,
) {
    val gradientEnd = if (stretch) 1080f else size.toFloat()
    val gradient = Brush.linearGradient(
        colors = listOf(Color(0xFF1A6DFF), Color(0xFF0F7DF6), Color(0xFF0099FF)),
        start = Offset(0f, 0f),
        end = Offset(gradientEnd, gradientEnd),
    )

    Box(
        modifier = (if (stretch) modifier.fillMaxWidth().aspectRatio(1f) else modifier.size(size.dp))
            .shadow(if (stretch) 0.dp else 3.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(gradient, CircleShape)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        // Мягкий блик сверху + внутренняя светлая обводка 1.dp
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            // Светлое свечение сверху
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x55FFFFFF), Color(0x00FFFFFF)),
                    center = Offset(w * 0.5f, h * 0.26f),
                    radius = w * 0.62f,
                ),
                radius = w / 2f,
                center = Offset(w / 2f, h / 2f),
            )
            // Лёгкое затемнение к нижнему краю
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x00000000), Color(0x33000000)),
                    center = Offset(w * 0.5f, h * 0.45f),
                    radius = w * 0.82f,
                ),
                radius = w / 2f,
                center = Offset(w / 2f, h / 2f),
            )
            // Внутренняя светлая обводка 1.dp
            val inset = 1.6.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = 0.34f),
                radius = w / 2f - inset,
                center = Offset(w / 2f, h / 2f),
                style = Stroke(width = 1.dp.toPx()),
            )

            // Знак «А»-волна — для официального канала
            if (kind == BrandKind.CHANNEL) {
                drawChannelMark(w, h)
            }
        }
    }
}

/** Крупный белый пузырь диалога с волной-импульсом для фирменной заставки (Splash Screen). */
@Composable
fun BrandSplashMark(
    modifier: Modifier = Modifier,
    size: Int = 220,
) {
    Canvas(modifier = modifier.size(size.dp)) {
        drawChannelMark(this.size.width, this.size.height)
    }
}

/** Фирменная заставка при запуске: перелив #1A6DFF → #0099FF и белый пузырь с волной по центру. */
@Composable
fun BrandSplashScreen(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1A6DFF), Color(0xFF0F7DF6), Color(0xFF0099FF)),
                    start = Offset(0f, 0f),
                    end = Offset(1080f, 1920f),
                )
            ),
        contentAlignment = Alignment.Center,
    ) {
        BrandSplashMark(size = 240)
    }
}

/**
 * Объёмный белый пузырь диалога с динамической волной-импульсом связи.
 * Геометрия совпадает с иконкой приложения (генератор gen_icon.py, база 1024).
 */
private fun DrawScope.drawChannelMark(w: Float, h: Float) {
    val d = minOf(w, h)
    val u = d / 1024f
    val cx = w / 2f
    val cy = h / 2f
    fun px(x: Float) = cx + (x - 512f) * u
    fun py(y: Float) = cy + (y - 512f) * u

    // Пузырь диалога: скруглённый прямоугольник + хвостик слева снизу
    val bubble = Path().apply {
        addRoundRect(
            RoundRect(
                left = px(218f),
                top = py(236f),
                right = px(806f),
                bottom = py(660f),
                cornerRadius = CornerRadius(140f * u, 140f * u),
            )
        )
        moveTo(px(330f), py(600f))
        lineTo(px(292f), py(794f))
        lineTo(px(516f), py(640f))
        close()
    }

    // Мягкая тень под пузырём
    val shadow = Path().apply { addPath(bubble, Offset(0f, 30f * u)) }
    drawPath(shadow, color = Color(0x33041860))

    // Объёмный белый пузырь с нежно-голубым переливом
    drawPath(
        path = bubble,
        brush = Brush.verticalGradient(
            colors = listOf(Color.White, Color(0xFFE2F1FF)),
            startY = py(236f),
            endY = py(660f),
        ),
    )

    // Динамическая волна-импульс связи
    val wave = Path()
    val steps = 64
    val x0 = 326f
    val x1 = 698f
    val baseY = 452f
    val amp = 74f
    for (i in 0..steps) {
        val t = i / steps.toFloat()
        val x = x0 + (x1 - x0) * t
        val envelope = 0.42f + 0.58f * sin((PI * t).toFloat()).toFloat()
        val y = baseY - amp * envelope *
            sin((t * PI * 3.0).toFloat()).toFloat() * cos(((t - 0.5) * 0.9).toFloat()).toFloat()
        if (i == 0) wave.moveTo(px(x), py(y)) else wave.lineTo(px(x), py(y))
    }
    val waveBrush = Brush.horizontalGradient(
        colors = listOf(Color(0xFF1A6DFF), Color(0xFF0099FF)),
        startX = px(326f),
        endX = px(740f),
    )
    // Мягкое свечение под волной
    drawPath(
        path = wave,
        brush = waveBrush,
        alpha = 0.18f,
        style = Stroke(width = 58f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    drawPath(
        path = wave,
        brush = waveBrush,
        style = Stroke(width = 40f * u, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
    // Точка-импульс справа
    drawCircle(
        color = Color(0xFF0099FF),
        radius = 26f * u,
        center = Offset(px(706f), py(452f)),
    )
}
