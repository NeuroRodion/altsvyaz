package ru.neurorodion.altsvyaz.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ---------------------------------------------------------------------------
// Строгая шкала шрифтов дизайн-системы
// 24 Bold — заголовки экранов
// 17 SemiBold — заголовки секций
// 16 SemiBold — имена и названия чатов
// 15 Normal — основной текст
// 13 Normal — подписи
// 11 Medium — метаданные и время
// ---------------------------------------------------------------------------
object AltType {
    val ScreenTitle = TextStyle(fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.2).sp)
    val SectionTitle = TextStyle(fontSize = 17.sp, lineHeight = 22.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
    val ItemTitle = TextStyle(fontSize = 16.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
    val Body = TextStyle(fontSize = 15.sp, lineHeight = 21.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
    val Caption = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.sp)
    val Meta = TextStyle(fontSize = 11.sp, lineHeight = 14.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp)
    val BubbleTime = TextStyle(fontSize = 10.sp, lineHeight = 12.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp)
    val SectionLabel = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.2.sp)
}

// ---------------------------------------------------------------------------
// Светлая/тёмная палитра (динамическая, следует за AltThemeState.dark)
// ---------------------------------------------------------------------------

/** Внешние ссылки на цвета — вычисляются от выбранной темы. */
val Paper: Color get() = SurfaceColor
val ListSurface: Color get() = Background
val ChatBg: Color get() = Background
val InkMain: Color get() = TextPrimary
val InkSecondary: Color get() = TextSecondary
val InkTertiary: Color get() = TextTertiary
val Hairline: Color get() = DividerColor
val SearchBg: Color get() = FillColor
val BubbleIn: Color get() = SurfaceColor

private fun accentOf(mode: String, dark: Boolean): Color =
    if (mode == RoyalBluePalette.key) (if (dark) DarkAccent else LightAccent) else paletteFor(mode).accent

private fun accentEndOf(mode: String, dark: Boolean): Color =
    if (mode == RoyalBluePalette.key) (if (dark) DarkAccentEnd else LightAccentEnd) else paletteFor(mode).accentDark

val BubbleOut: Color get() = accentOf(AltThemeState.mode, AltThemeState.dark)
val Gold: Color get() = accentOf(AltThemeState.mode, AltThemeState.dark)
val RoyalBlue: Color get() = accentOf(AltThemeState.mode, AltThemeState.dark)
val Indigo: Color get() = accentEndOf(AltThemeState.mode, AltThemeState.dark)
val BlueLight: Color get() = if (AltThemeState.mode == RoyalBluePalette.key) AccentGradientStart else paletteFor(AltThemeState.mode).gradientStart
val BlueDark: Color get() = if (AltThemeState.mode == RoyalBluePalette.key) AccentGradientEnd else paletteFor(AltThemeState.mode).gradientEnd

// ---------------------------------------------------------------------------
// Палитры акцентов (Оформление → «Основной цвет»)
// ---------------------------------------------------------------------------
data class AltPalette(
    val key: String,
    val title: String,
    val subtitle: String,
    val gradientStart: Color,
    val gradientEnd: Color,
    val accent: Color,
    val accentDark: Color,
    val headerText: Color,
)

val RoyalBluePalette = AltPalette(
    key = "royal",
    title = "Фирменный синий",
    subtitle = "#1A6DFF → #0D55D8",
    gradientStart = Color(0xFF1A6DFF),
    gradientEnd = Color(0xFF0D55D8),
    accent = LightAccent,
    accentDark = LightAccentEnd,
    headerText = Color.White,
)

val EmeraldPalette = AltPalette(
    key = "emerald",
    title = "Фирменный синий",
    subtitle = "#1A6DFF → #0D55D8",
    gradientStart = Color(0xFF1A6DFF),
    gradientEnd = Color(0xFF0D55D8),
    accent = Color(0xFF1A6DFF),
    accentDark = Color(0xFF0D55D8),
    headerText = Color.White,
)

// Фирменная палитра «АльтСвязь» — только чистый королевский синий #1A6DFF
// и мягкий голубой #EBF3FF (как на иконке приложения). Фиолетовые и прочие
// акценты удалены из выбора; старые сохранённые значения сводятся к фирменному синему.
val AllAltPalettes = listOf(RoyalBluePalette)

fun paletteFor(mode: String): AltPalette = RoyalBluePalette

