package ru.neurorodion.altsvyaz.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/** Сохранённый аккаунт для переключения (неограниченное количество). */
data class Account(
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val token: String = "",
    val avatarPath: String = "",
    val avatarB64: String = "",
    val avatarUrl: String = "",
    val isVerified: Boolean = false,
    val isCreator: Boolean = false,
    val isPro: Boolean = false,
    val recoveryCode: String = "",
) {
    /** userKey в нотациях сервера/старого кода. */
    val userKey: String get() = userId
    /** sessionToken в нотациях сервера/старого кода. */
    val sessionToken: String get() = token
}

/** SharedPreferences-backed session storage. */
class Session(context: Context) {
    private val appContext: Context = context.applicationContext
    private val sp: SharedPreferences =
        appContext.getSharedPreferences(NAME, Context.MODE_PRIVATE)

    // -------- Тип-безопасные чтения: повреждённые/несовместимые старые записи
    // не крашат запуск — отбрасываем их и возвращаем дефолт. --------
    private fun getStringSafe(key: String, def: String = ""): String =
        try { sp.getString(key, def) ?: def } catch (_: Exception) { def }

    private fun getBooleanSafe(key: String, def: Boolean = false): Boolean =
        try { sp.getBoolean(key, def) } catch (_: Exception) { def }

    private fun getIntSafe(key: String, def: Int = 0): Int =
        try { sp.getInt(key, def) } catch (_: Exception) { def }

    private fun getFloatSafe(key: String, def: Float = 1f): Float =
        try { sp.getFloat(key, def) } catch (_: Exception) { def }

    var userKey: String
        get() = getStringSafe(KEY_USER_KEY, "") ?: ""
        set(v) { sp.edit().putString(KEY_USER_KEY, v).commit() }

    var deviceFp: String
        get() = getStringSafe(KEY_DEVICE_FP, "") ?: ""
        set(v) { sp.edit().putString(KEY_DEVICE_FP, v).commit() }

    var username: String
        get() = getStringSafe(KEY_USERNAME, "") ?: ""
        set(v) { sp.edit().putString(KEY_USERNAME, v).commit() }

    var displayName: String
        get() = getStringSafe(KEY_DISPLAY, "") ?: ""
        set(v) { sp.edit().putString(KEY_DISPLAY, v).commit() }

    var email: String
        get() = getStringSafe(KEY_EMAIL, "") ?: ""
        set(v) { sp.edit().putString(KEY_EMAIL, v).commit() }

    /** "О себе" (до 120 символов). */
    var bio: String
        get() = getStringSafe(KEY_BIO, "") ?: ""
        set(v) { sp.edit().putString(KEY_BIO, v).apply() }

    /** Последняя загруженная аватарка в base64 (JPEG) для синхронизации с сервером. */
    var avatarB64: String
        get() = getStringSafe(KEY_AVATAR_B64, "") ?: ""
        set(v) { sp.edit().putString(KEY_AVATAR_B64, v).commit() }

    /** Адрес аватарки с сервера (data:image/... или URL) — сохраняется на диск сразу. */
    var avatarUrl: String
        get() = getStringSafe(KEY_AVATAR_URL, "") ?: ""
        set(v) { sp.edit().putString(KEY_AVATAR_URL, v).commit() }

    var sessionToken: String
        get() = getStringSafe(KEY_SESSION_TOKEN, "") ?: ""
        set(v) { sp.edit().putString(KEY_SESSION_TOKEN, v).commit() }

    var avatarPath: String
        get() = getStringSafe(KEY_AVATAR_PATH, "") ?: ""
        set(v) { sp.edit().putString(KEY_AVATAR_PATH, v).commit() }

    // -------- Локальная аватарка и синхронизация с сервером --------

    private fun avatarFileName(user: String): String =
        "avatar_${user.ifEmpty { "default" }}.jpg"

    /** Файл локальной аватарки для указанного @username (по умолчанию — текущего). */
    fun avatarFileFor(user: String = username, path: String = ""): File {
        val name = path.ifEmpty { avatarFileName(user) }
        return File(appContext.filesDir, name)
    }

    /** Есть ли на устройстве сохранённое фото аватарки. */
    fun hasLocalAvatar(user: String = username): Boolean {
        return try {
            val f = avatarFileFor(user)
            f.exists() && f.length() > 0
        } catch (_: Exception) {
            false
        }
    }

