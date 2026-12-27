package ru.neurorodion.altsvyaz.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import ru.neurorodion.altsvyaz.net.ApiClient
import ru.neurorodion.altsvyaz.net.Json

/** Числовой UTC timestamp последнего визита в секундах: last_seen_ts, иначе last_seen_at. */
private fun lastSeenSec(o: JSONObject): Long {
    val ts = o.optDouble("last_seen_ts", 0.0)
    if (ts > 0.0) return ts.toLong()
    return o.optLong("last_seen_at", 0L)
}

/** Repository that wraps all network calls. */
class NetworkRepository(private val session: Session) {

    init {
        ApiClient.sessionTokenProvider = { session.sessionToken }
    }

    suspend fun authQuick(
        username: String,
        password: String,
        displayName: String,
        age: Int = 18,
        encryptedKeyBackup: String = "",
    ): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val body = JSONObject().apply {
                put("username", username)
                put("password", password)
                put("display_name", displayName)
                put(
                    "device_model",
                    android.os.Build.MANUFACTURER.orEmpty().trim() + " " + android.os.Build.MODEL.orEmpty().trim(),
                )
                put("device_os", "Android " + android.os.Build.VERSION.RELEASE)
                put("age", age)
                if (encryptedKeyBackup.isNotBlank()) put("encrypted_key_backup", encryptedKeyBackup)
            }
            val raw = ApiClient.request("POST", "/api/auth/quick", body.toString(), session.userKey, session.deviceFp)
            val o = Json.obj(raw)
            o to Json.bool(o, "ok")
        }

    /** Живая проверка @username: свободен ли ник или это вход в существующий аккаунт. */
    suspend fun checkUsername(username: String): JSONObject? = withContext(Dispatchers.IO) {
        val u = username.trim().lowercase().removePrefix("@")
        val raw = ApiClient.request(
            "GET",
            "/api/chat/profile/check?username=" + java.net.URLEncoder.encode(u, "UTF-8"),
            null, session.userKey, session.deviceFp,
        )
        Json.obj(raw)
    }

    /** Сохранить зашифрованный мастер-ключом из пароля бэкап приватного ключа E2EE. */
    suspend fun backupE2eeKey(encryptedBackup: String): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        if (encryptedBackup.isBlank()) return@withContext (null to false)
        val raw = ApiClient.request(
            "POST", "/api/e2ee/backup_key",
            Json.body("encrypted_key_backup", encryptedBackup),
            session.userKey, session.deviceFp,
        )
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /** Публикация публичного ключа устройства для E2EE (закрытый ключ не покидает телефон). */
    suspend fun publishPublicKey(publicKey: String): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val body = Json.body("public_key", publicKey)
        val raw = ApiClient.request("POST", "/api/keys/publish", body, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /**
     * Возвращает публичный ключ устройства (гарантирует создание пары ключей) и публикует его на сервере,
     * если он ещё не опубликован. Закрытый ключ никогда не покидает телефон.
     * Возвращает публичный ключ (или пустую строку при ошибке).
     */
    suspend fun publishOwnKey(context: android.content.Context): String = withContext(Dispatchers.IO) {
        val ctx = context.applicationContext
        val pub = ru.neurorodion.altsvyaz.data.CryptoE2EE.ensureKeys(ctx, session.userKey)
        if (pub.isEmpty()) return@withContext ""
        if (ru.neurorodion.altsvyaz.data.CryptoE2EE.needsPublish(ctx, session.userKey, pub)) {
            try {
                val (_, ok) = publishPublicKey(pub)
                if (ok) ru.neurorodion.altsvyaz.data.CryptoE2EE.markPublished(ctx, session.userKey, pub)
            } catch (_: Exception) {
                // Публикация — best-effort; закрытый ключ остаётся локальным.
            }
        }
        pub
    }

    /** Живой heartbeat: отмечает пользователя «в сети» (каждые 15 сек, пока приложение на экране). */
    suspend fun presencePing(): Boolean = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("POST", "/api/users/heartbeat", "{}", session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        Json.bool(o, "ok")
    }

    /** Перевод в офлайн при сворачивании приложения (ON_STOP) или разрыве связи. */
    suspend fun presenceOffline(): Boolean = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("POST", "/api/users/offline", "{}", session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        Json.bool(o, "ok")
    }

    /** «Кто может писать мне»: all | contacts | nobody, уведомления о входах и PRO-приватность. */
    suspend fun updatePrivacy(
        dmPrivacy: String? = null,
        notifyNewLogins: Boolean? = null,
        invisible: Boolean? = null,
        hidePhotoFromStrangers: Boolean? = null,
        denyStrangersCalls: Boolean? = null,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        if (dmPrivacy != null) o.put("dm_privacy", dmPrivacy)
        if (notifyNewLogins != null) o.put("notify_new_logins", notifyNewLogins)
        if (invisible != null) o.put("invisible", invisible)
        if (hidePhotoFromStrangers != null) o.put("hide_photo_from_strangers", hidePhotoFromStrangers)
        if (denyStrangersCalls != null) o.put("deny_strangers_calls", denyStrangersCalls)
        val raw = ApiClient.request("POST", "/api/privacy/update", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        if (Json.bool(resp, "ok")) {
            if (dmPrivacy != null) session.dmPrivacy = dmPrivacy
            if (notifyNewLogins != null) session.notifyNewLogins = notifyNewLogins
            if (invisible != null) session.isInvisible = invisible
            if (hidePhotoFromStrangers != null) session.hidePhotoFromStrangers = hidePhotoFromStrangers
            if (denyStrangersCalls != null) session.denyStrangersCalls = denyStrangersCalls
        }
        resp to Json.bool(resp, "ok")
    }

    /** Пометить оповещения о новых входах прочитанными (POST /api/alerts/ack). */
    suspend fun ackAlerts(ids: List<Int> = emptyList()): Boolean = withContext(Dispatchers.IO) {
        val o = JSONObject()
        if (ids.isNotEmpty()) {
            val arr = org.json.JSONArray()
            ids.forEach { arr.put(it) }
            o.put("ids", arr)
        }
        val raw = ApiClient.request("POST", "/api/alerts/ack", o.toString(), session.userKey, session.deviceFp)
        Json.bool(Json.obj(raw), "ok")
    }

    /** Сброс забытого пароля по резервному коду ALT-XXXX-XXXX (POST /api/auth/recover). */
    suspend fun resetPassword(
        login: String,
        recoveryCode: String,
        newPassword: String,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val body = Json.body(
            "username", login.trim().removePrefix("@"),
            "login", login.trim(),
            "recovery_code", recoveryCode.trim().uppercase(),
            "new_password", newPassword,
            "password", newPassword,
        )
        val raw = ApiClient.request("POST", "/api/auth/recover", body, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /** Зафиксировать на сервере возраст < 18 (навсегда, для userId и устройства). */
    suspend fun flagUnderage(): Boolean = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("POST", "/api/age/flag-underage", "{}", session.userKey, session.deviceFp)
        Json.bool(Json.obj(raw), "ok")
    }

    /** Создатель разблокирует раздел «Знакомства 18+» для пользователя (POST /api/admin/age-unblock). */
    suspend fun adminAgeUnblock(userKey: String = "", username: String = ""): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            if (userKey.isNotBlank()) o.put("user_key", userKey)
            if (username.isNotBlank()) o.put("username", username)
            val raw = ApiClient.request("POST", "/api/admin/age-unblock", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    /** Сохранить анкету «Знакомства 18+». */
    suspend fun saveDatingProfile(
        age: Int,
        gender: String,
        city: String,
        goal: String,
        bio: String,
        displayName: String,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("age", age)
        o.put("gender", gender)
        o.put("city", city)
        o.put("goal", goal)
        o.put("bio", bio)
        o.put("display_name", displayName)
        if (session.username.isNotEmpty()) o.put("username", session.username)
        val raw = ApiClient.request("POST", "/api/dating/profile", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /** Сырой ответ ленты 18+ (для проверки серверного запрета age_blocked). */
    suspend fun datingFeedJson(): JSONObject = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/dating/feed", null, session.userKey, session.deviceFp)
        Json.obj(raw)
    }

    /** Анкеты 18+ с фильтрами gender (all/female/male), city (пусто / my / название) и возрастом ageMin..ageMax. */
    suspend fun datingFeed(
        gender: String = "all",
        city: String = "",
        ageMin: Int? = null,
        ageMax: Int? = null,
    ): Triple<List<DatingProfile>, DatingProfile?, List<String>> =
        withContext(Dispatchers.IO) {
            var url = "/api/dating/feed?gender=" + java.net.URLEncoder.encode(gender, "UTF-8")
            if (city.isNotBlank()) url += "&city=" + java.net.URLEncoder.encode(city, "UTF-8")
            if (ageMin != null) url += "&age_min=$ageMin"
            if (ageMax != null) url += "&age_max=$ageMax"
            val raw = ApiClient.request("GET", url, null, session.userKey, session.deviceFp)
            val o = Json.obj(raw)
            val arr = o.optJSONArray("profiles")
            val out = mutableListOf<DatingProfile>()
            if (arr != null) for (i in 0 until arr.length()) {
                val p = arr.optJSONObject(i) ?: continue
                val pUsername = Json.get(p, "username")
                val pName = Json.get(p, "display_name")
                out.add(
                    DatingProfile(
                        userKey = Json.get(p, "user_key"),
                        friendCode = Json.get(p, "friend_code"),
                        username = pUsername,
                        displayName = pName,
                        age = p.optInt("age", 0),
                        gender = Json.get(p, "gender"),
                        city = Json.get(p, "city"),
                        goal = Json.get(p, "goal"),
                        bio = Json.get(p, "bio"),
                        avatarB64 = Json.get(p, "avatar_b64"),
                        interests = jsonStringList(p.optJSONArray("interests")),
                        isOnline = p.optBoolean("is_online", false),
                        onlineLabel = Json.get(p, "online_label"),
                        isVerified = p.optBoolean("is_verified", false) || p.optBoolean("verified", false),
                        isCreator = p.optBoolean("is_creator", false) ||
                            ru.neurorodion.altsvyaz.DeviceUtils.isCreator(pUsername, pName),
                    )
                )
            }
            val mineObj = o.optJSONObject("my_profile")
            val mine = mineObj?.let {
                DatingProfile(
                    userKey = Json.get(it, "user_key"),
                    username = Json.get(it, "username"),
                    displayName = Json.get(it, "display_name"),
                    age = it.optInt("age", 0),
                    gender = Json.get(it, "gender"),
                    city = Json.get(it, "city"),
                    goal = Json.get(it, "goal"),
                    bio = Json.get(it, "bio"),
                    avatarB64 = Json.get(it, "avatar_b64"),
                    interests = jsonStringList(it.optJSONArray("interests")),
                )
            }
            val myInterests = jsonStringList(o.optJSONArray("my_interests"))
            Triple(out, mine, myInterests)
        }

    private fun jsonStringList(arr: org.json.JSONArray?): List<String> {
        if (arr == null) return emptyList()
        val out = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val t = arr.optString(i, "").trim()
            if (t.isNotEmpty()) out.add(t)
        }
        return out
    }

    /** Список активных устройств/сеансов текущего пользователя. */
    suspend fun devices(): List<DeviceInfo> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/auth/devices", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("devices")
        val out = mutableListOf<DeviceInfo>()
        if (arr != null) for (i in 0 until arr.length()) {
            val d = arr.optJSONObject(i) ?: continue
            out.add(
                DeviceInfo(
                    id = Json.get(d, "id"),
                    device = Json.get(d, "device"),
                    os = Json.get(d, "os"),
                    ip = Json.get(d, "ip"),
                    city = Json.get(d, "city"),
                    lastSeenTs = d.optDouble("last_seen_ts", 0.0),
                    isOnline = d.optBoolean("is_online", false),
                    onlineLabel = Json.get(d, "online_label"),
                    isCurrent = d.optBoolean("is_current", false),
                    badge = Json.get(d, "badge"),
                )
            )
        }
        out
    }

    /** Завершает все остальные сеансы пользователя (кроме текущего). */
    suspend fun terminateOtherSessions(): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("POST", "/api/auth/logout_others", "{}", session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /** Статус автоматической проверки личности и персональный код ALTSVYAZ-XXXX. */
    suspend fun verificationStatus(): JSONObject = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/verification/status", null, session.userKey, session.deviceFp)
        Json.obj(raw)
    }

    /** Автоматическая проверка подлинности по ссылке на официальную страницу. */
    suspend fun autoCheckVerification(url: String): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val body = Json.body("url", url.trim())
        val raw = ApiClient.request("POST", "/api/verification/auto-check", body, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    suspend fun friends(): List<Person> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/friends", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("friends")
        val out = mutableListOf<Person>()
        if (arr != null) for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            out.add(
                Person(
                    userKey = Json.get(p, "user_key"),
                    nick = Json.get(p, "nick").ifEmpty { Json.get(p, "username") },
                    code = Json.get(p, "code"),
                    username = Json.get(p, "username"),
                    isOnline = p.optBoolean("is_online", false),
                    onlineLabel = Json.get(p, "online_label"),
                    lastSeenAt = lastSeenSec(p),
                    gender = Json.get(p, "gender"),
                    isTyping = p.optBoolean("is_typing", false),
                    batteryPct = p.optInt("battery_pct", -1),
                    avatarUrl = Json.get(p, "avatar_url"),
                    hasConversation = p.optBoolean("has_conversation", false),
                    verified = p.optBoolean("verified", false) || p.optBoolean("is_verified", false),
                    publicKey = Json.get(p, "public_key"),
                )
            )
        }
        out
    }

    suspend fun activePeople(): List<Person> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/chat/people", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("people")
        val out = mutableListOf<Person>()
        if (arr != null) for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            out.add(
                Person(
                    userKey = Json.get(p, "user_key"),
                    nick = Json.get(p, "nick").ifEmpty { Json.get(p, "username") },
                    code = Json.get(p, "code"),
                    username = Json.get(p, "username"),
                    isOnline = p.optBoolean("is_online", false),
                    onlineLabel = Json.get(p, "online_label"),
                    lastSeenAt = lastSeenSec(p),
                    gender = Json.get(p, "gender"),
                    isTyping = p.optBoolean("is_typing", false),
                    batteryPct = p.optInt("battery_pct", -1),
                    avatarUrl = Json.get(p, "avatar_url"),
                    hasConversation = p.optBoolean("has_conversation", false),
                    verified = p.optBoolean("verified", false) || p.optBoolean("is_verified", false),
                    publicKey = Json.get(p, "public_key"),
                )
            )
        }
        out
    }

    /** Список диалогов с сервера: GET /api/chats (только реальные переписки). */
    suspend fun chats(): List<Person> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/chats", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("conversations") ?: o.optJSONArray("chats")
        val out = mutableListOf<Person>()
        if (arr != null) for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val type = p.optString("type", "user")
            val uk = Json.get(p, "user_key").ifBlank { if (type == "user") p.optString("id", "") else "" }
            if (type != "user" || uk.isBlank()) continue
            out.add(
                Person(
                    userKey = uk,
                    nick = p.optString("nick", "").ifEmpty {
                        p.optString("title", "").ifEmpty { p.optString("username", "") }
                    },
                    code = Json.get(p, "code"),
                    username = Json.get(p, "username"),
                    isOnline = p.optBoolean("is_online", false),
                    onlineLabel = Json.get(p, "online_label"),
                    lastSeenAt = lastSeenSec(p),
                    gender = Json.get(p, "gender"),
                    isTyping = p.optBoolean("is_typing", false),
                    batteryPct = p.optInt("battery_pct", -1),
                    avatarUrl = Json.get(p, "avatar_url"),
                    hasConversation = true,
                    verified = p.optBoolean("verified", false) || p.optBoolean("is_verified", false),
                    publicKey = Json.get(p, "public_key"),
                    lastMessage = p.optJSONObject("last_message")?.let { Json.get(it, "text") }
                        ?: p.optString("last_message", ""),
                    unreadCount = p.optInt("unread_count", 0),
                )
            )
        }
        out
    }

    suspend fun searchPeople(q: String = ""): List<Person> = searchDirectory(q).first

    /**
     * Общий поиск (GET /api/users/search?q=...): люди + официальный канал
     * «АльтСвязь · Новости», если запрос относится к нему (сервер сам решает).
     */
    suspend fun searchDirectory(q: String = ""): Pair<List<Person>, JSONObject?> = withContext(Dispatchers.IO) {
        if (q.isBlank()) return@withContext emptyList<Person>() to null
        val endpoint = "/api/users/search?q=" + java.net.URLEncoder.encode(q, "UTF-8")
        val raw = ApiClient.request("GET", endpoint, null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("people")
        val out = mutableListOf<Person>()
        if (arr != null) for (i in 0 until arr.length()) {
            val p = arr.optJSONObject(i) ?: continue
            val uk = Json.get(p, "user_key")
            if (uk == session.userKey) continue
            out.add(
                Person(
                    userKey = uk,
                    nick = Json.get(p, "display_name").ifEmpty { Json.get(p, "nick") },
                    code = Json.get(p, "code"),
                    username = Json.get(p, "username"),
                    isOnline = p.optBoolean("is_online", false),
                    onlineLabel = Json.get(p, "online_label"),
                    lastSeenAt = lastSeenSec(p),
                    gender = Json.get(p, "gender"),
                    isTyping = p.optBoolean("is_typing", false),
                    batteryPct = p.optInt("battery_pct", -1),
                    avatarUrl = Json.get(p, "avatar_url"),
                    hasConversation = p.optBoolean("has_conversation", false),
                    verified = p.optBoolean("verified", false) || p.optBoolean("is_verified", false),
                    publicKey = Json.get(p, "public_key"),
                )
            )
        }
        out to o.optJSONObject("channel")
    }

    suspend fun dmMessages(code: String): Pair<List<Message>, Map<String, Any>?> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request(
            "GET", "/api/dm?code=" + java.net.URLEncoder.encode(code, "UTF-8"),
            null, session.userKey, session.deviceFp
        )
        val o = Json.obj(raw)
        val arr = o.optJSONArray("messages")
        val msgs = mutableListOf<Message>()
        if (arr != null) for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            msgs.add(
                Message(
                    id = m.optLong("id", 0),
                    text = Json.get(m, "text"),
                    mine = m.optBoolean("mine", false),
                    senderNick = Json.get(m, "nick"),
                    created = Json.get(m, "created"),
                    attachmentB64 = Json.get(m, "attachment_b64"),
                    attachmentType = Json.get(m, "attachment_type").ifEmpty { "text" },
                    durationMs = m.optInt("duration_ms", 0),
                    ttlSec = m.optInt("ttl_sec", 0),
                    expiresAt = m.optDouble("expires_at", 0.0),
                    reaction = Json.get(m, "reaction"),
                    reactionBy = Json.get(m, "reaction_by"),
                )
            )
        }
        val peer = o.optJSONObject("peer")
        val peerInfo: Map<String, Any>? = peer?.let {
            mapOf(
                "is_online" to it.optBoolean("is_online", false),
                "online_label" to it.optString("online_label", ""),
                "last_seen_at" to it.optLong("last_seen_at", 0),
                "last_seen_ts" to it.optDouble("last_seen_ts", 0.0),
                "gender" to it.optString("gender", ""),
                "is_typing" to it.optBoolean("is_typing", false),
                "battery_pct" to it.optInt("battery_pct", -1),
                "avatar_url" to it.optString("avatar_url", ""),
                "public_key" to it.optString("public_key", ""),
                "user_key" to it.optString("user_key", ""),
                "username" to it.optString("username", ""),
            )
        }
        msgs to peerInfo
    }

    suspend fun sendDm(
        code: String,
        text: String,
        attachmentB64: String = "",
        attachmentType: String = "text",
        durationMs: Int = 0,
        ttlSec: Int = 0,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = org.json.JSONObject()
        o.put("code", code)
        o.put("text", text)
        if (attachmentB64.isNotEmpty()) o.put("attachment_b64", attachmentB64)
        if (attachmentType.isNotEmpty()) o.put("attachment_type", attachmentType)
        if (durationMs > 0) o.put("duration_ms", durationMs)
        // Сгорающее сообщение: 10 сек или 60 сек (0 — обычное).
        if (ttlSec > 0) o.put("ttl_sec", ttlSec)
        val raw = ApiClient.request("POST", "/api/dm", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /** Живой индикатор «✍️ печатает...»: сообщает серверу, что мы печатаем собеседнику (TTL 4 сек). */
    suspend fun dmTyping(code: String): Boolean = withContext(Dispatchers.IO) {
        if (code.isBlank()) return@withContext false
        val raw = ApiClient.request(
            "POST", "/api/dm/typing",
            Json.body("code", code.trim()), session.userKey, session.deviceFp,
        )
        Json.bool(Json.obj(raw), "ok")
    }

    /** Реакция на сообщение (❤️ / 🔥 / 👍 / 😂). Повторный тап той же реакции — снимает её. */
    suspend fun reactMessage(messageId: Long, emoji: String): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("message_id", messageId)
            o.put("emoji", emoji)
            val raw = ApiClient.request("POST", "/api/dm/react", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    /**
     * Удаление сообщения (POST /api/messages/delete).
     * scope = "all" — удалить у всех (своё сообщение / пост владельца канала),
     * scope = "self" — скрыть только у себя.
     * room: "dm" | "channel" | "userchannel:<id>" | "public", peer — код собеседника для лички.
     */
    suspend fun deleteMessage(
        messageId: Long,
        scope: String = "all",
        room: String = "",
        peer: String = "",
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("message_id", messageId)
        o.put("scope", scope)
        if (room.isNotBlank()) o.put("room", room)
        if (peer.isNotBlank()) o.put("peer", peer)
        val raw = ApiClient.request(
            "POST", "/api/messages/delete", o.toString(), session.userKey, session.deviceFp,
            bearerAuth = true,
        )
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    suspend fun channelPosts(): Pair<List<ChannelPostItem>, Boolean> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/channel/posts", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("posts")
        val out = mutableListOf<ChannelPostItem>()
        if (arr != null) for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            out.add(
                ChannelPostItem(
                    id = m.optLong("id", 0),
                    text = Json.get(m, "text"),
                    createdAt = m.optLong("created_at", 0),
                    attachmentB64 = Json.get(m, "attachment_b64"),
                    attachmentType = Json.get(m, "attachment_type").ifEmpty { "text" },
                )
            )
        }
        out to Json.bool(o, "ok")
    }

    suspend fun sendChannelPost(
        text: String,
        attachmentB64: String = "",
        attachmentType: String = "text",
        durationMs: Int = 0,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = org.json.JSONObject()
        o.put("text", text)
        if (attachmentB64.isNotEmpty()) o.put("attachment_b64", attachmentB64)
        if (attachmentType.isNotEmpty()) o.put("attachment_type", attachmentType)
        if (durationMs > 0) o.put("duration_ms", durationMs)
        val raw = ApiClient.request("POST", "/api/channel/posts", o.toString(), session.userKey, session.deviceFp)
        val o2 = Json.obj(raw)
        o2 to Json.bool(o2, "ok")
    }

    suspend fun channels(q: String = ""): List<Channel> = withContext(Dispatchers.IO) {
        val endpoint = if (q.isBlank()) "/api/channels"
        else "/api/channels?q=" + java.net.URLEncoder.encode(q, "UTF-8")
        val raw = ApiClient.request("GET", endpoint, null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("channels")
        val out = mutableListOf<Channel>()
        if (arr != null) for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val postsArr = c.optJSONArray("posts")
            val posts = mutableListOf<ChannelPost>()
            if (postsArr != null) for (j in 0 until postsArr.length()) {
                val p = postsArr.optJSONObject(j) ?: continue
                posts.add(ChannelPost(p.optLong("id", 0), Json.get(p, "text"), p.optLong("created_at", 0)))
            }
            out.add(
                Channel(
                    id = c.optLong("id", 0),
                    title = Json.get(c, "title"),
                    description = Json.get(c, "description"),
                    ownerKey = Json.get(c, "owner_key"),
                    createdAt = c.optLong("created_at", 0),
                    posts = posts,
                )
            )
        }
        out
    }

    /**
     * Публичный каталог каналов для кнопки «🔍 Поиск каналов»:
     * официальный канал с реальным счётчиком подписчиков + публичные каналы.
     * Если сервер ещё не поддерживает /api/channels/catalog, используется
     * безопасный fallback на /api/channel/status + /api/channels?q=.
     */
    suspend fun channelCatalog(q: String = ""): ChannelCatalog = withContext(Dispatchers.IO) {
        val encoded = java.net.URLEncoder.encode(q, "UTF-8")
        val endpoint = if (q.isBlank()) "/api/channels/catalog" else "/api/channels/catalog?q=$encoded"
        val raw = ApiClient.request("GET", endpoint, null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        if (!Json.bool(o, "ok")) {
            val (st, _) = channelStatus()
            val official = OfficialChannelInfo(
                title = Json.get(st?.optJSONObject("channel"), "title").ifEmpty { "АльтСвязь · Новости" },
                subtitle = Json.get(st?.optJSONObject("channel"), "subtitle").ifEmpty { "Официальный канал обновлений" },
                verified = true,
                subscribed = st?.optBoolean("subscribed", false) ?: false,
                subscribers = st?.optInt("subscribers", 0) ?: 0,
                isCreator = false,
            )
            return@withContext ChannelCatalog(official, channels(q))
        }
        val off = o.optJSONObject("official")
        val official = OfficialChannelInfo(
            title = Json.get(off, "title").ifEmpty { "АльтСвязь · Новости" },
            subtitle = Json.get(off, "subtitle").ifEmpty { "Официальный канал обновлений" },
            verified = off?.optBoolean("verified", true) ?: true,
            subscribed = off?.optBoolean("subscribed", false) ?: false,
            subscribers = off?.optInt("subscribers", 0) ?: 0,
            isCreator = off?.optBoolean("is_creator", false) ?: false,
        )
        val arr = o.optJSONArray("channels")
        val out = mutableListOf<Channel>()
        if (arr != null) for (i in 0 until arr.length()) {
            val c = arr.optJSONObject(i) ?: continue
            val postsArr = c.optJSONArray("posts")
            val posts = mutableListOf<ChannelPost>()
            if (postsArr != null) for (j in 0 until postsArr.length()) {
                val p = postsArr.optJSONObject(j) ?: continue
                posts.add(ChannelPost(p.optLong("id", 0), Json.get(p, "text"), p.optLong("created_at", 0)))
            }
            out.add(
                Channel(
                    id = c.optLong("id", 0),
                    title = Json.get(c, "title"),
                    description = Json.get(c, "description"),
                    ownerKey = Json.get(c, "owner_key"),
                    createdAt = c.optLong("created_at", 0),
                    posts = posts,
                )
            )
        }
        ChannelCatalog(official, out)
    }

    suspend fun createChannel(title: String, description: String): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val body = Json.body("title", title, "description", description)
        val raw = ApiClient.request("POST", "/api/channels", body, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    suspend fun aiChat(message: String, history: List<Pair<String, String>>): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("message", message)
        o.put("model", "gigachat")
        val hist = org.json.JSONArray()
        for ((role, content) in history) {
            val m = JSONObject()
            m.put("role", role)
            m.put("content", content)
            hist.put(m)
        }
        o.put("history", hist)
        val raw = ApiClient.request("POST", "/api/chat", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    suspend fun ping(batteryPct: Int?, typingTo: String? = null) = withContext(Dispatchers.IO) {
        val o = JSONObject()
        if (batteryPct != null) o.put("battery_pct", batteryPct)
        if (typingTo != null) o.put("typing_to", typingTo)
        ApiClient.request("POST", "/api/chat/ping", o.toString(), session.userKey, session.deviceFp)
    }

    suspend fun offline() = withContext(Dispatchers.IO) {
        ApiClient.request("POST", "/api/chat/offline", "{}", session.userKey, session.deviceFp)
        Unit
    }

    suspend fun uploadAvatar(base64Jpeg: String): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val body = Json.body("avatar", base64Jpeg)
        val raw = ApiClient.request("POST", "/api/chat/profile/avatar", body, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /** Текущий профиль с сервера (GET /api/me): актуальные имя, bio и аватар. */
    suspend fun me(): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/me", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /**
     * Синхронизация профиля и аватарки с сервером (GET /api/me).
     * Если сервер вернул пустой avatar_url / avatar_b64 — локальная аватарка НЕ затирается,
     * а наоборот доотправляется на сервер (если локально есть фото).
     */
    suspend fun syncMe(): JSONObject? = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/me", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        if (!Json.bool(o, "ok")) return@withContext o
        val serverAvatar = Json.get(o, "avatar_b64")
            .ifEmpty { Json.get(o, "avatar_url") }
            .ifEmpty { Json.get(o, "avatar") }
        val needUpload = session.applyServerAvatar(serverAvatar)
        if (needUpload.isNotEmpty()) {
            try { uploadAvatar(needUpload) } catch (_: Exception) { }
        }
        val sn = Json.get(o, "username")
        if (sn.isNotEmpty() && !sn.equals(session.username, ignoreCase = true)) {
            session.username = sn
        }
        val dn = Json.get(o, "display_name")
        if (dn.isNotEmpty()) session.displayName = dn
        if (o.has("bio")) session.bio = Json.get(o, "bio")
        if (o.has("dm_privacy")) session.dmPrivacy = Json.get(o, "dm_privacy")
        if (o.has("notify_new_logins")) session.notifyNewLogins = o.optBoolean("notify_new_logins", true)
        if (o.has("recovery_code")) session.recoveryCode = Json.get(o, "recovery_code")
        if (o.has("is_pro")) session.profileIsPro = o.optBoolean("is_pro", false)
        if (o.has("invisible")) session.isInvisible = o.optBoolean("invisible", false)
        if (o.has("hide_photo_from_strangers")) {
            session.hidePhotoFromStrangers = o.optBoolean("hide_photo_from_strangers", false)
        }
        if (o.has("deny_strangers_calls")) {
            session.denyStrangersCalls = o.optBoolean("deny_strangers_calls", false)
        }
        // Флаги верификации и создателя — строго из ответа сервера для текущего аккаунта.
        if (o.has("is_verified") || o.has("verified")) {
            session.isVerified = o.optBoolean("is_verified", false) || o.optBoolean("verified", false)
        }
        if (o.has("is_creator")) {
            session.isCreator = o.optBoolean("is_creator", false)
        }
        val uk = Json.get(o, "user_key")
        if (uk.isNotEmpty()) session.userKey = uk
        session.syncCurrentAccount()
        o
    }

    /** Непрочитанные оповещения о входах с новых устройств (GET /api/me → login_alerts). */
    suspend fun loginAlerts(): List<LoginAlert> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/me", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("login_alerts")
        val out = mutableListOf<LoginAlert>()
        if (arr != null) for (i in 0 until arr.length()) {
            val a = arr.optJSONObject(i) ?: continue
            out.add(
                LoginAlert(
                    id = a.optInt("id", 0),
                    device = Json.get(a, "device"),
                    os = Json.get(a, "os"),
                    ip = Json.get(a, "ip"),
                    city = Json.get(a, "city"),
                    createdAt = a.optDouble("created_at", 0.0),
                )
            )
        }
        out
    }

    /** Удаление пользователя и его аккаунта (эндпоинт доступен только создателю). */
    suspend fun adminDeleteUser(
        targetUserKey: String,
        username: String = "",
        displayName: String = "",
    ): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("target_user_key", targetUserKey.trim())
            if (targetUserKey.isNotBlank()) o.put("user_key", targetUserKey.trim())
            if (username.isNotBlank()) o.put("username", username.trim().removePrefix("@"))
            if (displayName.isNotBlank()) o.put("display_name", displayName.trim())
            val raw = ApiClient.request("POST", "/api/admin/user/delete", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    /** Сохранение профиля: display_name, bio («О себе»), @username и фото-аватар (base64). */
    suspend fun updateProfile(
        displayName: String,
        bio: String,
        username: String,
        avatarB64: String,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("display_name", displayName)
        o.put("bio", bio)
        o.put("username", username)
        if (avatarB64.isNotEmpty()) o.put("avatar_b64", avatarB64)
        val raw = ApiClient.request("POST", "/api/profile/update", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /** Полный ответ /api/pro/status: тарифы, срок подписки и статус PRO. */
    suspend fun proInfo(): JSONObject? = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/pro/status", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        if (Json.bool(o, "ok")) {
            val active = o.optJSONObject("pro")?.optBoolean("is_pro", false) == true
            session.profileIsPro = active
            session.syncCurrentAccount()
        }
        o
    }

    suspend fun proStatus(): Boolean = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/pro/status", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val pro = o.optJSONObject("pro")
        val active = pro?.optBoolean("is_pro", false) == true
        if (Json.bool(o, "ok")) {
            session.profileIsPro = active
            session.syncCurrentAccount()
        }
        active
    }

    suspend fun limits(): Pair<String?, Boolean> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/limits", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val usage = o.optJSONObject("usage")
        val text = usage?.let { "Свободные: ${it.optInt("bonus_requests", 0)} · Сегодня: ${it.optInt("daily_requests", 0)}" }
        text to Json.bool(o, "ok")
    }

    suspend fun proPay(plan: String): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val body = Json.body("username", session.username, "plan", plan)
        val raw = ApiClient.request("POST", "/api/pro/pay", body, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    suspend fun aiAssist(
        action: String,
        text: String,
        history: List<Pair<String, String>> = emptyList(),
        style: String = "",
    ): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("action", action)
            o.put("text", text)
            if (style.isNotBlank()) o.put("style", style)
            val hist = org.json.JSONArray()
            for ((role, content) in history.takeLast(12)) {
                val m = JSONObject()
                m.put("role", role)
                m.put("content", content)
                hist.put(m)
            }
            o.put("history", hist)
            val raw = ApiClient.request("POST", "/api/ai", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    suspend fun stories(): List<Story> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/stories", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("stories")
        val out = mutableListOf<Story>()
        if (arr != null) for (i in 0 until arr.length()) {
            val s = arr.optJSONObject(i) ?: continue
            out.add(
                Story(
                    id = s.optLong("id", 0),
                    userId = Json.get(s, "user_id"),
                    username = Json.get(s, "username"),
                    displayName = Json.get(s, "display_name").ifEmpty { Json.get(s, "username") },
                    avatarB64 = Json.get(s, "avatar_b64"),
                    imageB64 = Json.get(s, "image_b64"),
                    caption = Json.get(s, "caption"),
                    createdAt = Json.get(s, "created_at"),
                    expiresAt = Json.get(s, "expires_at"),
                    mine = s.optBoolean("mine", false),
                    privacy = Json.get(s, "privacy").ifEmpty { "public" },
                )
            )
        }
        out
    }

    suspend fun postStory(
        imageB64: String,
        caption: String,
        privacy: String = "public",
    ): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("image_b64", imageB64)
            o.put("caption", caption)
            o.put("privacy", if (privacy == "private") "private" else "public")
            val raw = ApiClient.request("POST", "/api/stories", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    /** Самостоятельная подписка на официальный канал «АльтСвязь · Новости» (POST /api/channel/subscribe | /unsubscribe). */
    suspend fun subscribeChannel(unsubscribe: Boolean = false): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        val endpoint: String
        if (unsubscribe) {
            o.put("unsubscribe", true)
            endpoint = "/api/channel/unsubscribe"
        } else {
            endpoint = "/api/channel/subscribe"
        }
        val raw = ApiClient.request("POST", endpoint, o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /** Статус подписки на официальный канал (GET /api/channel/status). */
    suspend fun channelStatus(): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/channel/status", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /**
     * Подписчики официального канала «АльтСвязь · Новости» (GET /api/channel/subscribers).
     * Доступно только владельцу канала; сам создатель в список не попадает.
     * Жёсткий таймаут 4 секунды: список не должен «подвешивать» профиль канала.
     */
    suspend fun channelSubscribers(): Pair<List<Person>, Boolean> = withContext(Dispatchers.IO) {
        val encKey = try { java.net.URLEncoder.encode(session.userKey, "UTF-8") } catch (_: Exception) { session.userKey }
        val endpoint = "/api/channel/subscribers?user_key=$encKey&user_id=$encKey"
        val raw = ApiClient.request(
            "GET",
            endpoint,
            null,
            session.userKey,
            session.deviceFp,
            timeoutMs = 4000,
            bearerAuth = true,
        )
        val o = Json.obj(raw)
        val arr = o.optJSONArray("subscribers") ?: o.optJSONArray("members")
        val out = mutableListOf<Person>()
        if (arr != null) for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val av = Json.get(m, "avatar_b64")
            out.add(
                Person(
                    userKey = Json.get(m, "user_key"),
                    nick = Json.get(m, "display_name").ifEmpty { Json.get(m, "username") },
                    code = Json.get(m, "code").ifEmpty { Json.get(m, "friend_code") },
                    username = Json.get(m, "username"),
                    isOnline = m.optBoolean("is_online", false),
                    onlineLabel = Json.get(m, "online_label"),
                    avatarUrl = if (av.isEmpty()) "" else "data:image/jpeg;base64,$av",
                    verified = m.optBoolean("verified", false) || m.optBoolean("is_verified", false),
                )
            )
        }
        out to Json.bool(o, "ok")
    }

    /** Живой список участников сообщества / подписчиков канала. */
    suspend fun roomMembers(room: String): Pair<RoomMembers?, Boolean> = withContext(Dispatchers.IO) {
        val encUser = try { java.net.URLEncoder.encode(session.userKey, "UTF-8") } catch (_: Exception) { session.userKey }
        val raw = ApiClient.request(
            "GET",
            "/api/room/members?room=" + java.net.URLEncoder.encode(room, "UTF-8") +
                "&user_key=$encUser&user_id=$encUser",
            null, session.userKey, session.deviceFp,
            timeoutMs = if (room.equals("channel", ignoreCase = true)) 4000 else 20000,
            bearerAuth = true,
        )
        val o = Json.obj(raw)
        val arr = o.optJSONArray("members") ?: o.optJSONArray("subscribers")
        val out = mutableListOf<Person>()
        if (arr != null) for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            val av = Json.get(m, "avatar_b64")
            out.add(
                Person(
                    userKey = Json.get(m, "user_key"),
                    nick = Json.get(m, "display_name").ifEmpty { Json.get(m, "username") },
                    code = Json.get(m, "code").ifEmpty { Json.get(m, "friend_code") },
                    username = Json.get(m, "username"),
                    isOnline = m.optBoolean("is_online", false),
                    onlineLabel = Json.get(m, "online_label"),
                    avatarUrl = if (av.isEmpty()) "" else "data:image/jpeg;base64,$av",
                    verified = m.optBoolean("verified", false) || m.optBoolean("is_verified", false),
                )
            )
        }
        val members = RoomMembers(
            totalCount = o.optInt("total_count", out.size),
            onlineCount = o.optInt("online_count", out.count { it.isOnline }),
            members = out,
        )
        members to Json.bool(o, "ok")
    }

    // -------- Живой чат «Помощь и поддержка» (/api/support/messages) --------

    suspend fun supportMessages(): Pair<JSONObject?, List<SupportMessage>> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/support/messages", null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val arr = o.optJSONArray("messages")
        val out = mutableListOf<SupportMessage>()
        if (arr != null) for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            out.add(
                SupportMessage(
                    id = m.optLong("id", 0),
                    userKey = Json.get(m, "user_key"),
                    username = Json.get(m, "username"),
                    displayName = Json.get(m, "display_name"),
                    sender = Json.get(m, "sender").ifEmpty { "user" },
                    text = Json.get(m, "text"),
                    created = Json.get(m, "created"),
                    ts = m.optDouble("ts", 0.0),
                    isRead = m.optInt("is_read", 0) == 1,
                    unreadCount = m.optInt("unread_count", 0),
                )
            )
        }
        o to out
    }

    suspend fun sendSupportMessage(text: String, targetUserKey: String = ""): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("text", text)
            if (targetUserKey.isNotEmpty()) o.put("user_key", targetUserKey)
            val raw = ApiClient.request("POST", "/api/support/messages", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    /** Ответ создателя на обращение конкретного пользователя (сбрасывает unread_count). */
    suspend fun supportReply(targetUserKey: String, text: String): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("target_user_key", targetUserKey)
            o.put("user_key", targetUserKey)
            o.put("text", text)
            val raw = ApiClient.request("POST", "/api/support/reply", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    /** Удаление обращения пользователя из поддержки (только создатель). */
    suspend fun supportDelete(
        targetUserKey: String,
        username: String = "",
        displayName: String = "",
    ): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("target_user_key", targetUserKey.trim())
            o.put("user_key", targetUserKey.trim())
            if (username.isNotBlank()) o.put("username", username.trim().removePrefix("@"))
            if (displayName.isNotBlank()) o.put("display_name", displayName.trim())
            val raw = ApiClient.request("POST", "/api/support/delete", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    // -------- Флагманский профиль: статус-настроение, «О себе», интересы --------

    /** Сохраняет живой статус, «О себе» и интересы (до 5 тегов). */
    suspend fun saveProfileDetails(
        moodStatus: String,
        bio: String,
        interests: List<String>,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("mood_status", moodStatus.trim())
        o.put("bio", bio.trim())
        o.put("interests", org.json.JSONArray(interests.take(8)))
        val raw = ApiClient.request("POST", "/api/profile/details", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /** Профиль пользователя (GET /api/user/profile): bio, mood_status, interests, verified, avatar. */
    suspend fun userProfile(userKey: String = "", username: String = ""): JSONObject? = withContext(Dispatchers.IO) {
        var url = "/api/user/profile"
        if (userKey.isNotBlank()) url += "?user_key=" + java.net.URLEncoder.encode(userKey, "UTF-8")
        else if (username.isNotBlank()) url += "?username=" + java.net.URLEncoder.encode(username, "UTF-8")
        val raw = ApiClient.request("GET", url, null, session.userKey, session.deviceFp)
        Json.obj(raw)
    }

    // -------- Подключение нового устройства по 6-значному коду --------

    /** Создать одноразовый 6-значный код для входа по QR на новом устройстве (действует 3 минуты). */
    suspend fun deviceLinkInit(): JSONObject? = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("POST", "/api/auth/qr/init", "{}", session.userKey, session.deviceFp)
        Json.obj(raw)
    }

    /** Подтвердить вход на новом устройстве со стороны авторизованного телефона (POST /api/auth/qr/confirm). */
    suspend fun deviceLinkConfirm(code: String): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("code", code.trim())
        val raw = ApiClient.request("POST", "/api/auth/qr/confirm", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /**
     * Опрос статуса входа по QR на новом устройстве (GET /api/auth/qr/status раз в 2 секунды).
     * При подтверждении возвращает одноразовый session_token.
     */
    suspend fun deviceLinkPoll(code: String): JSONObject? = withContext(Dispatchers.IO) {
        val raw = ApiClient.request(
            "GET",
            "/api/auth/qr/status?code=" + java.net.URLEncoder.encode(code.trim(), "UTF-8"),
            null, session.userKey, session.deviceFp,
        )
        Json.obj(raw)
    }

    // -------- Знакомства 18+: взаимные симпатии и жалобы --------

    /** «❤️ Симпатия»: возвращает {ok, mutual, target_user_key}. */
    suspend fun datingLike(targetUserKey: String): JSONObject? = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("target_user_key", targetUserKey)
        o.put("target_key", targetUserKey)
        val raw = ApiClient.request("POST", "/api/dating/like", o.toString(), session.userKey, session.deviceFp)
        Json.obj(raw)
    }

    /** «Пожаловаться / Скрыть анкету» из раздела знакомств. */
    suspend fun datingReport(targetUserKey: String, reason: String): Pair<JSONObject?, Boolean> =
        withContext(Dispatchers.IO) {
            val o = JSONObject()
            o.put("target_user_key", targetUserKey)
            o.put("reason", reason)
            val raw = ApiClient.request("POST", "/api/dating/report", o.toString(), session.userKey, session.deviceFp)
            val resp = Json.obj(raw)
            resp to Json.bool(resp, "ok")
        }

    // -------- Администрирование: выдать/снять галочку верификации --------

    suspend fun adminVerifyUser(
        targetUserKey: String,
        username: String = "",
        displayName: String = "",
        verified: Boolean,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("target_user_key", targetUserKey)
        o.put("user_key", targetUserKey)
        if (username.isNotBlank()) o.put("username", username.trim().removePrefix("@"))
        if (displayName.isNotBlank()) o.put("display_name", displayName.trim())
        o.put("verified", verified)
        val raw = ApiClient.request("POST", "/api/admin/user/verify", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    // -------- Официальные заявки на галочку (профиль / канал) --------

    /** POST /api/verify/apply — подать заявку на официальную галочку верификации. */
    suspend fun applyVerification(
        targetType: String,
        category: String,
        link: String,
        targetName: String = "",
        comment: String = "",
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("target_type", targetType.trim().ifEmpty { "profile" })
        o.put("category", category.trim())
        o.put("link", link.trim())
        if (targetName.isNotBlank()) o.put("target_name", targetName.trim())
        if (comment.isNotBlank()) o.put("comment", comment.trim())
        val raw = ApiClient.request("POST", "/api/verify/apply", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /** GET /api/verify/my — мои заявки на галочку и их статусы. */
    suspend fun myVerificationRequests(): JSONObject? = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/verify/my", null, session.userKey, session.deviceFp)
        Json.obj(raw)
    }

    /** GET /api/admin/verify/list — очередь заявок на галочку (создатель). */
    suspend fun adminVerificationList(status: String = "all"): JSONObject? = withContext(Dispatchers.IO) {
        val raw = ApiClient.request(
            "GET",
            "/api/admin/verify/list?status=" + java.net.URLEncoder.encode(status, "UTF-8"),
            null, session.userKey, session.deviceFp,
        )
        Json.obj(raw)
    }

    /** POST /api/admin/verify/review — одобрить/отклонить заявку на галочку (создатель). */
    suspend fun adminReviewVerification(
        requestId: Int,
        approve: Boolean,
        reason: String = "",
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("id", requestId)
        o.put("action", if (approve) "approve" else "reject")
        if (reason.isNotBlank()) o.put("reason", reason.trim())
        val raw = ApiClient.request("POST", "/api/admin/verify/review", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    // ======================================================================
    // АльтСвязь 2.0.6: поиск, мгновенная доставка, звонки, удаление аккаунта
    // ======================================================================

    /** Единый поиск людей и каналов от 2 символов (GET /api/search?q=...). */
    suspend fun searchAll(q: String): SearchResult = withContext(Dispatchers.IO) {
        val query = q.trim().removePrefix("@").trim()
        if (query.length < 2) return@withContext SearchResult()
        val endpoint = "/api/search?q=" + java.net.URLEncoder.encode(query, "UTF-8")
        val raw = ApiClient.request("GET", endpoint, null, session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        val people = mutableListOf<Person>()
        val pArr = o.optJSONArray("people")
        if (pArr != null) for (i in 0 until pArr.length()) {
            val p = pArr.optJSONObject(i) ?: continue
            val uk = Json.get(p, "user_key")
            if (uk == session.userKey) continue
            people.add(
                Person(
                    userKey = uk,
                    nick = Json.get(p, "display_name").ifEmpty { Json.get(p, "nick") },
                    code = Json.get(p, "code").ifEmpty { Json.get(p, "friend_code") },
                    username = Json.get(p, "username"),
                    isOnline = p.optBoolean("is_online", false),
                    onlineLabel = Json.get(p, "online_label"),
                    lastSeenAt = lastSeenSec(p),
                    gender = Json.get(p, "gender"),
                    isTyping = p.optBoolean("is_typing", false),
                    batteryPct = p.optInt("battery_pct", -1),
                    avatarUrl = Json.get(p, "avatar_url"),
                    hasConversation = p.optBoolean("has_conversation", false),
                    verified = p.optBoolean("verified", false) || p.optBoolean("is_verified", false),
                    publicKey = Json.get(p, "public_key"),
                )
            )
        }
        val channels = mutableListOf<SearchChannel>()
        val cArr = o.optJSONArray("channels")
        if (cArr != null) for (i in 0 until cArr.length()) {
            val c = cArr.optJSONObject(i) ?: continue
            channels.add(
                SearchChannel(
                    id = c.optString("id", ""),
                    official = c.optBoolean("official", false),
                    title = Json.get(c, "title"),
                    description = Json.get(c, "description"),
                    verified = c.optBoolean("verified", false) || c.optBoolean("is_verified", false),
                    subscribed = c.optBoolean("subscribed", false),
                    subscribers = c.optInt("subscribers", 0),
                    isCreator = c.optBoolean("is_creator", false),
                    ownerKey = Json.get(c, "owner_key"),
                    createdAt = c.optLong("created_at", 0),
                )
            )
        }
        val off = o.optJSONObject("official")
        val official = if (off != null) OfficialChannelInfo(
            title = Json.get(off, "title").ifEmpty { "АльтСвязь · Новости" },
            subtitle = Json.get(off, "description").ifEmpty { "Официальный канал обновлений" },
            verified = true,
            subscribed = off.optBoolean("subscribed", false),
            subscribers = off.optInt("subscribers", 0),
            isCreator = off.optBoolean("is_creator", false),
        ) else null
        SearchResult(people, channels, official)
    }

    /** Лёгкий резервный синхрон новых сообщений открытого чата (GET /api/dm?code=..&since_id=..). */
    suspend fun dmMessagesSince(code: String, sinceId: Long): List<Message> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request(
            "GET",
            "/api/dm?code=" + java.net.URLEncoder.encode(code, "UTF-8") + "&since_id=" + sinceId,
            null, session.userKey, session.deviceFp, timeoutMs = 8000,
        )
        val o = Json.obj(raw)
        val arr = o.optJSONArray("messages")
        val msgs = mutableListOf<Message>()
        if (arr != null) for (i in 0 until arr.length()) {
            val m = arr.optJSONObject(i) ?: continue
            msgs.add(
                Message(
                    id = m.optLong("id", 0),
                    text = Json.get(m, "text"),
                    mine = m.optBoolean("mine", false),
                    senderNick = Json.get(m, "nick"),
                    created = Json.get(m, "created"),
                    attachmentB64 = Json.get(m, "attachment_b64"),
                    attachmentType = Json.get(m, "attachment_type").ifEmpty { "text" },
                    durationMs = m.optInt("duration_ms", 0),
                    ttlSec = m.optInt("ttl_sec", 0),
                    expiresAt = m.optDouble("expires_at", 0.0),
                    reaction = Json.get(m, "reaction"),
                    reactionBy = Json.get(m, "reaction_by"),
                )
            )
        }
        msgs
    }

    /** Живой индикатор «печатает...» (POST /api/typing, TTL 4 сек). */
    suspend fun sendTyping(code: String): Boolean = withContext(Dispatchers.IO) {
        if (code.isBlank()) return@withContext false
        val raw = ApiClient.request(
            "POST", "/api/typing",
            Json.body("code", code.trim()), session.userKey, session.deviceFp,
            timeoutMs = 8000,
        )
        Json.bool(Json.obj(raw), "ok")
    }

    /**
     * URL собственной страницы звонка /call.html на нашем сервере (WebView WebRTC).
     * Передаёт комнату, собеседника, ключ устройства, токен сессии и роль вызывающего.
     */
    fun callPageUrl(
        room: String,
        peer: String,
        audioOnly: Boolean,
        isCaller: Boolean,
    ): String {
        val base = ru.neurorodion.altsvyaz.net.Config.API_BASE.trimEnd('/')
        return android.net.Uri.parse(base + "/call.html").buildUpon()
            .appendQueryParameter("room", room)
            .appendQueryParameter("peer", peer)
            .appendQueryParameter("user_key", session.userKey)
            .appendQueryParameter("token", session.sessionToken)
            .appendQueryParameter("audio_only", if (audioOnly) "1" else "0")
            .appendQueryParameter("caller", if (isCaller) "1" else "0")
            .build()
            .toString()
    }

    /**
     * Сигнал входящего звонка собеседнику (POST /api/calls/invite).
     * Передаёт peer_username, peer_key, room_id и call_type = "audio" | "video"
     * (плюс старые поля peer/room/audio_only для совместимости).
     */
    suspend fun callInvite(
        peer: String,
        room: String,
        audioOnly: Boolean,
        peerUsername: String = "",
        peerKey: String = "",
        roomId: String = "",
        callType: String = "",
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val key = peerKey.ifBlank { peer }.trim()
        val rid = roomId.ifBlank { room }.trim()
        if (key.isBlank() || rid.isBlank()) return@withContext (null to false)
        val ct = callType.ifBlank { if (audioOnly) "audio" else "video" }
        val o = JSONObject()
        o.put("peer", peer.ifBlank { key })
        o.put("peer_key", key)
        o.put("peer_username", peerUsername.trim().removePrefix("@"))
        o.put("room", rid)
        o.put("room_id", rid)
        o.put("audio_only", audioOnly)
        o.put("call_type", ct)
        val raw = ApiClient.request("POST", "/api/calls/invite", o.toString(), session.userKey, session.deviceFp)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /** Ожидающий входящий звонок (GET /api/calls/pending — резерв для WebSocket). */
    suspend fun callPending(): JSONObject? = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/calls/pending", null, session.userKey, session.deviceFp, timeoutMs = 6000)
        Json.obj(raw).optJSONObject("call")
    }

    /** Отклонить/завершить входящий звонок (POST /api/calls/decline). */
    suspend fun callDecline(peer: String = ""): Boolean = withContext(Dispatchers.IO) {
        val o = JSONObject()
        if (peer.isNotBlank()) o.put("peer", peer)
        val raw = ApiClient.request("POST", "/api/calls/decline", o.toString(), session.userKey, session.deviceFp, timeoutMs = 6000)
        Json.bool(Json.obj(raw), "ok")
    }

    /** Принять входящий звонок: сигнал call_answer вызывающему (POST /api/calls/answer). */
    suspend fun callAnswer(peer: String, room: String, audioOnly: Boolean): Boolean = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("peer", peer)
        o.put("room", room)
        o.put("audio_only", audioOnly)
        val raw = ApiClient.request("POST", "/api/calls/answer", o.toString(), session.userKey, session.deviceFp, timeoutMs = 6000)
        Json.bool(Json.obj(raw), "ok")
    }

    /** Отклонить входящий звонок: сигнал call_reject вызывающему (POST /api/calls/reject). */
    suspend fun callReject(peer: String, room: String): Boolean = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("peer", peer)
        o.put("room", room)
        val raw = ApiClient.request("POST", "/api/calls/reject", o.toString(), session.userKey, session.deviceFp, timeoutMs = 6000)
        Json.bool(Json.obj(raw), "ok")
    }

    /** Завершить активный звонок: сигнал call_end собеседнику (POST /api/calls/end). */
    suspend fun callEnd(peer: String, room: String): Boolean = withContext(Dispatchers.IO) {
        val o = JSONObject()
        o.put("peer", peer)
        o.put("room", room)
        val raw = ApiClient.request("POST", "/api/calls/end", o.toString(), session.userKey, session.deviceFp, timeoutMs = 6000)
        Json.bool(Json.obj(raw), "ok")
    }

    /**
     * WebRTC-сигнализация через сервер (POST /api/calls/signal):
     * type = "offer" | "answer" | "ice". События webrtc_offer / webrtc_answer / webrtc_ice.
     */
    suspend fun callSignal(
        peer: String,
        room: String,
        type: String,
        sdp: String = "",
        candidate: String = "",
        sdpMid: String = "",
        sdpMLineIndex: Int = 0,
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        if (peer.isBlank()) return@withContext (null to false)
        val o = JSONObject()
        o.put("peer", peer)
        o.put("room", room)
        o.put("type", type)
        if (type == "ice") {
            o.put("candidate", candidate)
            o.put("sdpMid", sdpMid)
            o.put("sdpMLineIndex", sdpMLineIndex)
        } else {
            o.put("sdp", sdp)
        }
        val raw = ApiClient.request("POST", "/api/calls/signal", o.toString(), session.userKey, session.deviceFp, timeoutMs = 8000)
        val resp = Json.obj(raw)
        resp to Json.bool(resp, "ok")
    }

    /** Очередь входящих WebRTC-сигналов с id > since (GET /api/calls/signals — резерв для WebSocket). */
    suspend fun callSignals(since: Long): org.json.JSONArray? = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("GET", "/api/calls/signals?since=$since", null, session.userKey, session.deviceFp, timeoutMs = 6000)
        Json.obj(raw).optJSONArray("signals")
    }

    /** Удаление собственного аккаунта навсегда (POST /api/users/delete). */
    suspend fun deleteAccount(): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val raw = ApiClient.request("POST", "/api/users/delete", "{}", session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /** Вход по Email / @username и паролю (POST /api/auth/login). */
    suspend fun authLogin(
        login: String,
        password: String,
        encryptedKeyBackup: String = "",
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("login", login.trim().removePrefix("@").trim())
            put("password", password)
            if (encryptedKeyBackup.isNotBlank()) put("encrypted_key_backup", encryptedKeyBackup)
        }
        val raw = ApiClient.request("POST", "/api/auth/login", body.toString(), session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }

    /** Регистрация: Имя, @username, Email, Пароль (POST /api/auth/register). */
    suspend fun authRegister(
        name: String,
        username: String,
        email: String,
        password: String,
        encryptedKeyBackup: String = "",
    ): Pair<JSONObject?, Boolean> = withContext(Dispatchers.IO) {
        val body = JSONObject().apply {
            put("name", name.trim())
            put("username", username.trim().lowercase().removePrefix("@"))
            put("email", email.trim().lowercase())
            put("password", password)
            put("device_model", android.os.Build.MANUFACTURER.orEmpty().trim() + " " + android.os.Build.MODEL.orEmpty().trim())
            put("device_os", "Android " + android.os.Build.VERSION.RELEASE)
            if (encryptedKeyBackup.isNotBlank()) put("encrypted_key_backup", encryptedKeyBackup)
        }
        val raw = ApiClient.request("POST", "/api/auth/register", body.toString(), session.userKey, session.deviceFp)
        val o = Json.obj(raw)
        o to Json.bool(o, "ok")
    }
}

data class SupportMessage(
    val id: Long,
    val userKey: String = "",
    val username: String = "",
    val displayName: String = "",
    val sender: String = "user",
    val text: String = "",
    val created: String = "",
    val ts: Double = 0.0,
    val isRead: Boolean = false,
    val unreadCount: Int = 0,
)

