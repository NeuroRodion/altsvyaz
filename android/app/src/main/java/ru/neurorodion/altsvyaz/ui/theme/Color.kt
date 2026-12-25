package ru.neurorodion.altsvyaz.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------
// Профессиональная дизайн-система «АльтСвязь»
// Сетка 8.dp, минимум рамок, спокойные поверхности.
// ---------------------------------------------------------------------------

// Светлая палитра
val LightBackground = Color(0xFFF4F6FA)
val LightSurface = Color(0xFFFFFFFF)
val LightDivider = Color(0xFFE5E9F0)
val LightTextPrimary = Color(0xFF0F172A)
val LightTextSecondary = Color(0xFF64748B)
val LightTextTertiary = Color(0xFF94A3B8)
val LightAccent = Color(0xFF1A6DFF)
val LightAccentEnd = Color(0xFF0D55D8)
val LightAccentSoft = Color(0xFFEBF3FF)
val LightFill = Color(0xFFEBF3FF)

// Тёмная палитра
val DarkBackground = Color(0xFF0B0F17)
val DarkSurface = Color(0xFF151B26)
val DarkDivider = Color(0xFF1E293B)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFF94A3B8)
val DarkTextTertiary = Color(0xFF64748B)
val DarkAccent = Color(0xFF1A6DFF)
val DarkAccentEnd = Color(0xFF0D55D8)
val DarkFill = Color(0xFF1E293B)

// Статусные цвета
val OnlineGreen = Color(0xFF10B981)
val Error = Color(0xFFDC2626)
val WarningAmber = Color(0xFFF59E0B)

// Семантические токены (следуют за AltThemeState.dark)
val Background: Color get() = if (AltThemeState.dark) DarkBackground else LightBackground
val SurfaceColor: Color get() = if (AltThemeState.dark) DarkSurface else LightSurface
val DividerColor: Color get() = if (AltThemeState.dark) DarkDivider else LightDivider
val TextPrimary: Color get() = if (AltThemeState.dark) DarkTextPrimary else LightTextPrimary
val TextSecondary: Color get() = if (AltThemeState.dark) DarkTextSecondary else LightTextSecondary
val TextTertiary: Color get() = if (AltThemeState.dark) DarkTextTertiary else LightTextTertiary
val FillColor: Color get() = if (AltThemeState.dark) DarkFill else LightFill
val Accent: Color get() = if (AltThemeState.dark) DarkAccent else LightAccent
val AccentGradientStart: Color get() = Accent
val AccentGradientEnd: Color get() = if (AltThemeState.dark) DarkAccentEnd else LightAccentEnd
