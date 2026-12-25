package ru.neurorodion.altsvyaz.data

import android.content.Context

/**
 * Локальный «Щит от мошенников» для АльтСвязь.
 *
 * Работает полностью на телефоне (без сети и без отправки текста на сервер),
 * поэтому проверяет входящие сообщения даже в зашифрованных E2EE-чатах —
 * анализ выполняется уже после расшифровки на устройстве.
 *
 * Ищет типичные сценарии социальной инженерии:
 *  - фишинговые ссылки (короткие редиректы, IP-адреса, punycode, http://,
 *    домены-подделки под банки/госуслуги/маркетплейсы, «оплата/бонус/вход»);
 *  - просьбы перевести деньги (перевод, «скинь на карту», СБП, крипта, приз);
 *  - просьбы назвать код из СМС, банка, приложения или звонка;
 *  - просьбы сообщить пароль, ПИН-код, CVV или данные банковской карты.
 */
object AntiScamGuard {

    enum class Threat(val label: String) {
        PHISHING_LINK("подозрительная ссылка"),
        MONEY_REQUEST("просьба перевести деньги"),
        SMS_CODE("просьба назвать код из СМС или банка"),
        PASSWORD("просьба сообщить пароль или данные карты"),
    }

    data class Verdict(
        val suspicious: Boolean = false,
        val threats: List<Threat> = emptyList(),
    ) {
        val summary: String
            get() = threats.joinToString(" · ") { it.label }

        fun mergedWith(other: Verdict): Verdict {
            if (!other.suspicious) return this
            if (!this.suspicious) return other
            return Verdict(
                suspicious = true,
                threats = (this.threats + other.threats).distinct(),
            )
        }
    }

    private const val PREFS = "altsvyaz_antiscam_v1"
    private const val KEY_BLOCKED = "blocked_peers"

    // ------------------------------------------------------------------
    // Разбор сообщения
    // ------------------------------------------------------------------

    private val URL_REGEX = Regex(
        """(?i)(?:https?://|www\.)[^\s<>"'«»]+|(?i)\b(?:[a-z0-9-]+\.)+(?:ru|com|net|org|info|io|me|cc|xyz|top|club|site|online|tk|ml|ga|cf|gq|biz|pro|shop|store|app|link|click|live|vip|icu|fit|fun|work|today|space|website|digital|monster|quest|buzz|rest|cyou|sbs|cfd)\b(?:/[^\s<>"'«»]*)?"""
    )

    private val IP_HOST_REGEX = Regex("""^\d{1,3}(?:\.\d{1,3}){3}$""")

    private val SHORTENERS = setOf(
        "bit.ly", "tinyurl.com", "t.co", "goo.gl", "is.gd", "v.gd", "cutt.ly",
        "clck.ru", "u.to", "vk.cc", "ow.ly", "rb.gy", "shorturl.at", "s.id",
        "clc.am", "tiny.cc", "lnkd.in", "shorte.st", "adf.ly", "qps.ru",
        "ami.mn", "zpr.io", "kurl.ru", "fas.st", "li.ru", "d9r.ru",
    )

    private val SUSPICIOUS_TLDS = setOf(
        "xyz", "top", "club", "site", "online", "tk", "ml", "ga", "cf", "gq",
        "biz", "click", "link", "live", "vip", "icu", "fit", "fun", "work",
        "today", "space", "website", "digital", "monster", "quest", "buzz",
        "rest", "cyou", "sbs", "cfd", "su", "pw", "cc", "ws", "pro", "shop",
    )

    private val TRUSTED_HOSTS = setOf(
        "neurorodion.github.io",
        "github.io",
        "altsvyaz.ru",
        "altsvyaz.com",
        "meet.jit.si",
        "jit.si",
    )

    private val PHISH_HOST_KEYWORDS = listOf(
        "sber", "sberbank", "tinkoff", "tbank", "vtb", "alfabank", "gazprom",
        "gosuslugi", "pfr", "nalog", "fns", "mos", "gov", "bank", "banka",
        "online-bank", "onlinebank", "banki", "pay", "payment", "plat", "oplat",
        "bonus", "bonusi", "promo", "priz", "vyigrysh", "win", "giveaway",
        "login", "signin", "verify", "verification", "account", "secure",
        "security", "support", "helpdesk", "official", "altsvyaz", "alt-svyaz",
        "ozon", "wildberries", "wb", "avito", "pochta", "post", "dostavka",
        "cdek", "yandex", "yandexgo", "taxi", "qiwi", "yoomoney", "crypto",
    )

