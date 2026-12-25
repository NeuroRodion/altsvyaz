package ru.neurorodion.altsvyaz.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Пользователь «в сети», если активность была не больше 60 секунд назад. */
fun isRecentlyOnline(isOnline: Boolean, lastSeenSec: Long): Boolean {
    if (isOnline) return true
    if (lastSeenSec <= 0) return false
    val now = System.currentTimeMillis() / 1000L
    return (now - lastSeenSec) <= 60
}

private fun pluralRu(n: Int, one: String, few: String, many: String): String {
    val a = kotlin.math.abs(n)
    return when {
        a % 10 == 1 && a % 100 != 11 -> one
        a % 10 in 2..4 && a % 100 !in 12..14 -> few
        else -> many
    }
}

/**
 * Точный статус «был(а) …»: «в сети» (≤ 60 сек), «был(а) только что» (< 2 мин),
 * «был(а) N минут назад» (< 60 мин), «был(а) N часов назад» (< 24 ч),
 * «был(а) вчера в HH:mm» (< 48 ч), иначе дата.
 */
fun formatLastSeen(isOnline: Boolean, lastSeenSec: Long): String {
    if (isOnline) return "в сети"
    if (lastSeenSec <= 0) return "—"
    val now = System.currentTimeMillis() / 1000L
    val diff = (now - lastSeenSec).coerceAtLeast(0L)
    if (diff <= 60) return "был(а) только что"
    if (diff < 120) return "был(а) только что"
    if (diff < 3600) {
        val minutes = (diff / 60).toInt().coerceAtLeast(1)
        return "был(а) $minutes ${pluralRu(minutes, "минуту", "минуты", "минут")} назад"
    }
    if (diff < 24 * 3600) {
        val hours = (diff / 3600).toInt().coerceAtLeast(1)
        return "был(а) $hours ${pluralRu(hours, "час", "часа", "часов")} назад"
    }
    val cal = Calendar.getInstance()
    cal.timeInMillis = lastSeenSec * 1000L
    val yesterday = Calendar.getInstance()
    yesterday.add(Calendar.DAY_OF_YEAR, -1)
    val timeText = String.format(
        Locale.getDefault(), "%02d:%02d",
        cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE),
    )
    if (cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
        cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)
    ) {
        return "был(а) вчера в $timeText"
    }
    val fmt = SimpleDateFormat("d MMM, HH:mm", Locale.getDefault())
    return "был(а) ${fmt.format(java.util.Date(lastSeenSec * 1000L))}"
}

fun relativeTime(epochMs: Long): String {
    if (epochMs <= 0) return ""
    val diff = System.currentTimeMillis() - epochMs
    return when {
        diff < 60_000 -> "только что"
        diff < 3_600_000 -> "${diff / 60_000} мин"
        diff < 86_400_000 -> "${diff / 3_600_000} ч"
        else -> SimpleDateFormat("d.MM", Locale.getDefault()).format(java.util.Date(epochMs))
    }
}

fun dateTimeFromMillis(epochMs: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(java.util.Date(epochMs))
