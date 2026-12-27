package ru.neurorodion.altsvyaz.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Локальный кэш списка чатов (SharedPreferences, отдельно для каждого аккаунта).
 *
 * Нужен, чтобы фоновое обновление GET /api/chats при ошибке сети или пустом
 * ответе никогда не затирало уже показанные диалоги пустым списком:
 * локально кэшированные диалоги всегда объединяются (merge) с серверными.
 */
object LocalStore {
    private const val PREFS_NAME = "altsvyaz_local_store"
    private const val KEY_CHATS_PREFIX = "chats_v2_"
    private const val KEY_DELETED_PREFIX = "deleted_peers_v1_"
    private const val MAX_AVATAR_STORED_CHARS = 24_000

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun chatsKey(userKey: String): String =
        KEY_CHATS_PREFIX + userKey.ifBlank { "default" }.trim()

    private fun deletedKey(userKey: String): String =
        KEY_DELETED_PREFIX + userKey.ifBlank { "default" }.trim()

    /** Нормализованный идентификатор собеседника: нижний регистр, без ведущего @. */
    private fun normId(raw: String): String =
        raw.trim().lowercase().removePrefix("@").trim()

    private fun personKey(p: Person): String =
        p.userKey.ifBlank { p.username.lowercase().ifBlank { p.code } }.trim()

    /** Все идентификаторы собеседника (user_key, username, code, @username) в нормализованном виде. */
    fun peerIdentifiers(p: Person): List<String> {
        val ids = LinkedHashSet<String>()
        listOf(p.userKey, p.username, p.username, p.code).forEachIndexed { index, raw ->
            val n = normId(raw)
            if (n.isNotEmpty()) {
                ids.add(n)
                // username хранится без @, но ищем и по "@username"
                if (index == 1) ids.add("@$n")
            }
        }
        return ids.toList()
    }

    /** Собеседники, чьи чаты удалены локально: не возвращаются из кэша при обновлении. */
    fun loadDeletedPeers(context: Context, userKey: String): Set<String> {
        val raw = try {
            prefs(context).getString(deletedKey(userKey), "") ?: ""
        } catch (_: Exception) {
            ""
        }
        if (raw.isBlank()) return emptySet()
        return try {
            val arr = JSONArray(raw)
            val out = HashSet<String>(arr.length())
            for (i in 0 until arr.length()) {
                val id = arr.optString(i, "").trim().lowercase()
                if (id.isNotEmpty()) out.add(id)
            }
            out
        } catch (_: Exception) {
            emptySet()
        }
    }

    private fun saveDeletedPeers(context: Context, userKey: String, ids: Set<String>) {
        try {
            val arr = JSONArray()
            ids.forEach { arr.put(it) }
            prefs(context).edit().putString(deletedKey(userKey), arr.toString()).apply()
        } catch (_: Exception) {
            // Кэш — best-effort.
        }
    }

    /** Запоминает удалённых собеседников, чтобы mergeChats не вернул их снова. */
    fun addDeletedPeers(context: Context, userKey: String, identifiers: Collection<String>) {
        val added = identifiers.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (added.isEmpty()) return
        val next = loadDeletedPeers(context, userKey).toMutableSet()
        next.addAll(added)
        saveDeletedPeers(context, userKey, next)
    }

    /** Убирает собеседника из deletedPeers (например, при новом входящем сообщении). */
    fun removeDeletedPeer(context: Context, userKey: String, identifiers: Collection<String>) {
        val remove = identifiers.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (remove.isEmpty()) return
        val cur = loadDeletedPeers(context, userKey)
        if (cur.isEmpty()) return
        val next = cur.toMutableSet()
        var changed = false
        remove.forEach { id ->
            val bare = id.removePrefix("@")
            if (next.remove(id) or next.remove(bare) or next.remove("@$bare")) changed = true
        }
        if (changed) saveDeletedPeers(context, userKey, next)
    }

