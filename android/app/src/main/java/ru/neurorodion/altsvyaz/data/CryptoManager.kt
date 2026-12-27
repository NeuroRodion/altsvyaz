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
        try {
            CryptoE2EE.ensureKeys(context, userKey)
        } catch (t: Throwable) {
            t.printStackTrace()
            ""
        }

    fun ownPublicKey(context: Context, userKey: String): String =
        try {
            CryptoE2EE.ownPublicKey(context, userKey)
        } catch (t: Throwable) {
            t.printStackTrace()
            ""
        }

    /** Шифрует текст открытым ключом собеседника (формат e2ee:v2:). */
    fun encrypt(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        plaintext: String,
    ): String? = try {
        CryptoE2EE.encrypt(context, userKey, peerPublicKeyB64, plaintext)
    } catch (t: Throwable) {
        t.printStackTrace()
        null
    }

    /** Расшифровывает e2ee:v2:/e2ee:v1:; обычный текст возвращает как есть. */
    fun decrypt(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        text: String,
    ): String? = try {
        CryptoE2EE.decrypt(context, userKey, peerPublicKeyB64, text)
    } catch (t: Throwable) {
        t.printStackTrace()
        null
    }

    /**
     * Безопасный текст для UI: расшифровывает шифротекст, а при неудаче возвращает
     * понятную заглушку —raw-префикс «e2ee:v2:…» никогда не попадает пользователю.
     */
    fun decryptForDisplay(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        text: String,
    ): String = try {
        if (!isEncrypted(text)) text
        else if (peerPublicKeyB64.isBlank()) LOCKED_PLACEHOLDER
        else decrypt(context, userKey, peerPublicKeyB64, text) ?: LOCKED_PLACEHOLDER
    } catch (t: Throwable) {
        t.printStackTrace()
        LOCKED_PLACEHOLDER
    }

    fun isPeerKeyChanged(context: Context, peerId: String, peerPublicKeyB64: String): Boolean =
        try {
            CryptoE2EE.isPeerKeyChanged(context, peerId, peerPublicKeyB64)
        } catch (t: Throwable) {
            t.printStackTrace()
            false
        }

    fun rememberPeerKey(context: Context, peerId: String, peerPublicKeyB64: String) {
        try {
            CryptoE2EE.rememberPeerKey(context, peerId, peerPublicKeyB64)
        } catch (t: Throwable) {
            t.printStackTrace()
        }
    }

    fun trustPeerKey(context: Context, peerId: String, peerPublicKeyB64: String) {
        try {
            CryptoE2EE.trustPeerKey(context, peerId, peerPublicKeyB64)
        } catch (t: Throwable) {
            t.printStackTrace()
        }
    }

    fun fingerprint(context: Context, userKey: String, peerPublicKeyB64: String): String =
        try {
            CryptoE2EE.fingerprint(context, userKey, peerPublicKeyB64)
        } catch (t: Throwable) {
            t.printStackTrace()
            ""
        }

    fun verificationSymbols(context: Context, userKey: String, peerPublicKeyB64: String): List<String> =
        try {
            CryptoE2EE.verificationSymbols(context, userKey, peerPublicKeyB64)
        } catch (t: Throwable) {
            t.printStackTrace()
            emptyList()
        }

    fun deviceFingerprint(context: Context, userKey: String): String =
        try {
            CryptoE2EE.deviceFingerprint(context, userKey)
        } catch (t: Throwable) {
            t.printStackTrace()
            ""
        }
}
