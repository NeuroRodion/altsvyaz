package ru.neurorodion.altsvyaz.data

import android.content.Context

/**
 * АльтСвязь E2EE — единая точка входа для сквозного шифрования личных сообщений.
 *
 * Стек: ECDH на кривой secp256r1 (P-256) → HKDF-SHA256 → AES-256-GCM.
 * Ключи генерируются и хранятся только на устройстве (AndroidKeyStore + приватные prefs),
 * на сервер публикуется лишь открытый ключ. Перед отправкой любого личного сообщения
 * текст шифруется ключом собеседника, поэтому на сервере хранится только шифротекст,
 * а у получателя автоматически расшифровывается в читаемый текст.
 *
 * Функциональность бесплатна для всех пользователей.
 */
object CryptoManager {
    /** Человекочитаемое описание стека (для экранов безопасности). */
    const val ALGORITHM_LABEL = "ECDH secp256r1 + HKDF-SHA256 + AES-256-GCM"

    /** Текст-заглушка, если расшифровать сообщение не удалось (сырой префикс не показываем). */
    const val LOCKED_PLACEHOLDER = "🔒 Зашифрованное сообщение"

    fun isEncrypted(text: String): Boolean = CryptoE2EE.isE2ee(text)

    fun ensureKeys(context: Context, userKey: String): String =
        CryptoE2EE.ensureKeys(context, userKey)

    fun ownPublicKey(context: Context, userKey: String): String =
        CryptoE2EE.ownPublicKey(context, userKey)

    /** Шифрует текст открытым ключом собеседника (формат e2ee:v2:). */
    fun encrypt(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        plaintext: String,
    ): String? = CryptoE2EE.encrypt(context, userKey, peerPublicKeyB64, plaintext)

    /** Расшифровывает e2ee:v2:/e2ee:v1:; обычный текст возвращает как есть. */
    fun decrypt(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        text: String,
    ): String? = CryptoE2EE.decrypt(context, userKey, peerPublicKeyB64, text)

    /**
     * Безопасный текст для UI: расшифровывает шифротекст, а при неудаче возвращает
     * понятную заглушку —raw-префикс «e2ee:v2:…» никогда не попадает пользователю.
     */
    fun decryptForDisplay(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        text: String,
    ): String {
        if (!isEncrypted(text)) return text
        if (peerPublicKeyB64.isBlank()) return LOCKED_PLACEHOLDER
        return decrypt(context, userKey, peerPublicKeyB64, text) ?: LOCKED_PLACEHOLDER
    }

    fun isPeerKeyChanged(context: Context, peerId: String, peerPublicKeyB64: String): Boolean =
        CryptoE2EE.isPeerKeyChanged(context, peerId, peerPublicKeyB64)

    fun rememberPeerKey(context: Context, peerId: String, peerPublicKeyB64: String) =
        CryptoE2EE.rememberPeerKey(context, peerId, peerPublicKeyB64)

    fun trustPeerKey(context: Context, peerId: String, peerPublicKeyB64: String) =
        CryptoE2EE.trustPeerKey(context, peerId, peerPublicKeyB64)

    fun fingerprint(context: Context, userKey: String, peerPublicKeyB64: String): String =
        CryptoE2EE.fingerprint(context, userKey, peerPublicKeyB64)

    fun verificationSymbols(context: Context, userKey: String, peerPublicKeyB64: String): List<String> =
        CryptoE2EE.verificationSymbols(context, userKey, peerPublicKeyB64)

    fun deviceFingerprint(context: Context, userKey: String): String =
        CryptoE2EE.deviceFingerprint(context, userKey)
}
