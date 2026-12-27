package ru.neurorodion.altsvyaz.data

data class Person(
    val userKey: String,
    val nick: String,
    val code: String,
    val username: String = "",
    val isOnline: Boolean = false,
    val onlineLabel: String = "",
    /** Числовой UTC timestamp последнего визита в секундах (из last_seen_ts). */
    val lastSeenAt: Long = 0,
    val gender: String = "",
    val isTyping: Boolean = false,
    val batteryPct: Int = -1,
    val avatarUrl: String = "",
    val hasConversation: Boolean = false,
    val verified: Boolean = false,
    val publicKey: String = "",
    /** Превью последнего сообщения из /api/chats (может быть e2ee-строкой — расшифровывается в UI). */
    val lastMessage: String = "",
    /** Количество непрочитанных сообщений диалога. */
    val unreadCount: Int = 0,
)

data class Channel(
    val id: Long,
    val title: String,
    val description: String,
    val ownerKey: String,
    val createdAt: Long,
    val posts: List<ChannelPost> = emptyList(),
)

data class ChannelPost(
    val id: Long,
    val text: String,
    val createdAt: Long,
)

/** Официальный канал «АльтСвязь · Новости» в каталоге «Поиск каналов». */
data class OfficialChannelInfo(
    val title: String = "АльтСвязь · Новости",
    val subtitle: String = "Официальный канал обновлений",
    val verified: Boolean = true,
    val subscribed: Boolean = false,
    val subscribers: Int = 0,
    val isCreator: Boolean = false,
)

/** Результат единого поиска (GET /api/search?q=...): люди, каналы, официальный канал. */
data class SearchChannel(
    val id: String = "",
    val official: Boolean = false,
    val title: String = "",
    val description: String = "",
    val verified: Boolean = false,
    val subscribed: Boolean = false,
    val subscribers: Int = 0,
    val isCreator: Boolean = false,
    val ownerKey: String = "",
    val createdAt: Long = 0,
)

data class SearchResult(
    val people: List<Person> = emptyList(),
    val channels: List<SearchChannel> = emptyList(),
    val official: OfficialChannelInfo? = null,
)

/** Публичный каталог каналов (GET /api/channels/catalog). */
data class ChannelCatalog(
    val official: OfficialChannelInfo = OfficialChannelInfo(),
    val channels: List<Channel> = emptyList(),
)

data class Message(
    val id: Long,
    val text: String,
    val mine: Boolean,
    val senderNick: String,
    val created: String,
    val attachmentB64: String = "",
    val attachmentType: String = "text",
    val durationMs: Int = 0,
    /** Сгорающее сообщение: 0 — обычное, 10 — 10 сек, 60 — 1 минута. */
    val ttlSec: Int = 0,
    /** Unix-время (сек) автоматического удаления сгорающего сообщения; 0 — не сгорает. */
    val expiresAt: Double = 0.0,
    /** Реакция под сообщением: ❤️ / 🔥 / 👍 / 😂 (пусто — нет реакции). */
    val reaction: String = "",
    val reactionBy: String = "",
)

data class ChannelPostItem(
    val id: Long,
    val text: String,
    val createdAt: Long,
    val attachmentB64: String = "",
    val attachmentType: String = "text",
)

/** Оповещение о входе с нового устройства (GET /api/me → login_alerts). */
data class LoginAlert(
    val id: Int = 0,
    val device: String = "",
    val os: String = "",
    val ip: String = "",
    val city: String = "",
    val createdAt: Double = 0.0,
)

/** Анкета «Знакомства 18+» (GET /api/dating/feed). */
data class DatingProfile(
    val userKey: String = "",
    val friendCode: String = "",
    val username: String = "",
    val displayName: String = "",
    val age: Int = 0,
    val gender: String = "",
    val city: String = "",
    val goal: String = "",
    val bio: String = "",
    val avatarB64: String = "",
    val interests: List<String> = emptyList(),
    val isOnline: Boolean = false,
    val onlineLabel: String = "",
    val isVerified: Boolean = false,
    val isCreator: Boolean = false,
)

/** Активное устройство/сеанс пользователя (ответ /api/devices). */
data class DeviceInfo(
    val id: String = "",
    val device: String = "",
    val os: String = "",
    val ip: String = "",
    val city: String = "",
    val lastSeenTs: Double = 0.0,
    val isOnline: Boolean = false,
    val onlineLabel: String = "",
    val isCurrent: Boolean = false,
    val badge: String = "",
)

data class Story(
    val id: Long,
    val userId: String,
    val username: String,
    val displayName: String,
    val avatarB64: String,
    val imageB64: String,
    val caption: String,
    val createdAt: String,
    val expiresAt: String,
    val mine: Boolean = false,
    val privacy: String = "public",
)

data class RoomMembers(
    val totalCount: Int,
    val onlineCount: Int,
    val members: List<Person>,
)

fun initialsOf(name: String): String {
    var s = name.trim()
    if (s.startsWith("@")) s = s.substring(1)
    if (s.isEmpty()) return "?"
    val parts = s.split(Regex("[\\s._-]+")).filter { it.isNotEmpty() }
    if (parts.size >= 2) return (parts[0][0].toString() + parts[1][0].toString()).uppercase()
    return s.take(2).uppercase()
}

fun avatarColor(seed: String): Long {
    val s = if (seed.isEmpty()) "alt" else seed
    val pairs = longArrayOf(
        0xFF2563EB, 0xFF1D4ED8, 0xFF8B5CF6, 0xFF06A7A0, 0xFF0EA5E9,
        0xFFF59E0B, 0xFFEC4899, 0xFF10B981, 0xFFF97316, 0xFF6366F1,
    )
    var h = s.hashCode()
    if (h == Int.MIN_VALUE) h = 0
    return pairs[Math.abs(h % pairs.size)]
}

fun darken(color: Long): Long {
    val r = ((color shr 16) and 0xFF)
    val g = ((color shr 8) and 0xFF)
    val b = (color and 0xFF)
    return 0xFF000000L or ((r * 0.72).toLong() shl 16) or ((g * 0.72).toLong() shl 8) or (b * 0.82).toLong()
}