// ---------------------------------------------------------------------------
// Глобальное состояние выбранной темы (цвет + тёмный режим + размер текста)
// ---------------------------------------------------------------------------
object AltThemeState {
    var mode by mutableStateOf(RoyalBluePalette.key)
    var dark by mutableStateOf(false)
    var fontScale by mutableStateOf(1f)
}

private fun TextStyle.scaled(f: Float): TextStyle = copy(
    fontSize = fontSize * f,
    lineHeight = lineHeight * f,
)

private fun altTypography(scale: Float, dark: Boolean): Typography {
    val main = if (dark) DarkTextPrimary else LightTextPrimary
    val sec = if (dark) DarkTextSecondary else LightTextSecondary
    fun mainS(style: TextStyle) = style.scaled(scale).copy(color = main)
    fun secS(style: TextStyle) = style.scaled(scale).copy(color = sec)
    return Typography(
        displayLarge = mainS(TextStyle(fontSize = 32.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.4).sp, lineHeight = 38.sp)),
        displayMedium = mainS(TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.3).sp, lineHeight = 34.sp)),
        displaySmall = mainS(AltType.ScreenTitle),
        headlineLarge = mainS(AltType.ScreenTitle),
        headlineMedium = mainS(TextStyle(fontSize = 20.sp, fontWeight = FontWeight.SemiBold, lineHeight = 26.sp)),
        headlineSmall = mainS(AltType.SectionTitle),
        titleLarge = mainS(AltType.SectionTitle),
        titleMedium = mainS(AltType.ItemTitle),
        titleSmall = secS(AltType.Caption),
        bodyLarge = mainS(AltType.Body),
        bodyMedium = mainS(AltType.Caption),
        bodySmall = secS(AltType.Caption),
        labelLarge = mainS(TextStyle(fontSize = 15.sp, fontWeight = FontWeight.SemiBold, lineHeight = 20.sp)),
        labelMedium = secS(TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, lineHeight = 18.sp)),
        labelSmall = secS(AltType.Meta),
    )
}

private fun colorScheme(palette: AltPalette, dark: Boolean): androidx.compose.material3.ColorScheme {
    val accent = accentOf(palette.key, dark)
    val accentDark = accentEndOf(palette.key, dark)
    return if (dark) {
        darkColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = accent.copy(alpha = 0.18f),
            onPrimaryContainer = Color(0xFFDBEAFE),
            secondary = DarkTextSecondary,
            onSecondary = Color.White,
            secondaryContainer = DarkFill,
            onSecondaryContainer = DarkTextPrimary,
            tertiary = accent,
            onTertiary = Color.White,
            tertiaryContainer = accent.copy(alpha = 0.18f),
            onTertiaryContainer = Color(0xFFE0F2FE),
            background = DarkBackground,
            onBackground = DarkTextPrimary,
            surface = DarkSurface,
            onSurface = DarkTextPrimary,
            surfaceVariant = DarkFill,
            onSurfaceVariant = DarkTextSecondary,
            outline = DarkDivider,
            outlineVariant = DarkDivider,
            error = Error,
            onError = Color.White,
        )
    } else {
        lightColorScheme(
            primary = LightAccent,
            onPrimary = Color.White,
            primaryContainer = LightAccentSoft,
            onPrimaryContainer = LightAccentEnd,
            secondary = LightAccent,
            onSecondary = Color.White,
            secondaryContainer = LightAccentSoft,
            onSecondaryContainer = LightAccentEnd,
            tertiary = LightAccent,
            onTertiary = Color.White,
            tertiaryContainer = LightAccentSoft,
            onTertiaryContainer = LightAccentEnd,
            background = LightBackground,
            onBackground = LightTextPrimary,
            surface = LightSurface,
            onSurface = LightTextPrimary,
            surfaceVariant = LightAccentSoft,
            onSurfaceVariant = LightTextSecondary,
            outline = LightDivider,
            outlineVariant = LightDivider,
            error = Error,
            onError = Color.White,
        )
    }
}

@Composable
fun AltSvyazTheme(
    themeMode: String = AltThemeState.mode,
    fontScale: Float = AltThemeState.fontScale,
    content: @Composable () -> Unit,
) {
    val dark = AltThemeState.dark
    val palette = paletteFor(themeMode)
    MaterialTheme(
        colorScheme = colorScheme(palette, dark),
        typography = altTypography(fontScale, dark),
        content = content,
    )
}

val CornerRadius16 = 16.dp
val CornerRadius24 = 24.dp
val Spacing = 16.dp
