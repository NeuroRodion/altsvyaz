package ru.neurorodion.altsvyaz.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Настройки оформления чатов (Настройки → Оформление).
 * Сохраняются синхронно через SharedPreferences.Editor.commit(), чтобы выбор
 * применялся мгновенно и не терялся при перезапуске приложения.
 */
object PrefsManager {
    private const val NAME = "altsvyaz_chat_appearance"
    private const val KEY_BG_THEME = "chat_bg_theme"
    private const val KEY_BG_PHOTO = "chat_bg_photo"
    private const val KEY_BUBBLE_ACCENT = "chat_bubble_accent"

    /** Готовая тема фона чата. */
    data class BgTheme(
        val id: Int,
        val title: String,
        val subtitle: String,
        val light: Boolean = true,
    )

    /** Акцент пузырей своих сообщений. */
    data class BubbleAccent(
        val key: String,
        val title: String,
        val hex: String,
    )

    /** 5 готовых тем фона чатов. */
    val bgThemes: List<BgTheme> = listOf(
        BgTheme(0, "Классический АльтСвязь", "Мягкий фирменный паттерн", true),
        BgTheme(1, "Чистый белый", "Минимализм без узора", true),
        BgTheme(2, "Небесный градиент", "Лёгкий голубой переход", true),
        BgTheme(3, "Мягкий мятный", "Спокойный зелёный оттенок", true),
        BgTheme(4, "Тёмный графит", "Тёмный фон для вечерних чатов", false),
    )

    /** 4 акцента цвета своих сообщений. */
    val bubbleAccents: List<BubbleAccent> = listOf(
        BubbleAccent("blue", "Синий", "#2563EB"),
        BubbleAccent("emerald", "Изумрудный", "#0D9488"),
        BubbleAccent("indigo", "Индиго", "#4F46E5"),
        BubbleAccent("graphite", "Графит", "#1E293B"),
    )

    // Реактивное состояние для мгновенного применения во всех открытых чатах.
    var bgTheme by mutableStateOf(0)
        private set
    var bgPhotoPath by mutableStateOf("")
        private set
    var bubbleAccentKey by mutableStateOf("blue")
        private set

    private var prefs: SharedPreferences? = null

    /**
     * Инициализация при старте приложения (Application / MainApp).
     * Повреждённые/несовместимые значения старых SharedPreferences не крашат
     * запуск: отбрасываем их и безопасно возвращаемся к дефолтам.
     */
    fun init(context: Context) {
        if (prefs != null) return
        try {
            val sp = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
            val theme = sp.getInt(KEY_BG_THEME, 0)
            val photo = sp.getString(KEY_BG_PHOTO, "") ?: ""
            val accent = sp.getString(KEY_BUBBLE_ACCENT, "blue") ?: "blue"
            val accentValid = bubbleAccents.any { it.key == accent }
            val themeValid = theme in 0..bgThemes.lastIndex
            if (!themeValid || !accentValid) {
                throw IllegalStateException("Невалидные значения в SharedPreferences: theme=$theme accent=$accent")
            }
            prefs = sp
            bgTheme = theme
            bgPhotoPath = photo
            bubbleAccentKey = accent
        } catch (e: Exception) {
            // Старые настройки повреждены/несовместимы — безопасно сбрасываем на дефолты.
            prefs = null
            try {
                val sp = context.applicationContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)
                sp.edit()
                    .putInt(KEY_BG_THEME, 0)
                    .putString(KEY_BG_PHOTO, "")
                    .putString(KEY_BUBBLE_ACCENT, "blue")
                    .commit()
                prefs = sp
            } catch (_: Exception) { }
            bgTheme = 0
            bgPhotoPath = ""
            bubbleAccentKey = "blue"
        }
    }

    fun selectBgTheme(value: Int) {
        val safe = value.coerceIn(0, bgThemes.lastIndex)
        bgTheme = safe
        // Выбор готовой темы сбрасывает пользовательское фото обоев.
        bgPhotoPath = ""
        try {
            prefs?.edit()?.putInt(KEY_BG_THEME, safe)?.putString(KEY_BG_PHOTO, "")?.commit()
        } catch (_: Exception) { }
    }

    fun setBgPhoto(path: String) {
        bgPhotoPath = path
        try {
            prefs?.edit()?.putString(KEY_BG_PHOTO, path)?.commit()
        } catch (_: Exception) { }
    }

    fun setBubbleAccent(key: String) {
        val safe = bubbleAccents.firstOrNull { it.key == key }?.key ?: "blue"
        bubbleAccentKey = safe
        try {
            prefs?.edit()?.putString(KEY_BUBBLE_ACCENT, safe)?.commit()
        } catch (_: Exception) { }
    }

    /** Цвет пузыря своих сообщений по выбранному акценту. */
    fun bubbleColorArgb(): Long = when (bubbleAccentKey) {
        "emerald" -> 0xFF0D9488
        "indigo" -> 0xFF4F46E5
        "graphite" -> 0xFF1E293B
        else -> 0xFF2563EB
    }

    fun currentTheme(): BgTheme = bgThemes.getOrElse(bgTheme) { bgThemes[0] }
}
