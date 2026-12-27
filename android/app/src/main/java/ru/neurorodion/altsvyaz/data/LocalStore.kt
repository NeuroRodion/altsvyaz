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
    private const val MAX_AVATAR_STORED_CHARS = 24_000

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun chatsKey(userKey: String): String =
        KEY_CHATS_PREFIX + userKey.ifBlank { "default" }.trim()

    private fun personKey(p: Person): String =
        p.userKey.ifBlank { p.username.lowercase().ifBlank { p.code } }.trim()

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
     *  • для совпадающих собеседников берутся свежие серверные поля, а пустые
     *    значения (аватар, username, public_key, код) заполняются из локального кэша;
     *  • диалоги, которых временно нет в ответе сервера, сохраняются из кэша.
     */
    fun mergeChats(cached: List<Person>, remote: List<Person>): List<Person> {
        if (remote.isEmpty()) return cached
        if (cached.isEmpty()) return remote
        val localByKey = HashMap<String, Person>()
        cached.forEach { p ->
            val k = personKey(p)
            if (k.isNotEmpty()) localByKey[k] = p
        }
        val result = ArrayList<Person>(remote.size + cached.size)
        val seen = HashSet<String>()
        remote.forEach { r ->
            val k = personKey(r)
            val c = if (k.isNotEmpty()) localByKey[k] else null
            val merged = if (c != null) {
                r.copy(
                    nick = r.nick.ifBlank { c.nick },
                    code = r.code.ifBlank { c.code },
                    username = r.username.ifBlank { c.username },
                    onlineLabel = r.onlineLabel.ifBlank { c.onlineLabel },
                    lastSeenAt = maxOf(r.lastSeenAt, c.lastSeenAt),
                    gender = r.gender.ifBlank { c.gender },
                    batteryPct = if (r.batteryPct >= 0) r.batteryPct else c.batteryPct,
                    avatarUrl = r.avatarUrl.ifBlank { c.avatarUrl },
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
        cached.forEach { c ->
            val k = personKey(c)
            if (k.isEmpty() || k !in seen) result.add(c)
        }
        return result
    }
}