    private val PHISH_PATH_KEYWORDS = listOf(
        "login", "signin", "verify", "verification", "confirm", "account",
        "secure", "security", "pay", "payment", "oplat", "bonus", "promo",
        "priz", "vyigrysh", "wallet", "card", "sms", "code", "restore",
        "auth", "session", "token", "gift", "money", "refund", "vozvrat",
    )

    private val MONEY_PATTERNS = listOf(
        Regex("""перевед[иa]?те?\b.{0,32}(деньг|денег|средств|сумм|руб|тыс|карт|счет|счёт|\d)"""),
        Regex("""перевест[иь]\s+.{0,24}(деньг|денег|средств|сумм|руб|карт|счет|счёт)"""),
        Regex("""переведи(те)?\s+(мне\s+)?(на\s+карту|денег|деньги|руб)"""),
        Regex("""скинь(те)?\s+.{0,24}(деньг|денег|руб|тыс|карт|на\s+карту)"""),
        Regex("""займ[ии]те?\b|одолж[ии]те?\b|занять\s+денег"""),
        Regex("""срочно\s+нужн[ыоа]\s+(деньги|средства|сумма)"""),
        Regex("""нужн[ыоа]\s+(деньги|средства)\s+.{0,20}(срочно|помог|перевед)"""),
        Regex("""(переведи(те)?|перечисли(те)?|положи(те)?|закинь(те)?)\s+.{0,20}на\s+карт"""),
        Regex("""(номер|реквизиты?|данные)\s+.{0,12}карт"""),
        Regex("""\bсбп\b|оплати(те)?\s+.{0,24}(доставк|штраф|налог|пошлин|услуг|заказ)"""),
        Regex("""оплат[аиуе]\s+.{0,24}(доставк|штраф|налог|пошлин|заказ|товар)"""),
        Regex("""оплати(те)?\s+.{0,16}(по\s+ссылке|сейчас|быстро|срочно)"""),
        Regex("""(получи(те)?|забери(те)?)\s+.{0,20}(выигрыш|приз|деньги|компенсац|возврат)"""),
        Regex("""(выигрыш|приз|компенсац|возврат\s+средств|наследств)\b"""),
        Regex("""(крипт|usdt|биткоин|bitcoin|btc|eth|ton)\b.{0,24}(перевед|отправ|кошел|скинь|оплат)"""),
        Regex("""(перевед|отправ|скинь|положи)\w*\s+.{0,20}(крипт|usdt|btc|ton)"""),
        Regex("""предоплат|залог\s+.{0,20}(внеси|оплат|перевед)"""),
        Regex("""верн[ии](те)?\s+долг|отдай(те)?\s+долг"""),
    )

    private val SMS_CODE_PATTERNS = listOf(
        Regex("""код\s+.{0,16}(из\s+)?(смс|sms|сообщени|банка|банк|приложени|телефон|звонк)"""),
        Regex("""(смс|sms)[\s-]*код"""),
        Regex("""(назови(те)?|скажи(те)?|сообщи(те)?|пришли(те)?|отправь(те)?|продиктуй(те)?|введи(те)?|напиши(те)?)\s+.{0,20}(код|цифр)"""),
        Regex("""(код\s+подтвержден|код\s+для\s+входа|код\s+доступа|одноразов\w*\s+код|секретн\w*\s+код)"""),
        Regex("""(прислать|пришли|прислали|отправить|скинуть)\s+.{0,16}(код|смс|sms)"""),
        Regex("""код\s+.{0,12}сейчас|сейчас\s+придет\s+код|скоро\s+придет\s+(код|смс)"""),
        Regex("""\bсмс\b.{0,20}(код|цифр|подтвержд)"""),
        Regex("""цифр[ыа]\s+.{0,16}(из\s+смс|из\s+сообщени|подтвержден)"""),
        Regex("""(код|подтвержден\w*)\s+.{0,12}(банк|сбер|тинькоф|т-банк|втб)"""),
    )

    private val PASSWORD_PATTERNS = listOf(
        Regex("""парол[ьяею]?\b"""),
        Regex("""пин[\s-]*код"""),
        Regex("""\b(cvv|cvc|cvv2|cvc2)\b"""),
        Regex("""(три|3)\s+цифр[ыа]\s+.{0,20}(оборот|карт)"""),
        Regex("""(код|число)\s+.{0,12}на\s+оборот"""),
        Regex("""(данные|реквизиты?|номер|срок\s+действия)\s+.{0,16}(банковск\w*\s+)?карт"""),
        Regex("""логин\s+и\s+парол|логин\s*/\s*парол"""),
        Regex("""(введи(те)?|назови(те)?|скажи(те)?|сообщи(те)?|пришли(те)?)\s+.{0,20}(парол|пин|cvv|cvc)"""),
        Regex("""парол[ья]\s+(от\s+)?(банка|почты|аккаунта|госуслуг|приложения|кошелька)"""),
    )

