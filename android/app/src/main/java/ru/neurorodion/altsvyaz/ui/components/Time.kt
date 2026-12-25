package ru.neurorodion.altsvyaz.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Пользователь «в сети», если активность была меньше 3 минут назад. */
fun isRecentlyOnline(isOnline: Boolean, lastSeenSec: Long): Boolean {
    if (isOnline) return true
    if (lastSeenSec <= 0) return false
    val now = System.currentTimeMillis() / 1000L
    return (now - lastSeenSec) < 180
}

fun formatLastSeen(isOnline: Boolean, lastSeenSec: Long): String {
    if (isOnline) return "в сети"
    if (lastSeenSec <= 0) return "—"
    val now = System.currentTimeMillis() / 1000L
    val diff = now - lastSeenSec
    if (diff < 180) return "в сети"
    if (diff < 3600) return "был(а) только что"
    val cal = Calendar.getInstance()
    cal.timeInMillis = lastSeenSec * 1000L
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance()
    yesterday.add(Calendar.DAY_OF_YEAR, -1)
    val timeFmt = "%02d:%02d"
    val timeText = String.format(Locale.getDefault(), timeFmt, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    if (cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) && cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)) {
        return "сегодня в $timeText"
    }
    if (cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) && cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR)) {
        return "вчера в $timeText"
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
