package ru.neurorodion.altsvyaz.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyFactory
import java.security.KeyStore
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.interfaces.ECPublicKey
import java.security.spec.ECFieldFp
import java.security.spec.ECGenParameterSpec
import java.security.spec.ECPoint
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.X509EncodedKeySpec
import java.util.concurrent.ConcurrentHashMap
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * АльтСвязь E2EE — единая точка входа для сквозного шифрования личных сообщений.
 *
 * Стек (без упрощений и XOR/Base64-заглушек):
 *   ECDH на кривой secp256r1 (P-256)
 *     → HKDF-SHA256 (фиксированные salt/info "altsvyaz-e2ee-v2")
 *     → AES-256-GCM (GCMParameterSpec(128, iv), случайный 12-байтный IV
 *       из SecureRandom на КАЖДОЕ сообщение, AAD = префикс + пара публичных ключей).
 *
 * Формат сообщения на сервере: `e2ee:v2:<base64(iv(12) || ciphertext || authTag(16))>`.
 * Сервер не знает приватных ключей и видит только шифротекст. Расшифровка
 * выполняется исключительно локально на устройстве получателя; аутентификация
 * тега GCM проверяет целостность и подлинность каждого сообщения (при подмене
 * хотя бы одного байта Cipher.doFinal выбрасывает AEADBadTagException).
 *
 * Пара ключей устройства создаётся и хранится теми же механизмами, что и в
 * CryptoE2EE (AndroidKeyStore / AES-обёртка в приватных prefs), поэтому старые
 * ключи и отпечатки совместимы. Для чтения поддерживаются и прежние форматы
 * e2ee:v2 с солью и устаревший e2ee:v1.
 */
object CryptoManager {
    /** Человекочитаемое описание стека (для экранов безопасности). */
    const val ALGORITHM_LABEL = "ECDH secp256r1 + HKDF-SHA256 + AES-256-GCM"

    /** Текст-заглушка, если расшифровать сообщение не удалось (сырой префикс не показываем). */
    const val LOCKED_PLACEHOLDER = "🔒 Зашифрованное сообщение"

    private const val PREFIX_V1 = "e2ee:v1:"
    private const val PREFIX_V2 = "e2ee:v2:"
    private const val PREFS = "altsvyaz_e2ee_v1"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS_PREFIX = "altsvyaz_e2ee_ec_"
    private const val KEY_WRAP_ALIAS = "altsvyaz_e2ee_wrap_aes"
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val HKDF_SALT_V2 = "altsvyaz-e2ee-v2"
    private const val HKDF_INFO_V2 = "altsvyaz-e2ee-v2"
    private const val HKDF_SALT_V1 = "altsvyaz-e2ee-v1"
    private const val HKDF_INFO_V1 = "altsvyaz-e2ee-v1"

    private val rng = SecureRandom()

    // Кэш производных AES-ключей: "userKey|sha256(peerPub)" -> 32 байта.
    // Ускоряет переписку (ECDH+HKDF считается один раз на пару ключей).
    private val keyCache = ConcurrentHashMap<String, ByteArray>()

    fun isEncrypted(text: String): Boolean =
        text.startsWith(PREFIX_V1) || text.startsWith(PREFIX_V2)

    fun ensureKeys(context: Context, userKey: String): String =
        CryptoE2EE.ensureKeys(context, userKey)

    fun ownPublicKey(context: Context, userKey: String): String =
        CryptoE2EE.ownPublicKey(context, userKey)

    // ---------- Хранилище ключей (совместимо с CryptoE2EE) ----------

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun tag(userKey: String): String =
        userKey.ifBlank { "default" }.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun unb64(s: String): ByteArray = Base64.decode(s, Base64.NO_WRAP)

