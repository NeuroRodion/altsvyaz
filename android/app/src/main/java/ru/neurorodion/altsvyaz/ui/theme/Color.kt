package ru.neurorodion.altsvyaz.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Профессиональная дизайн-система «АльтСвязь» (2.2.0, iOS / Telegram / M3)
// Светлая тема: фон #F6F8FB, карточки #FFFFFF с обводкой 0.6.dp #E2E8F0.
// Тёмная тема: графитовый фон #090D16, карточки #131A29.
// Фирменный синий градиент: #2563EB -> #1D4ED8.
// ---------------------------------------------------------------------------

// Светлая палитра
val LightBackground = Color(0xFFF6F8FB)
val LightSurface = Color(0xFFFFFFFF)
val LightDivider = Color(0xFFE2E8F0)
val LightCardBorder = Color(0xFFE2E8F0)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF64748B)
val LightTextTertiary = Color(0xFF94A3B8)
val LightAccent = Color(0xFF2563EB)
val LightAccentEnd = Color(0xFF1D4ED8)
val LightAccentSoft = Color(0xFFEAF2FF)
val LightFill = Color(0xFFEDF2F9)

// Тёмная палитра
val DarkBackground = Color(0xFF090D16)
val DarkSurface = Color(0xFF131A29)
val DarkDivider = Color(0xFF1F2A3D)
val DarkCardBorder = Color(0xFF1F2A3D)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkTextTertiary = Color(0xFF64748B)
val DarkAccent = Color(0xFF3B82F6)
val DarkAccentEnd = Color(0xFF2563EB)
val DarkFill = Color(0xFF1B2436)

// Фирменный градиент и статусные цвета
val BrandBlueStart = Color(0xFF2563EB)
val BrandBlueEnd = Color(0xFF1D4ED8)
val OnlineGreen = Color(0xFF22C55E)
val Error = Color(0xFFDC2626)
val WarningAmber = Color(0xFFF59E0B)

// Семантические токены (следуют за AltThemeState.dark)
val Background: Color get() = if (AltThemeState.dark) DarkBackground else LightBackground
val SurfaceColor: Color get() = if (AltThemeState.dark) DarkSurface else LightSurface
val DividerColor: Color get() = if (AltThemeState.dark) DarkDivider else LightDivider
val CardBorder: Color get() = if (AltThemeState.dark) DarkCardBorder else LightCardBorder
val TextPrimary: Color get() = if (AltThemeState.dark) DarkTextPrimary else LightTextPrimary
val TextSecondary: Color get() = if (AltThemeState.dark) DarkTextSecondary else LightTextSecondary
val TextTertiary: Color get() = if (AltThemeState.dark) DarkTextTertiary else LightTextTertiary
val FillColor: Color get() = if (AltThemeState.dark) DarkFill else LightFill
val Accent: Color get() = if (AltThemeState.dark) DarkAccent else LightAccent
val AccentGradientStart: Color get() = Accent
val AccentGradientEnd: Color get() = if (AltThemeState.dark) DarkAccentEnd else LightAccentEnd

/** Фирменный синий градиент кнопок и исходящих сообщений (#2563EB -> #1D4ED8). */
val BrandGradient: List<Color>
    get() = if (AltThemeState.dark) listOf(DarkAccent, DarkAccentEnd) else listOf(BrandBlueStart, BrandBlueEnd)
