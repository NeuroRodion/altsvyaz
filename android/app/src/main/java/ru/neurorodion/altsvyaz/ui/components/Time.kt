package ru.neurorodion.altsvyaz.ui.components

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Пользователь «в сети» строго по реальному флагу is_online с сервера (heartbeat 25с/WebSocket). */
fun isRecentlyOnline(isOnline: Boolean, lastSeenSec: Long): Boolean = isOnline

private fun genderWas(gender: String?): String = when (gender?.trim()?.lowercase()) {
    "female", "ж", "f", "girl", "девушка" -> "была"
    "male", "м", "m", "boy", "парень" -> "был"
    else -> "был(а)"
}

/**
 * Короткая естественная подпись статуса в стиле Telegram / Truba:
 *  * в сети          -> «в сети»
 *  * < 1 мин         -> «была только что» / «был только что»
 *  * < 60 мин        -> «была 5 мин назад» / «был 5 мин назад»
 *  * < 24 ч          -> «была 2 ч назад» / «был 2 ч назад»
 *  * < 48 ч          -> «была вчера в HH:mm»
 *  * иначе           -> «была давно» / «был давно» / «был(а) давно»
 * Пол берётся из gender, если указан, иначе — «был(а)».
 */
fun formatShortStatus(isOnline: Boolean, lastSeenSec: Long, gender: String = ""): String {
    if (isOnline) return "в сети"
    val was = genderWas(gender)
    if (lastSeenSec <= 0) return "$was давно"
    val now = System.currentTimeMillis() / 1000L
    val diff = (now - lastSeenSec).coerceAtLeast(0L)
    return when {
        diff < 60L -> "$was только что"
        diff < 3600L -> "$was ${(diff / 60L).coerceAtLeast(1L)} мин назад"
        diff < 86_400L -> "$was ${(diff / 3600L).coerceAtLeast(1L)} ч назад"
        diff < 172_800L -> {
            val cal = Calendar.getInstance().apply { timeInMillis = lastSeenSec * 1000L }
            val time = String.format(
                Locale.getDefault(), "%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE),
            )
            "$was вчера в $time"
        }
        else -> "$was давно"
    }
}

/** Совместимость: прежняя функция форматирования статуса. */
fun formatLastSeen(isOnline: Boolean, lastSeenSec: Long): String =
    formatShortStatus(isOnline, lastSeenSec, "")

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