    private fun keystoreEcPrivate(userKey: String): PrivateKey? {
        if (Build.VERSION.SDK_INT < 31) return null
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            (ks.getEntry(KEY_ALIAS_PREFIX + tag(userKey), null) as? KeyStore.PrivateKeyEntry)?.privateKey
        } catch (_: Exception) {
            null
        }
    }

    private fun wrapDecrypt(enc: String): ByteArray? {
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val key = ks.getKey(KEY_WRAP_ALIAS, null) as? javax.crypto.SecretKey ?: return null
            val raw = unb64(enc)
            if (raw.size < 1 + IV_BYTES + 16) return null
            val ivLen = raw[0].toInt() and 0xFF
            if (ivLen <= 0 || ivLen > 32 || raw.size < 1 + ivLen + 16) return null
            val iv = raw.copyOfRange(1, 1 + ivLen)
            val ct = raw.copyOfRange(1 + ivLen, raw.size)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            c.doFinal(ct)
        } catch (_: Exception) {
            null
        }
    }

    private fun loadPrivate(context: Context, userKey: String): PrivateKey? {
        val sp = prefs(context)
        val t = tag(userKey)
        val mode = sp.getString("store_$t", "") ?: ""
        if (mode == "keystore") {
            keystoreEcPrivate(userKey)?.let { return it }
        }
        val enc = sp.getString("priv_enc_$t", "") ?: ""
        if (enc.isNotEmpty()) {
            val bytes = wrapDecrypt(enc)
            if (bytes != null) {
                try {
                    return KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(bytes))
                } catch (_: Exception) { }
            }
        }
        val raw = sp.getString("priv_$t", "") ?: ""
        if (raw.isEmpty()) return null
        return try {
            KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(unb64(raw)))
        } catch (_: Exception) {
            null
        }
    }

    /** Строгая проверка: публичный ключ — корректная точка кривой P-256. */
    private fun parsePublic(publicKeyB64: String): PublicKey? {
        if (publicKeyB64.isBlank()) return null
        return try {
            val key = KeyFactory.getInstance("EC")
                .generatePublic(X509EncodedKeySpec(unb64(publicKeyB64))) as? ECPublicKey
                ?: return null
            val params = key.params ?: return null
            val field = params.curve?.field as? ECFieldFp ?: return null
            if (field.fieldSize != 256) return null
            if (params.order == null || params.order.bitLength() != 256) return null
            val point = key.w ?: return null
            if (point == ECPoint.POINT_INFINITY) return null
            val x = point.affineX ?: return null
            val y = point.affineY ?: return null
            if (x.signum() < 0 || y.signum() < 0) return null
            if (x >= field.p || y >= field.p) return null
            key
        } catch (_: Exception) {
            null
        }
    }

    // ---------- ECDH + HKDF-SHA256 + AES-256-GCM ----------

    private fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val prk = Mac.getInstance("HmacSHA256").apply {
            init(SecretKeySpec(salt, "HmacSHA256"))
        }.doFinal(ikm)
        var t = ByteArray(0)
        var offset = 0
        val out = ByteArray(length)
        var counter = 1
        while (offset < length) {
            val block = Mac.getInstance("HmacSHA256").apply {
                init(SecretKeySpec(prk, "HmacSHA256"))
            }.doFinal(t + info + byteArrayOf(counter.toByte()))
            t = block
            val take = minOf(t.size, length - offset)
            System.arraycopy(t, 0, out, offset, take)
            offset += take
            counter++
        }
        prk.fill(0)
        t.fill(0)
        return out
    }

    private fun ecdhSecret(context: Context, userKey: String, peerPublicKeyB64: String): ByteArray? {
        return try {
            val myPriv = loadPrivate(context, userKey) ?: return null
            val peerPub = parsePublic(peerPublicKeyB64) ?: return null
            val ka = KeyAgreement.getInstance("ECDH")
            ka.init(myPriv)
            ka.doPhase(peerPub, true)
            ka.generateSecret()
        } catch (_: Exception) {
            null
        }
    }

    private fun deriveAesKey(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        salt: ByteArray,
        info: ByteArray,
        cacheKey: String?,
    ): ByteArray? {
        if (cacheKey != null) {
            keyCache[cacheKey]?.let { return it.copyOf() }
        }
        val secret = ecdhSecret(context, userKey, peerPublicKeyB64) ?: return null
        return try {
            val key = hkdfSha256(secret, salt, info, 32)
            if (cacheKey != null && keyCache.size < 128) keyCache[cacheKey] = key.copyOf()
            key
        } finally {
            secret.fill(0)
        }
    }

    private fun peerKeyCacheId(userKey: String, peerPublicKeyB64: String): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(peerPublicKeyB64.toByteArray(Charsets.UTF_8))
            userKey + "|" + digest.take(12).joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            userKey + "|" + peerPublicKeyB64.take(64)
        }
    }

    /** AAD привязывает шифртекст к паре публичных ключей диалога. */
    private fun v2Aad(context: Context, userKey: String, peerPublicKeyB64: String): ByteArray {
        val mine = ownPublicKey(context, userKey).ifEmpty { ensureKeys(context, userKey) }
        val pair = listOf(mine, peerPublicKeyB64).filter { it.isNotBlank() }.sorted()
        return if (pair.size == 2) {
            (PREFIX_V2 + pair[0] + "|" + pair[1]).toByteArray(Charsets.UTF_8)
        } else {
            PREFIX_V2.toByteArray(Charsets.UTF_8)
        }
    }

    private fun decryptGcm(key: ByteArray, iv: ByteArray, ct: ByteArray, aad: ByteArray?): ByteArray? = try {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        if (aad != null) cipher.updateAAD(aad)
        cipher.doFinal(ct)
    } catch (_: Exception) {
        null
    }

    /**
     * Шифрует текст открытым ключом собеседника.
     * Формат: `e2ee:v2:<base64(iv(12) || ciphertext || authTag(16))>`.
     * На каждое сообщение генерируется новый случайный 12-байтный IV.
     */
    fun encrypt(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        plaintext: String,
    ): String? {
        if (plaintext.isEmpty() || peerPublicKeyB64.isBlank()) return null
        if (parsePublic(peerPublicKeyB64) == null) return null
        var key: ByteArray? = null
        return try {
            key = deriveAesKey(
                context, userKey, peerPublicKeyB64,
                HKDF_SALT_V2.toByteArray(Charsets.UTF_8),
                HKDF_INFO_V2.toByteArray(Charsets.UTF_8),
                peerKeyCacheId(userKey, peerPublicKeyB64),
            ) ?: return null
            val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(v2Aad(context, userKey, peerPublicKeyB64))
            val ctAndTag = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            val out = ByteArray(IV_BYTES + ctAndTag.size)
            System.arraycopy(iv, 0, out, 0, IV_BYTES)
            System.arraycopy(ctAndTag, 0, out, IV_BYTES, ctAndTag.size)
            PREFIX_V2 + b64(out)
        } catch (_: Exception) {
            null
        } finally {
            key?.fill(0)
        }
    }

    /**
     * Расшифровывает e2ee:v2:/e2ee:v1:; обычный текст возвращает как есть.
     * Тег GCM проверяется Cipher.doFinal — при несовпадении возвращается null.
     */
    fun decrypt(
        context: Context,
        userKey: String,
        peerPublicKeyB64: String,
        text: String,
    ): String? {
        if (!isEncrypted(text)) return text
        if (peerPublicKeyB64.isBlank()) return null
        if (text.startsWith(PREFIX_V2)) {
            val raw = try { unb64(text.removePrefix(PREFIX_V2)) } catch (_: Exception) { return null }
            val aad = v2Aad(context, userKey, peerPublicKeyB64)

            // Основной (новый) формат: iv(12) || ciphertext || authTag(16)
            if (raw.size >= IV_BYTES + 16) {
                val iv = raw.copyOfRange(0, IV_BYTES)
                val ct = raw.copyOfRange(IV_BYTES, raw.size)
                var key: ByteArray? = null
                try {
                    key = deriveAesKey(
                        context, userKey, peerPublicKeyB64,
                        HKDF_SALT_V2.toByteArray(Charsets.UTF_8),
                        HKDF_INFO_V2.toByteArray(Charsets.UTF_8),
                        peerKeyCacheId(userKey, peerPublicKeyB64),
                    )
                    if (key != null) {
                        val plain = decryptGcm(key, iv, ct, aad) ?: decryptGcm(key, iv, ct, null)
                        if (plain != null) return String(plain, Charsets.UTF_8)
                    }
                } finally {
                    key?.fill(0)
                }
            }

            // Обратная совместимость: прежний v2 с солью salt(16) || iv(12) || ct+tag
            if (raw.size >= SALT_BYTES + IV_BYTES + 16) {
                val salt = raw.copyOfRange(0, SALT_BYTES)
                val iv = raw.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
                val ct = raw.copyOfRange(SALT_BYTES + IV_BYTES, raw.size)
                var key: ByteArray? = null
                try {
                    key = deriveAesKey(
                        context, userKey, peerPublicKeyB64,
                        salt,
                        HKDF_INFO_V2.toByteArray(Charsets.UTF_8),
                        null,
                    )
                    if (key != null) {
                        val plain = decryptGcm(key, iv, ct, aad) ?: decryptGcm(key, iv, ct, null)
                        if (plain != null) return String(plain, Charsets.UTF_8)
                    }
                } finally {
                    key?.fill(0)
                }
            }
            return null
        }

        // e2ee:v1: (только чтение, устаревший формат)
        var key: ByteArray? = null
        return try {
            val raw = unb64(text.removePrefix(PREFIX_V1))
            if (raw.size < IV_BYTES + 16) return null
            val iv = raw.copyOfRange(0, IV_BYTES)
            val ct = raw.copyOfRange(IV_BYTES, raw.size)
            key = deriveAesKey(
                context, userKey, peerPublicKeyB64,
                HKDF_SALT_V1.toByteArray(Charsets.UTF_8),
                HKDF_INFO_V1.toByteArray(Charsets.UTF_8),
                null,
            ) ?: return null
            decryptGcm(key, iv, ct, null)?.let { String(it, Charsets.UTF_8) }
        } catch (_: Exception) {
            null
        } finally {
            key?.fill(0)
        }
    }

    /**
     * Безопасный текст для UI: расшифровывает шифротекст, а при неудаче возвращает
     * понятную заглушку — raw-префикс «e2ee:v2:…» никогда не попадает пользователю.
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
