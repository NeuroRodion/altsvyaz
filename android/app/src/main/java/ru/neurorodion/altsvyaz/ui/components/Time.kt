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
 * ЕДИНЫЙ форматер статуса присутствия для всех экранов приложения
 * (список чатов, шапка переписки, профиль собеседника).
 *
 * Считается строго от текущего времени устройства по числовому UTC timestamp
 * last_seen_ts (в секундах), который присылает сервер. Серверные текстовые
 * подписи online_label на клиенте не используются — только эта функция.
 *
 *  * isOnline        -> «в сети»
 *  * ts <= 0         -> «был(а) давно»
 *  * < 1 мин         -> «был(а) только что»
 *  * < 60 мин        -> «был(а) N мин назад» (N >= 1)
 *  * < 24 ч          -> «был(а) N ч назад» (N >= 1)
 *  * < 48 ч          -> «был(а) вчера в HH:mm»
 *  * иначе           -> «был(а) давно»
 * Пол берётся из gender, если указан, иначе — «был(а)».
 */
fun formatPresenceStatus(isOnline: Boolean, lastSeenTs: Long, gender: String = ""): String {
    if (isOnline) return "в сети"
    val was = genderWas(gender)
    if (lastSeenTs <= 0L) return "$was давно"
    val now = System.currentTimeMillis() / 1000L
    val diff = (now - lastSeenTs).coerceAtLeast(0L)
    return when {
        diff < 60L -> "$was только что"
        diff < 3600L -> "$was ${(diff / 60L).coerceAtLeast(1L)} мин назад"
        diff < 86_400L -> "$was ${(diff / 3600L).coerceAtLeast(1L)} ч назад"
        diff < 172_800L -> {
            val cal = Calendar.getInstance().apply { timeInMillis = lastSeenTs * 1000L }
            val time = String.format(
                Locale.getDefault(), "%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE),
            )
            "$was вчера в $time"
        }
        else -> "$was давно"
    }
}

/** Совместимость: старые вызовы сведены к единому formatPresenceStatus. */
fun formatShortStatus(isOnline: Boolean, lastSeenSec: Long, gender: String = ""): String =
    formatPresenceStatus(isOnline, lastSeenSec, gender)

/** Совместимость: прежняя функция форматирования статуса. */
fun formatLastSeen(isOnline: Boolean, lastSeenSec: Long): String =
    formatPresenceStatus(isOnline, lastSeenSec, "")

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