    /** Приводит текст к нижнему регистру, убирает невидимые символы и лишние пробелы. */
    private fun normalize(text: String): String = text
        .replace("\u200B", "")
        .replace("\u200C", "")
        .replace("\u200D", "")
        .replace("\uFEFF", "")
        .replace('ё', 'е')
        .replace('Ё', 'е')
        .lowercase()
        .replace(Regex("""[ \t\u00A0]+"""), " ")
        .trim()

    private fun extractHost(url: String): String? {
        var s = url.trim().trimEnd('.', ',', ')', ']', ';', '!', '?', '»', '"', '\'')
        s = s.replace(Regex("""(?i)^https?://"""), "")
        s = s.substringBefore('/').substringBefore('?').substringBefore('#')
        if (s.contains('@')) s = s.substringAfterLast('@')
        s = s.replace(Regex(""":\d+$"""), "")
        return s.lowercase().takeIf { it.isNotBlank() && it.contains('.') }
    }

    private fun isPhishingLink(raw: String): Boolean {
        val url = raw.trim().trimEnd('.', ',', ')', ']', ';', '!', '?', '»', '"', '\'')
        val lower = url.lowercase()
        if (lower.startsWith("http://")) return true
        val host = extractHost(lower) ?: return false
        if (TRUSTED_HOSTS.any { host == it || host.endsWith(".$it") }) return false
        if (IP_HOST_REGEX.matches(host)) return true
        if (host.contains("xn--")) return true
        if (SHORTENERS.any { host == it || host.endsWith(".$it") }) return true
        val tld = host.substringAfterLast('.', "")
        if (tld in SUSPICIOUS_TLDS) return true
        if (lower.contains('@')) return true
        if (host.count { it == '.' } >= 4) return true
        if (PHISH_HOST_KEYWORDS.any { host.contains(it) }) return true
        val path = lower.substringAfter(host, "")
        if (PHISH_PATH_KEYWORDS.any { path.contains(it) }) return true
        return false
    }

    /** Основная проверка текста входящего сообщения. */
    fun analyze(text: String): Verdict {
        if (text.isBlank()) return Verdict()
        val norm = normalize(text)
        if (norm.isEmpty()) return Verdict()
        val threats = LinkedHashSet<Threat>()

        val links = URL_REGEX.findAll(text).map { it.value }.toList()
        if (links.any { isPhishingLink(it) }) threats.add(Threat.PHISHING_LINK)
        if (MONEY_PATTERNS.any { it.containsMatchIn(norm) }) threats.add(Threat.MONEY_REQUEST)
        if (SMS_CODE_PATTERNS.any { it.containsMatchIn(norm) }) threats.add(Threat.SMS_CODE)
        if (PASSWORD_PATTERNS.any { it.containsMatchIn(norm) }) threats.add(Threat.PASSWORD)

        return Verdict(threats.isNotEmpty(), threats.toList())
    }

    /**
     * Сообщение считается подозрительным только от незнакомца:
     * личный чат (не канал/группа), не «Избранное» и у нас ещё нет исходящих сообщений.
     */
    fun isStrangerChat(
        isChannelOrGroup: Boolean,
        isSelfChat: Boolean,
        hasOutgoingMessages: Boolean,
    ): Boolean = !isChannelOrGroup && !isSelfChat && !hasOutgoingMessages

    // ------------------------------------------------------------------
    // Локальная блокировка (хранится только на устройстве)
    // ------------------------------------------------------------------

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun peerKey(peerId: String): String =
        peerId.trim().ifBlank { "unknown" }

    fun isBlocked(context: Context, peerId: String): Boolean {
        if (peerId.isBlank()) return false
        val set = prefs(context).getStringSet(KEY_BLOCKED, emptySet()) ?: emptySet()
        return peerKey(peerId) in set
    }

    fun block(context: Context, peerId: String) {
        if (peerId.isBlank()) return
        val sp = prefs(context)
        val set = (sp.getStringSet(KEY_BLOCKED, emptySet()) ?: emptySet()).toMutableSet()
        set.add(peerKey(peerId))
        sp.edit().putStringSet(KEY_BLOCKED, set).apply()
    }

    fun unblock(context: Context, peerId: String) {
        if (peerId.isBlank()) return
        val sp = prefs(context)
        val set = (sp.getStringSet(KEY_BLOCKED, emptySet()) ?: emptySet()).toMutableSet()
        set.remove(peerKey(peerId))
        sp.edit().putStringSet(KEY_BLOCKED, set).apply()
    }
}