    /** Загружает локально кэшированные диалоги пользователя (последнее сохранённое состояние). */
    fun loadChats(context: Context, userKey: String): List<Person> {
        val raw = try {
            prefs(context).getString(chatsKey(userKey), "") ?: ""
        } catch (_: Exception) {
            ""
        }
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            val out = ArrayList<Person>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val uk = o.optString("userKey", "")
                val uname = o.optString("username", "")
                if (uk.isBlank() && uname.isBlank()) continue
                out.add(
                    Person(
                        userKey = uk,
                        nick = o.optString("nick", ""),
                        code = o.optString("code", ""),
                        username = uname,
                        isOnline = o.optBoolean("isOnline", false),
                        onlineLabel = o.optString("onlineLabel", ""),
                        lastSeenAt = o.optLong("lastSeenAt", 0L),
                        gender = o.optString("gender", ""),
                        // Живой индикатор «печатает...» не кэшируем: он приходит только по WS/API.
                        isTyping = false,
                        batteryPct = o.optInt("batteryPct", -1),
                        avatarUrl = o.optString("avatarUrl", ""),
                        hasConversation = o.optBoolean("hasConversation", true),
                        verified = o.optBoolean("verified", false),
                        publicKey = o.optString("publicKey", ""),
                    )
                )
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    /** Сохраняет актуальный список диалогов пользователя локально. */
    fun saveChats(context: Context, userKey: String, chats: List<Person>) {
        try {
            val arr = JSONArray()
            chats.take(300).forEach { p ->
                val o = JSONObject()
                o.put("userKey", p.userKey)
                o.put("nick", p.nick)
                o.put("code", p.code)
                o.put("username", p.username)
                o.put("isOnline", p.isOnline)
                o.put("onlineLabel", p.onlineLabel)
                o.put("lastSeenAt", p.lastSeenAt)
                o.put("gender", p.gender)
                o.put("batteryPct", p.batteryPct)
                // Большие base64-аватарки не раздуваем в SharedPreferences.
                o.put("avatarUrl", if (p.avatarUrl.length <= MAX_AVATAR_STORED_CHARS) p.avatarUrl else "")
                o.put("hasConversation", p.hasConversation)
                o.put("verified", p.verified)
                o.put("publicKey", p.publicKey)
                arr.put(o)
            }
            prefs(context).edit().putString(chatsKey(userKey), arr.toString()).apply()
        } catch (_: Exception) {
            // Кэш — best-effort, ошибка записи не должна ронять экран чатов.
        }
    }

    /**
     * Объединяет локально кэшированные диалоги с серверными.
     *  • пустой серверный ответ (ошибка сети / пустой список) НИКОГДА не затирает кэш;
     *  • для совпадающих собеседников берутся свежие серверные isOnline, lastSeenTs
     *    и avatarUrl — старый кэш их не перекрывает; остальные пустые значения
     *    (username, public_key, код) заполняются из локального кэша;
     *  • удалённые локально чаты (deletedPeers) не возвращаются ни из сервера, ни из кэша;
     *  • если сервер вернул непустой список чатов, кэшированные диалоги, которых
     *    в нём нет (старые удалённые аккаунты), удаляются без возврата.
     */
    fun mergeChats(
        cached: List<Person>,
        remote: List<Person>,
        deletedPeers: Set<String> = emptySet(),
    ): List<Person> {
        val deleted = deletedPeers.map { it.trim().lowercase() }.filter { it.isNotEmpty() }.toSet()
        fun isDeleted(p: Person): Boolean =
            deleted.isNotEmpty() && peerIdentifiers(p).any { it in deleted }
        val cachedVisible = if (deleted.isEmpty()) cached else cached.filterNot { isDeleted(it) }
        val remoteVisible = if (deleted.isEmpty()) remote else remote.filterNot { isDeleted(it) }
        if (remoteVisible.isEmpty()) return cachedVisible
        if (cachedVisible.isEmpty()) return remoteVisible
        val localByKey = HashMap<String, Person>()
        cachedVisible.forEach { p ->
            val k = personKey(p)
            if (k.isNotEmpty()) localByKey[k] = p
        }
        val result = ArrayList<Person>(remoteVisible.size + cachedVisible.size)
        val seen = HashSet<String>()
        remoteVisible.forEach { r ->
            val k = personKey(r)
            val c = if (k.isNotEmpty()) localByKey[k] else null
            val merged = if (c != null) {
                r.copy(
                    nick = r.nick.ifBlank { c.nick },
                    code = r.code.ifBlank { c.code },
                    username = r.username.ifBlank { c.username },
                    // Свежие статус, время визита и аватар — всегда с сервера.
                    isOnline = r.isOnline,
                    lastSeenAt = r.lastSeenAt,
                    avatarUrl = r.avatarUrl,
                    onlineLabel = r.onlineLabel.ifBlank { c.onlineLabel },
                    gender = r.gender.ifBlank { c.gender },
                    batteryPct = if (r.batteryPct >= 0) r.batteryPct else c.batteryPct,
                    hasConversation = r.hasConversation || c.hasConversation,
                    verified = r.verified || c.verified,
                    publicKey = r.publicKey.ifBlank { c.publicKey },
                )
            } else {
                r
            }
            result.add(merged)
            if (k.isNotEmpty()) seen.add(k)
        }
        // Сервер вернул актуальный непустой список: старые кэшированные диалоги,
        // которых в нём нет (удалённые аккаунты), больше не возвращаем.
        return result
    }
}
