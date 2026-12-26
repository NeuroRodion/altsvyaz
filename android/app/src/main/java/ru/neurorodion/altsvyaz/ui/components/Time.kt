package ru.neurorodion.altsvyaz.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Пользователь «в сети» строго по реальному флагу is_online с сервера (heartbeat). */
fun isRecentlyOnline(isOnline: Boolean, lastSeenSec: Long): Boolean = isOnline

/**
 * Живой статус собеседника: «в сети», если сервер прислал is_online = true;
 * иначе точное время выхода в локальном часовом поясе устройства:
 * «был(а) в сети в HH:mm» (сегодня), «был(а) вчера в HH:mm», «был(а) DD.MM в HH:mm».
 */
fun formatLastSeen(isOnline: Boolean, lastSeenSec: Long): String {
    if (isOnline) return "в сети"
    if (lastSeenSec <= 0) return "был(а) недавно"
    val cal = Calendar.getInstance().apply { timeInMillis = lastSeenSec * 1000L }
    val now = Calendar.getInstance()
    val timeText = String.format(
        Locale.getDefault(), "%02d:%02d",
        cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE),
    )
    val sameYear = cal.get(Calendar.YEAR) == now.get(Calendar.YEAR)
    val sameDay = sameYear && cal.get(Calendar.DAY_OF_YEAR) == now.get(Calendar.DAY_OF_YEAR)
    if (sameDay) {
        val diff = (System.currentTimeMillis() / 1000L - lastSeenSec).coerceAtLeast(0L)
        if (diff <= 60) return "был(а) в сети только что"
        return "был(а) в сети в $timeText"
    }
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    if (sameYear && cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)) {
        return "был(а) вчера в $timeText"
    }
    if (sameYear) {
        return String.format(
            Locale.getDefault(), "был(а) %02d.%02d в %s",
            cal.get(Calendar.DAY_OF_MONTH), cal.get(Calendar.MONTH) + 1, timeText,
        )
    }
    val fmt = SimpleDateFormat("dd.MM.yyyy, HH:mm", Locale.getDefault())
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