    /** Локальная аватарка в base64 (из памяти или из файла). */
    fun localAvatarBase64(user: String = username): String {
        val cached = if (user.equals(username, ignoreCase = true)) avatarB64 else ""
        if (cached.isNotEmpty()) return cached
        return try {
            val f = avatarFileFor(user)
            if (f.exists() && f.length() > 0) {
                Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)
            } else ""
        } catch (_: Exception) {
            ""
        }
    }

    /** Сохраняет байты аватарки в файл пользователя; возвращает имя файла. */
    fun saveAvatarBytesFor(targetUsername: String, bytes: ByteArray): String {
        val user = targetUsername.ifEmpty { username }
        val path = avatarFileName(user)
        try {
            val f = File(appContext.filesDir, path)
            val same = f.exists() && f.length() == bytes.size.toLong() && f.readBytes().contentEquals(bytes)
            if (!same) f.writeBytes(bytes)
        } catch (_: Exception) {
            return ""
        }
        return path
    }

    /**
     * Обрабатывает аватар, пришедший с сервера (GET /api/me, /api/auth/quick).
     * Если сервер вернул пустой avatar_url / avatar_b64 — локальное фото НЕ затирается;
     * метод возвращает локальный base64, чтобы caller доотправил его на сервер.
     * Если сервер вернул фото — сохраняет его локально и возвращает "".
     */
    fun applyServerAvatar(serverAvatar: String, user: String = username, updateActive: Boolean = true): String {
        var incoming = serverAvatar.trim()
        if (incoming.startsWith("data:") && incoming.contains(",")) {
            incoming = incoming.substringAfter(",").trim()
        }
        if (incoming.isEmpty()) {
            // Сервер не знает про аватар — не трогаем локальный файл, а доотправляем его.
            return localAvatarBase64(user)
        }
        val bytes = try {
            Base64.decode(incoming, Base64.DEFAULT)
        } catch (_: Exception) {
            return ""
        }
        if (bytes.isEmpty()) return ""
        val path = saveAvatarBytesFor(user, bytes)
        if (updateActive && user.equals(username, ignoreCase = true)) {
            if (path.isNotEmpty()) avatarPath = path
            avatarB64 = incoming
            updateAccountAvatar(user, path)
        }
        return ""
    }

    var ageOk: Boolean
        get() = getBooleanSafe(KEY_AGE_OK, false)
        set(v) = sp.edit().putBoolean(KEY_AGE_OK, v).apply()

    /**
     * Ограничение только раздела «Знакомства 18+»: пользователь указал возраст < 18
     * или нажал «Мне нет 18 лет». Чаты, звонки и настройки остаются доступны.
     * Создатель приложения (isCreator) никогда не ограничивается.
     */
    var isUnderageBlocked: Boolean
        get() = !isCreator && getBooleanSafe(KEY_UNDERAGE_BLOCKED, false)
        set(v) { sp.edit().putBoolean(KEY_UNDERAGE_BLOCKED, v && !isCreator).commit() }

    /** Псевдоним для ограничения возрастного раздела 18+. */
    var datingAgeBlocked: Boolean
        get() = isUnderageBlocked
        set(v) { isUnderageBlocked = v }

    /** Сбрасывает ограничение 18+ и подтверждает возраст (например, создателю или по кнопке «Я нажал случайно»). */
    fun clearAgeBlock() {
        sp.edit()
            .putBoolean(KEY_UNDERAGE_BLOCKED, false)
            .putBoolean(KEY_AGE_OK, true)
            .commit()
    }

    /** Если текущий пользователь — создатель, автоматически сбрасывает флаг возрастной блокировки. */
    fun resetAgeBlockIfCreator(): Boolean {
        if (!isCreator) return false
        if (getBooleanSafe(KEY_UNDERAGE_BLOCKED, false) || !getBooleanSafe(KEY_AGE_OK, false)) {
            sp.edit()
                .putBoolean(KEY_UNDERAGE_BLOCKED, false)
                .putBoolean(KEY_AGE_OK, true)
                .commit()
        }
        return true
    }

    var onboarded: Boolean
        get() = getBooleanSafe(KEY_ONBOARDED, false)
        set(v) { sp.edit().putBoolean(KEY_ONBOARDED, v).commit() }

    var isInvisible: Boolean
        get() = getBooleanSafe(KEY_INVISIBLE, false)
        set(v) = sp.edit().putBoolean(KEY_INVISIBLE, v).apply()

    var showBattery: Boolean
        get() = getBooleanSafe(KEY_SHOW_BATTERY, true)
        set(v) = sp.edit().putBoolean(KEY_SHOW_BATTERY, v).apply()

    var profileIsPro: Boolean
        get() = getBooleanSafe(KEY_IS_PRO, false)
        set(v) = sp.edit().putBoolean(KEY_IS_PRO, v).apply()

    /**
     * Синяя галочка (только серверный флаг текущего пользователя).
     * Флаг жёстко привязан к @username: при входе в другой аккаунт на этом
     * же телефоне локальный кэш от предыдущего аккаунта не подставляется.
     */
    var isVerified: Boolean
        get() = getStringSafe(KEY_FLAGS_OWNER, "").equals(username.trim().lowercase(), ignoreCase = true) &&
            getBooleanSafe(KEY_VERIFIED, false)
        set(v) {
            sp.edit()
                .putBoolean(KEY_VERIFIED, v)
                .putString(KEY_FLAGS_OWNER, username.trim().lowercase())
                .commit()
        }

    /** Персональный проверочный код вида ALTSVYAZ-XXXX. */
    var verifyCode: String
        get() = getStringSafe(KEY_VERIFY_CODE, "") ?: ""
        set(v) = sp.edit().putString(KEY_VERIFY_CODE, v).apply()

    var needsAutoVerify: Boolean
        get() = getBooleanSafe(KEY_NEEDS_AUTO_VERIFY, false)
        set(v) = sp.edit().putBoolean(KEY_NEEDS_AUTO_VERIFY, v).apply()

    // -------- Дополнительные настройки (Шаг 2) --------
    /** Старое поле (совместимость с PrivacySecurityScreen): хранит хэш ПИН-кода, не открытый код. */
    var pinCode: String
        get() = getStringSafe(KEY_PIN_HASH, "") ?: ""
        set(v) = if (v.isBlank()) clearPin() else setPinHash(v)

    /** Включён ли вход по 4-значному коду-паролю. */
    var pinEnabled: Boolean
        get() = getBooleanSafe(KEY_PIN_ENABLED, false) && (getStringSafe(KEY_PIN_HASH, "") ?: "").isNotEmpty()
        set(v) = sp.edit().putBoolean(KEY_PIN_ENABLED, v).apply()

    var biometricEnabled: Boolean
        get() = getBooleanSafe(KEY_BIOMETRIC, false)
        set(v) = sp.edit().putBoolean(KEY_BIOMETRIC, v).apply()

    private fun sha256Hex(text: String): String {
        val d = java.security.MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        return d.joinToString("") { "%02x".format(it) }
    }

    private fun setPinHash(pin: String) {
        val salt = UUID.randomUUID().toString().replace("-", "")
        val hash = sha256Hex(salt + ":" + pin)
        sp.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .putBoolean(KEY_PIN_ENABLED, true)
            .apply()
    }

    /** Задать 4-значный ПИН-код (сохраняется только солёный SHA-256). */
    fun setPin(pin: String): Boolean {
        if (pin.length != 4 || !pin.all { it.isDigit() }) return false
        setPinHash(pin)
        return true
    }

    /** Проверить 4-значный ПИН-код. */
    fun verifyPin(pin: String): Boolean {
        val hash = getStringSafe(KEY_PIN_HASH, "") ?: ""
        val salt = getStringSafe(KEY_PIN_SALT, "") ?: ""
        if (hash.isEmpty() || salt.isEmpty()) return false
        return sha256Hex(salt + ":" + pin) == hash
    }

    fun clearPin() {
        sp.edit()
            .remove(KEY_PIN_HASH)
            .remove(KEY_PIN_SALT)
            .putBoolean(KEY_PIN_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC, false)
            .apply()
    }

    /** Автоудаление сообщений: 0 = выкл., 24 = 24 ч, 168 = 7 дн. */
    var autoDeleteHours: Int
        get() = getIntSafe(KEY_AUTO_DELETE, 0)
        set(v) = sp.edit().putInt(KEY_AUTO_DELETE, v).apply()

    var focusMode: Boolean
        get() = getBooleanSafe(KEY_FOCUS, false)
        set(v) = sp.edit().putBoolean(KEY_FOCUS, v).apply()

    var notificationsOn: Boolean
        get() = getBooleanSafe(KEY_NOTIF, true)
        set(v) = sp.edit().putBoolean(KEY_NOTIF, v).apply()

    var soundsOn: Boolean
        get() = getBooleanSafe(KEY_SOUNDS, true)
        set(v) = sp.edit().putBoolean(KEY_SOUNDS, v).apply()

    /** Мгновенные фоновые уведомления (постоянный фоновый сервис, прямой канал связи). */
    var pushEnabled: Boolean
        get() = getBooleanSafe(KEY_PUSH, true)
        set(v) = sp.edit().putBoolean(KEY_PUSH, v).apply()

    // -------- Звук сообщений: индивидуальный переключатель по chatId --------
    private fun mutedKey(chatId: String): String = "chat_muted_" + chatId.replace(Regex("[^A-Za-z0-9_-]"), "_")

    fun isChatMuted(chatId: String): Boolean = getBooleanSafe(mutedKey(chatId), false)

    fun toggleChatMute(chatId: String): Boolean {
        val now = !isChatMuted(chatId)
        sp.edit().putBoolean(mutedKey(chatId), now).apply()
        return now
    }

    var profilePhotoVisible: Boolean
        get() = getBooleanSafe(KEY_PHOTO_VISIBLE, true)
        set(v) = sp.edit().putBoolean(KEY_PHOTO_VISIBLE, v).apply()

    /** АльтСвязь PRO: скрыть фото профиля от посторонних (не из контактов/переписки). */
    var hidePhotoFromStrangers: Boolean
        get() = getBooleanSafe(KEY_HIDE_PHOTO_FROM_STRANGERS, false)
        set(v) = sp.edit().putBoolean(KEY_HIDE_PHOTO_FROM_STRANGERS, v).apply()

    /** АльтСвязь PRO: запретить входящие звонки от незнакомцев. */
    var denyStrangersCalls: Boolean
        get() = getBooleanSafe(KEY_DENY_STRANGERS_CALLS, false)
        set(v) = sp.edit().putBoolean(KEY_DENY_STRANGERS_CALLS, v).apply()

    /** Основной цвет мессенджера: royal | emerald | violet | coral. */
    var themeMode: String
        get() = getStringSafe(KEY_THEME, "royal") ?: "royal"
        set(v) = sp.edit().putString(KEY_THEME, v).apply()

    /** Тёмная тема (false = светлая). */
    var darkTheme: Boolean
        get() = getBooleanSafe(KEY_DARK, false)
        set(v) = sp.edit().putBoolean(KEY_DARK, v).apply()

    var fontScale: Float
        get() = getFloatSafe(KEY_FONT_SCALE, 1f)
        set(v) = sp.edit().putFloat(KEY_FONT_SCALE, v).apply()

    var statusText: String
        get() = getStringSafe(KEY_STATUS_TEXT, "") ?: ""
        set(v) = sp.edit().putString(KEY_STATUS_TEXT, v).apply()

    /** «Кто может писать мне»: all | contacts | nobody. */
    var dmPrivacy: String
        get() = getStringSafe(KEY_DM_PRIVACY, "all") ?: "all"
        set(v) = sp.edit().putString(KEY_DM_PRIVACY, v).apply()

    /** Уведомлять о входах с новых устройств. */
    var notifyNewLogins: Boolean
        get() = getBooleanSafe(KEY_NOTIFY_NEW_LOGINS, true)
        set(v) = sp.edit().putBoolean(KEY_NOTIFY_NEW_LOGINS, v).apply()

    /** Запретить скриншоты в чатах (FLAG_SECURE). */
    var flagSecure: Boolean
        get() = getBooleanSafe(KEY_FLAG_SECURE, false)
        set(v) = sp.edit().putBoolean(KEY_FLAG_SECURE, v).apply()

    /** Усиленный щит от мошенников и фишинга: авто-проверка входящих ссылок и попыток выманить коды/деньги. */
    var antiScamEnabled: Boolean
        get() = getBooleanSafe(KEY_ANTI_SCAM, true)
        set(v) = sp.edit().putBoolean(KEY_ANTI_SCAM, v).apply()

    /** Резервный код восстановления пароля вида ALT-XXXX-XXXX. */
    var recoveryCode: String
        get() = getStringSafe(KEY_RECOVERY_CODE, "") ?: ""
        set(v) = sp.edit().putString(KEY_RECOVERY_CODE, v).apply()

    var favorites: String
        get() = getStringSafe(KEY_FAVORITES, "") ?: ""
        set(v) = sp.edit().putString(KEY_FAVORITES, v).apply()

    /** Режим автора официального канала «АльтСвязь · Новости»: разрешает публикацию постов. */
    var channelAuthorMode: Boolean
        get() = getBooleanSafe(KEY_CHANNEL_AUTHOR, false)
        set(v) = sp.edit().putBoolean(KEY_CHANNEL_AUTHOR, v).apply()

    /**
     * Создатель приложения: строго серверный флаг текущего аккаунта.
     * Никаких локальных эвристик по префиксу (@rods) или имени (Родион) —
     * флаг не должен «протекать» с другого аккаунта на этом же телефоне.
     */
    var isCreator: Boolean
        get() = getStringSafe(KEY_FLAGS_OWNER, "").equals(username.trim().lowercase(), ignoreCase = true) &&
            getBooleanSafe(KEY_IS_CREATOR, false)
        set(v) {
            sp.edit()
                .putBoolean(KEY_IS_CREATOR, v)
                .putString(KEY_FLAGS_OWNER, username.trim().lowercase())
                .commit()
        }

    // -------- Аккаунты (до 3, быстрое переключение АльтСвязь) --------
    private fun readAccounts(): MutableList<Account> {
        // saved_accounts_list — основной список сохранённых на устройстве аккаунтов.
        // Для совместимости читаем также прежний ключ saved_profiles и старый accounts_v2.
        val raw = getStringSafe(KEY_SAVED_ACCOUNTS_LIST, "")?.takeIf { it.isNotBlank() }
            ?: getStringSafe(KEY_SAVED_PROFILES, "")?.takeIf { it.isNotBlank() }
            ?: getStringSafe(KEY_ACCOUNTS_LEGACY, "") ?: ""
        if (raw.isBlank()) return mutableListOf()
        return try {
            val arr = JSONArray(raw)
            val out = mutableListOf<Account>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out.add(
                    Account(
                        userId = o.optString("user_id", "").ifEmpty { o.optString("user_key", "") },
                        username = o.optString("username", ""),
                        displayName = o.optString("display_name", ""),
                        token = o.optString("token", "").ifEmpty { o.optString("session_token", "") },
                        avatarPath = o.optString("avatar_path", ""),
                        avatarB64 = o.optString("avatar_b64", ""),
                        avatarUrl = o.optString("avatar_url", ""),
                        isVerified = o.optBoolean("is_verified", false),
                        isCreator = o.optBoolean("is_creator", false) &&
                            ru.neurorodion.altsvyaz.DeviceUtils.isCreator(o.optString("username", "")),
                        isPro = o.optBoolean("is_pro", false),
                        recoveryCode = o.optString("recovery_code", ""),
                    )
                )
            }
            out
        } catch (_: Exception) {
            mutableListOf()
        }
    }

    private fun persistAccounts(list: List<Account>) {
        val arr = JSONArray()
        for (a in list) {
            arr.put(
                JSONObject()
                    .put("user_id", a.userId)
                    .put("username", a.username)
                    .put("display_name", a.displayName)
                    .put("token", a.token)
                    .put("avatar_path", a.avatarPath)
                    .put("avatar_b64", a.avatarB64)
                    .put("avatar_url", a.avatarUrl)
                    .put("is_verified", a.isVerified)
                    .put("is_creator", a.isCreator)
                    .put("is_pro", a.isPro)
                    .put("recovery_code", a.recoveryCode)
            )
        }
        // Сразу фиксируем список на диске (commit) в основном ключе saved_accounts_list
        // и дублируем в saved_profiles для совместимости со старыми версиями.
        sp.edit()
            .putString(KEY_SAVED_ACCOUNTS_LIST, arr.toString())
            .putString(KEY_SAVED_PROFILES, arr.toString())
            .commit()
    }

    /** Сохранённые на устройстве аккаунты для экрана «Быстрый вход». */
    fun savedProfiles(): List<Account> = accounts().filter { it.username.isNotBlank() }

    /** Сохраняет/обновляет текущий аккаунт в списке saved_profiles (для переключения и после обновления APK). */
    fun syncCurrentAccount() {
        if (username.isEmpty()) return
        val list = accounts().toMutableList()
        val idx = list.indexOfFirst { it.username.equals(username, ignoreCase = true) }
        val cur = Account(
            userId = userKey,
            username = username,
            displayName = displayName,
            token = sessionToken,
            avatarPath = avatarPath,
            avatarB64 = avatarB64,
            avatarUrl = avatarUrl,
            isVerified = isVerified,
            isCreator = isCreator,
            isPro = profileIsPro,
            recoveryCode = recoveryCode,
        )
        if (idx >= 0) {
            list[idx] = cur
            persistAccounts(list)
            setActiveAccountIndex(idx)
        } else {
            list.add(cur)
            persistAccounts(list)
            setActiveAccountIndex(list.size - 1)
        }
    }

    fun accounts(): List<Account> {
        val list = readAccounts()
        // Первичная инициализация: текущий аккаунт становится единственным сохранённым
        if (list.isEmpty() && username.isNotEmpty()) {
            val seed = listOf(
                Account(
                    userId = userKey,
                    username = username,
                    displayName = displayName,
                    token = sessionToken,
                    avatarPath = avatarPath,
                    avatarB64 = avatarB64,
                    avatarUrl = avatarUrl,
                    isVerified = isVerified,
                    isCreator = isCreator,
                    isPro = profileIsPro,
                    recoveryCode = recoveryCode,
                )
            )
            persistAccounts(seed)
            return seed
        }
        return list
    }

    fun activeAccountIndex(): Int = getIntSafe(KEY_ACTIVE_ACCOUNT, 0)

    fun setActiveAccountIndex(i: Int) {
        sp.edit().putInt(KEY_ACTIVE_ACCOUNT, i).commit()
    }

    fun addAccount(acc: Account): Boolean {
        val list = accounts().toMutableList()
        if (list.any { it.username.equals(acc.username, ignoreCase = true) }) return false
        list.add(acc)
        persistAccounts(list)
        setActiveAccountIndex(list.size - 1)
        username = acc.username
        displayName = acc.displayName
        sessionToken = acc.token
        avatarPath = acc.avatarPath
        avatarUrl = acc.avatarUrl
        if (acc.userId.isNotEmpty()) userKey = acc.userId
        isVerified = acc.isVerified
        isCreator = acc.isCreator
        profileIsPro = acc.isPro
        recoveryCode = acc.recoveryCode
        if (acc.avatarB64.isNotEmpty()) avatarB64 = acc.avatarB64
        refreshAvatarB64FromFile(acc.avatarPath, acc.username)
        sp.edit().putBoolean(KEY_LOGGED_OUT, false).putBoolean(KEY_ONBOARDED, true).commit()
        resetAgeBlockIfCreator()
        return true
    }

    fun updateAccountAvatar(usernameKey: String, path: String) {
        val list = accounts().toMutableList()
        val idx = list.indexOfFirst { it.username.equals(usernameKey, ignoreCase = true) }
        if (idx >= 0) {
            list[idx] = list[idx].copy(avatarPath = path)
            persistAccounts(list)
        }
    }

    private fun refreshAvatarB64FromFile(path: String = avatarPath, user: String = username) {
        avatarB64 = ""
        try {
            val f = File(appContext.filesDir, path.ifEmpty { avatarFileName(user) })
            if (f.exists() && f.length() > 0) {
                avatarB64 = Base64.encodeToString(f.readBytes(), Base64.NO_WRAP)
            }
        } catch (_: Exception) { }
    }

    fun switchAccount(index: Int) {
        val list = accounts()
        if (index < 0 || index >= list.size) return
        val acc = list[index]
        username = acc.username
        displayName = acc.displayName
        sessionToken = acc.token
        avatarPath = acc.avatarPath
        avatarUrl = acc.avatarUrl
        if (acc.userId.isNotEmpty()) userKey = acc.userId
        isVerified = acc.isVerified
        isCreator = acc.isCreator
        profileIsPro = acc.isPro
        if (acc.recoveryCode.isNotEmpty()) recoveryCode = acc.recoveryCode
        refreshAvatarB64FromFile(acc.avatarPath, acc.username)
        if (acc.avatarB64.isNotEmpty() && avatarB64.isEmpty()) avatarB64 = acc.avatarB64
        setActiveAccountIndex(index)
        sp.edit().putBoolean(KEY_LOGGED_OUT, false).putBoolean(KEY_ONBOARDED, true).commit()
        resetAgeBlockIfCreator()
    }

    /**
     * Мгновенный вход в сохранённый на устройстве аккаунт (без пароля).
     * Возвращает Account при успехе или null, если аккаунт не найден.
     */
    fun quickLogin(usernameKey: String): Account? {
        val list = accounts()
        val idx = list.indexOfFirst { it.username.equals(usernameKey, ignoreCase = true) }
        if (idx < 0) return null
        val acc = list[idx]
        username = acc.username
        displayName = acc.displayName.ifEmpty { acc.username }
        sessionToken = acc.token
        avatarPath = acc.avatarPath
        avatarUrl = acc.avatarUrl
        if (acc.userId.isNotEmpty()) userKey = acc.userId
        isVerified = acc.isVerified
        isCreator = acc.isCreator
        profileIsPro = acc.isPro
        if (acc.recoveryCode.isNotEmpty()) recoveryCode = acc.recoveryCode
        refreshAvatarB64FromFile(acc.avatarPath, acc.username)
        if (acc.avatarB64.isNotEmpty() && avatarB64.isEmpty()) avatarB64 = acc.avatarB64
        setActiveAccountIndex(idx)
        sp.edit().putBoolean(KEY_ONBOARDED, true).putBoolean(KEY_LOGGED_OUT, false).commit()
        resetAgeBlockIfCreator()
        return acc
    }

    /** Удаляет аккаунт из сохранённых на устройстве (например, после удаления создателем). */
    fun removeSavedAccount(usernameKey: String = "", userKeyTarget: String = "") {
        val list = accounts().toMutableList()
        val before = list.size
        list.removeAll { acc ->
            (usernameKey.isNotBlank() && acc.username.equals(usernameKey, ignoreCase = true)) ||
                (userKeyTarget.isNotBlank() && acc.userId == userKeyTarget)
        }
        if (list.size != before) {
            persistAccounts(list)
            val active = activeAccountIndex().coerceIn(0, (list.size - 1).coerceAtLeast(0))
            setActiveAccountIndex(active)
        }
    }

    fun ensureDeviceIdentity() {
        try {
            if (userKey.isEmpty()) userKey = "u_" + UUID.randomUUID().toString().replace("-", "").take(16)
            if (deviceFp.isEmpty()) deviceFp = "altsvyaz_" + UUID.randomUUID().toString().replace("-", "").take(16)
        } catch (_: Throwable) {
            // Повреждённые SharedPreferences не должны ронять запуск приложения.
        }
    }

    /**
     * Мгновенно (через commit) сохраняет активный аккаунт после входа/регистрации
     * (POST /api/auth/quick): token, userId, username, displayName, avatarUrl,
     * isVerified, isCreator + запись в saved_profiles (список сохранённых аккаунтов).
     */
    fun persistAccountOnDisk(
        token: String,
        userId: String,
        usernameValue: String,
        displayNameValue: String,
        avatarUrlValue: String = "",
        verified: Boolean = false,
        creator: Boolean = false,
    ): Boolean {
        val u = usernameValue.trim()
        if (u.isEmpty() || token.isEmpty()) return false
        val dn = displayNameValue.trim().ifEmpty { u }
        // Строго доверяем серверному флагу текущего пользователя (без локальных эвристик).
        val creatorFlag = creator && ru.neurorodion.altsvyaz.DeviceUtils.isCreator(u)
        val ok = sp.edit()
            .putString(KEY_SESSION_TOKEN, token)
            .putString(KEY_USER_KEY, userId)
            .putString(KEY_USERNAME, u)
            .putString(KEY_DISPLAY, dn)
            .putString(KEY_AVATAR_URL, avatarUrlValue)
            .putBoolean(KEY_VERIFIED, verified)
            .putBoolean(KEY_IS_CREATOR, creatorFlag)
            .putString(KEY_FLAGS_OWNER, u.trim().lowercase())
            .putBoolean(KEY_ONBOARDED, true)
            .putBoolean(KEY_LOGGED_OUT, false)
            .commit()

        val list = accounts().toMutableList()
        val idx = list.indexOfFirst { it.username.equals(u, ignoreCase = true) }
        val old = if (idx >= 0) list[idx] else null
        val acc = Account(
            userId = userId.ifEmpty { old?.userId ?: "" },
            username = u,
            displayName = dn,
            token = token,
            avatarPath = old?.avatarPath ?: avatarPath,
            avatarB64 = old?.avatarB64 ?: avatarB64,
            avatarUrl = avatarUrlValue.ifEmpty { old?.avatarUrl ?: "" },
            isVerified = verified,
            isCreator = creatorFlag,
            isPro = profileIsPro,
            recoveryCode = old?.recoveryCode ?: recoveryCode,
        )
        if (idx >= 0) list[idx] = acc else list.add(acc)
        persistAccounts(list)
        setActiveAccountIndex(if (idx >= 0) idx else list.size - 1)
        if (creatorFlag) resetAgeBlockIfCreator()
        return ok
    }

    /** Принудительно фиксирует на диске текущую сессию и добавляет её в список сохранённых аккаунтов. */
    fun persistCurrentSessionToDisk(): Boolean {
        if (username.isEmpty() || sessionToken.isEmpty()) return false
        val ok = sp.edit()
            .putString(KEY_USER_KEY, userKey)
            .putString(KEY_USERNAME, username)
            .putString(KEY_DISPLAY, displayName)
            .putString(KEY_SESSION_TOKEN, sessionToken)
            .putString(KEY_AVATAR_PATH, avatarPath)
            .putString(KEY_AVATAR_URL, avatarUrl)
            .putBoolean(KEY_VERIFIED, isVerified)
            .putBoolean(KEY_IS_CREATOR, isCreator)
            .putString(KEY_FLAGS_OWNER, username.trim().lowercase())
            .putBoolean(KEY_ONBOARDED, true)
            .putBoolean(KEY_LOGGED_OUT, false)
            .commit()
        syncCurrentAccount()
        return ok
    }

    /**
     * Восстанавливает активную сессию из сохранённого списка аккаунтов, если
     * process был убит/телефон перезагружен и основные ключи не успели записаться.
     * После явного выхода (logout) не срабатывает.
     */
    fun restoreSessionFromSaved(): Boolean {
        if (getBooleanSafe(KEY_LOGGED_OUT, false)) return false
        if (username.isNotEmpty() && sessionToken.isNotEmpty() && onboarded) return false
        val list = accounts()
        if (list.isEmpty()) return false
        val preferred = activeAccountIndex().coerceIn(0, list.size - 1)
        val candidates = listOf(list[preferred]) + list
        val acc = candidates.firstOrNull { it.username.isNotBlank() && it.token.isNotBlank() } ?: return false
        val realIdx = list.indexOfFirst { it.username.equals(acc.username, ignoreCase = true) }.coerceAtLeast(0)
        val ok = sp.edit()
            .putString(KEY_USERNAME, acc.username)
            .putString(KEY_DISPLAY, acc.displayName.ifEmpty { acc.username })
            .putString(KEY_SESSION_TOKEN, acc.token)
            .putString(KEY_USER_KEY, acc.userId)
            .putString(KEY_AVATAR_PATH, acc.avatarPath)
            .putString(KEY_AVATAR_URL, acc.avatarUrl)
            .putBoolean(KEY_VERIFIED, acc.isVerified)
            .putBoolean(KEY_IS_CREATOR, acc.isCreator)
            .putString(KEY_FLAGS_OWNER, acc.username.trim().lowercase())
            .putBoolean(KEY_ONBOARDED, true)
            .putBoolean(KEY_LOGGED_OUT, false)
            .putInt(KEY_ACTIVE_ACCOUNT, realIdx)
            .commit()
        if (ok) {
            if (acc.avatarB64.isNotEmpty()) avatarB64 = acc.avatarB64
            refreshAvatarB64FromFile(acc.avatarPath, acc.username)
            resetAgeBlockIfCreator()
        }
        return ok
    }

    fun logout() {
        sp.edit()
            .remove(KEY_USERNAME)
            .remove(KEY_DISPLAY)
            .remove(KEY_EMAIL)
            .remove(KEY_SESSION_TOKEN)
            .remove(KEY_IS_PRO)
            .remove(KEY_VERIFIED)
            .remove(KEY_IS_CREATOR)
            .remove(KEY_FLAGS_OWNER)
            .remove(KEY_VERIFY_CODE)
            .remove(KEY_NEEDS_AUTO_VERIFY)
            .remove(KEY_AVATAR_PATH)
            .remove(KEY_AVATAR_URL)
            .remove(KEY_BIO)
            .remove(KEY_AVATAR_B64)
            .remove(KEY_RECOVERY_CODE)
            .putBoolean(KEY_ONBOARDED, false)
            .putBoolean(KEY_LOGGED_OUT, true)
            // Список сохранённых аккаунтов (saved_profiles) и возрастная отметка НЕ стираются:
            // после выхода на экране входа доступна карточка «Быстрый вход».
            .putBoolean(KEY_INVISIBLE, false)
            .putBoolean(KEY_HIDE_PHOTO_FROM_STRANGERS, false)
            .putBoolean(KEY_DENY_STRANGERS_CALLS, false)
            .commit()
    }

    companion object {
        private const val NAME = "altsvyaz_prefs"
        private const val KEY_USER_KEY = "user_key"
        private const val KEY_DEVICE_FP = "device_fp"
        private const val KEY_USERNAME = "username"
        private const val KEY_DISPLAY = "display_name"
        private const val KEY_EMAIL = "email"
        private const val KEY_BIO = "bio"
        private const val KEY_AVATAR_B64 = "avatar_b64"
        private const val KEY_SESSION_TOKEN = "session_token"
        private const val KEY_AVATAR_PATH = "avatar_path"
        private const val KEY_AVATAR_URL = "avatar_url"
        private const val KEY_IS_CREATOR = "is_creator"
        private const val KEY_LOGGED_OUT = "logged_out"
        private const val KEY_AGE_OK = "age_ok"
        private const val KEY_UNDERAGE_BLOCKED = "underage_blocked"
        private const val KEY_ONBOARDED = "onboarded"
        private const val KEY_INVISIBLE = "invisible"
        private const val KEY_SHOW_BATTERY = "show_battery"
        private const val KEY_IS_PRO = "profile_is_pro"
        private const val KEY_VERIFIED = "profile_is_verified"
        private const val KEY_FLAGS_OWNER = "profile_flags_owner"
        private const val KEY_VERIFY_CODE = "profile_verify_code"
        private const val KEY_NEEDS_AUTO_VERIFY = "profile_needs_auto_verify"
        private const val KEY_SAVED_ACCOUNTS_LIST = "saved_accounts_list"
        private const val KEY_SAVED_PROFILES = "saved_profiles"
        private const val KEY_ACCOUNTS_LEGACY = "accounts_v2"
        private const val KEY_ACTIVE_ACCOUNT = "active_account"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_ENABLED = "pin_enabled"
        private const val KEY_BIOMETRIC = "biometric_enabled"
        private const val KEY_AUTO_DELETE = "auto_delete_hours"
        private const val KEY_FOCUS = "focus_mode"
        private const val KEY_NOTIF = "notifications_on"
        private const val KEY_SOUNDS = "sounds_on"
        private const val KEY_PUSH = "push_service_enabled"
        private const val KEY_PHOTO_VISIBLE = "profile_photo_visible"
        private const val KEY_HIDE_PHOTO_FROM_STRANGERS = "hide_photo_from_strangers"
        private const val KEY_DENY_STRANGERS_CALLS = "deny_strangers_calls"
        private const val KEY_THEME = "theme_mode"
        private const val KEY_DARK = "dark_theme"
        private const val KEY_FONT_SCALE = "font_scale"
        private const val KEY_STATUS_TEXT = "status_text"
        private const val KEY_FAVORITES = "favorites_notes"
        private const val KEY_CHANNEL_AUTHOR = "channel_author_mode"
        private const val KEY_DM_PRIVACY = "dm_privacy"
        private const val KEY_NOTIFY_NEW_LOGINS = "notify_new_logins"
        private const val KEY_FLAG_SECURE = "flag_secure"
        private const val KEY_ANTI_SCAM = "anti_scam_enabled"
        private const val KEY_RECOVERY_CODE = "recovery_code"
    }
}

