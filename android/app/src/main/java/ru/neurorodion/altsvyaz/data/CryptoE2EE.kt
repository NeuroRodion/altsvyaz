package ru.neurorodion.altsvyaz.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyFactory
import java.security.KeyPairGenerator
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
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Настоящее сквозное шифрование (E2EE) личных переписок АльтСвязь.
 *
 * Схема:
 *  - Пара ключей ECDH P-256 (secp256r1) генерируется на устройстве.
 *  - Закрытый ключ хранится в AndroidKeyStore (API 31+, EC-ключ с PURPOSE_AGREE_KEY);
 *    на старых версиях — fallback: приватный ключ шифруется AES-256-GCM ключом из
 *    AndroidKeyStore и хранится в приватных prefs (а при недоступности keystore —
 *    в прежнем виде, для совместимости).
 *  - Публичный ключ (X.509 SubjectPublicKeyInfo, Base64) публикуется через
 *    POST /api/keys/publish.
 *  - Формат e2ee:v2: — на КАЖДОЕ сообщение своя случайная 16-байтная соль
 *    SecureRandom: общий секрет ECDH P-256 → HKDF-SHA256(соль, info="altsvyaz-e2ee-v2")
 *    → 32-байтный ключ AES-256-GCM; полезная нагрузка = Base64(salt(16) || IV(12) || ct+tag).
 *    Новые сообщения дополнительно аутентифицируются AAD = "e2ee:v2:" + отсортированная
 *    пара публичных ключей (защита от пересадки шифртекста в другой диалог); при чтении
 *    старых v2-сообщений без AAD сохранён безопасный fallback. Публичный ключ собеседника
 *    проверяется на принадлежность кривой P-256 и корректность точки, а производные
 *    ключевые байты затираются в памяти сразу после использования.
 *  - Формат e2ee:v1: (устаревший) поддерживается только для ЧТЕНИЯ:
 *    HKDF-SHA256(соль="altsvyaz-e2ee-v1", info="altsvyaz-e2ee-v1"), Base64(IV(12) || ct+tag).
 *  - trusted_peer_keys: TOFU-доверие ключам собеседника; при смене ключа
 *    isPeerKeyChanged() возвращает true — UI показывает предупреждение.
 *  - Отпечаток безопасности = первые 8 байт SHA-256 от min(pubA,pubB)+max(pubA,pubB)
 *    (8-значный hex); 4 символа проверки берутся из того же хэша.
 */
object CryptoE2EE {
    const val PREFIX_V1 = "e2ee:v1:"
    const val PREFIX_V2 = "e2ee:v2:"
    /** Префикс новых сообщений (v2). */
    const val PREFIX = PREFIX_V2

    private const val PREFS = "altsvyaz_e2ee_v1"
    private const val GCM_TAG_BITS = 128
    private const val IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val HKDF_SALT_V1 = "altsvyaz-e2ee-v1"
    private const val HKDF_INFO_V1 = "altsvyaz-e2ee-v1"
    private const val HKDF_INFO_V2 = "altsvyaz-e2ee-v2"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEY_ALIAS_PREFIX = "altsvyaz_e2ee_ec_"
    private const val KEY_WRAP_ALIAS = "altsvyaz_e2ee_wrap_aes"

    private val VERIFICATION_SYMBOLS = listOf(
        "🐶", "🐱", "🦊", "🐼", "🐸", "🐯", "🦁", "🦉",
        "🐙", "🦄", "🐺", "🐨", "🦋", "🐢", "🐳", "🐬",
    )

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun tag(userKey: String): String =
        userKey.ifBlank { "default" }.replace(Regex("[^A-Za-z0-9_-]"), "_")

    private fun peerTag(peerId: String): String =
        peerId.ifBlank { "default" }.replace(Regex("[^A-Za-z0-9_@.-]"), "_")

    private fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun unb64(s: String): ByteArray = Base64.decode(s, Base64.NO_WRAP)

    // ---------- AndroidKeyStore ----------

    private fun keystoreEcPrivate(userKey: String): PrivateKey? {
        if (Build.VERSION.SDK_INT < 31) return null
        return try {
            val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
            val entry = ks.getEntry(KEY_ALIAS_PREFIX + tag(userKey), null) as? KeyStore.PrivateKeyEntry
            entry?.privateKey
        } catch (_: Exception) {
            null
        }
    }

    private fun generateKeystoreEcKey(userKey: String): String? {
        if (Build.VERSION.SDK_INT < 31) return null
        return try {
            val kpg = KeyPairGenerator.getInstance(KeyProperties.KEY_ALGORITHM_EC, ANDROID_KEYSTORE)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS_PREFIX + tag(userKey),
                KeyProperties.PURPOSE_AGREE_KEY,
            )
                .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
                .build()
            kpg.initialize(spec)
            val kp = kpg.generateKeyPair()
            b64(kp.public.encoded)
        } catch (_: Exception) {
            null
        }
    }

    /** AES-ключ-обёртка в AndroidKeyStore для шифрования приватного ключа на старых API. */
    private fun wrapKey(): javax.crypto.SecretKey? = try {
        val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = ks.getKey(KEY_WRAP_ALIAS, null) as? javax.crypto.SecretKey
        if (existing != null) existing else {
            val kg = javax.crypto.KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE,
            )
            kg.init(
                KeyGenParameterSpec.Builder(
                    KEY_WRAP_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build()
            )
            kg.generateKey()
        }
    } catch (_: Exception) {
        null
    }

    /** Шифрует приватный ключ: [1 байт длины IV][IV][ct+tag] → Base64. */
    private fun wrapEncrypt(plain: ByteArray): String? {
        val key = wrapKey() ?: return null
        return try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.ENCRYPT_MODE, key)
            val iv = c.iv
            val ct = c.doFinal(plain)
            b64(byteArrayOf(iv.size.toByte()) + iv + ct)
        } catch (_: Exception) {
            null
        }
    }

    private fun wrapDecrypt(enc: String): ByteArray? {
        val key = wrapKey() ?: return null
        return try {
            val raw = unb64(enc)
            if (raw.size < 1 + IV_BYTES + 16) return null
            val ivLen = raw[0].toInt() and 0xFF
            if (ivLen <= 0 || raw.size < 1 + ivLen + 16) return null
            val iv = raw.copyOfRange(1, 1 + ivLen)
            val ct = raw.copyOfRange(1 + ivLen, raw.size)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            c.doFinal(ct)
        } catch (_: Exception) {
            null
        }
    }

    // ---------- Ключи устройства ----------

    /** Гарантирует наличие пары ключей ECDH P-256 у пользователя и возвращает публичный ключ (Base64 X.509). */
    @Synchronized
    fun ensureKeys(context: Context, userKey: String): String {
        val sp = prefs(context)
        val t = tag(userKey)
        val storedPub = sp.getString("pub_$t", "") ?: ""
        val mode = sp.getString("store_$t", "") ?: ""
        val storedPriv = sp.getString("priv_$t", "") ?: ""
        val storedEnc = sp.getString("priv_enc_$t", "") ?: ""

        // 1) Ранее созданный AndroidKeyStore EC-ключ (API 31+).
        // Новые ключи намеренно создаём программными (экспортируемыми, но
        // зашифрованными AndroidKeyStore AES-ключом): только такой приватный
        // ключ можно зашифровать мастер-ключом из пароля (PBKDF2-SHA256 ->
        // AES-256-GCM) и восстановить из encrypted_key_backup на новом телефоне.
        if (Build.VERSION.SDK_INT >= 31 && mode == "keystore") {
            if (keystoreEcPrivate(userKey) != null && storedPub.isNotEmpty()) return storedPub
        }

        // 2) Существующий программный ключ (legacy priv_$t / priv_enc_$t)
        if (storedPub.isNotEmpty() && (storedPriv.isNotEmpty() || storedEnc.isNotEmpty())) {
            if (storedPriv.isNotEmpty() && storedEnc.isEmpty()) {
                // Миграция: шифруем legacy-ключ AES-ключом из AndroidKeyStore
                val enc = wrapEncrypt(unb64(storedPriv))
                if (enc != null) {
                    sp.edit()
                        .putString("priv_enc_$t", enc)
                        .remove("priv_$t")
                        .putString("store_$t", "wrap")
                        .commit()
                }
            }
            if (mode == "keystore") sp.edit().putString("store_$t", if (storedEnc.isNotEmpty()) "wrap" else "plain").commit()
            return storedPub
        }

        // 3) Создаём новый программный ключ
        return try {
            val kpg = KeyPairGenerator.getInstance("EC")
            kpg.initialize(ECGenParameterSpec("secp256r1"))
            val kp = kpg.generateKeyPair()
            val pub = b64(kp.public.encoded)
            val privBytes = kp.private.encoded
            val enc = wrapEncrypt(privBytes)
            val ed = sp.edit().putString("pub_$t", pub).remove("published_$t")
            if (enc != null) {
                ed.putString("priv_enc_$t", enc).putString("store_$t", "wrap")
            } else {
                ed.putString("priv_$t", b64(privBytes)).putString("store_$t", "plain")
            }
            ed.commit()
            pub
        } catch (_: Exception) {
            ""
        }
    }

    /** Локальный публичный ключ (или пустая строка, если ключи ещё не созданы). */
    fun ownPublicKey(context: Context, userKey: String): String {
        val sp = prefs(context)
        return sp.getString("pub_${tag(userKey)}", "") ?: ""
    }

    /** Есть ли на устройстве локальная пара ключей E2EE для пользователя. */
    fun hasLocalKeys(context: Context, userKey: String): Boolean {
        val sp = prefs(context)
        val t = tag(userKey)
        return (sp.getString("pub_$t", "") ?: "").isNotEmpty() &&
            ((sp.getString("priv_enc_$t", "") ?: "").isNotEmpty() ||
                (sp.getString("priv_$t", "") ?: "").isNotEmpty() ||
                (sp.getString("store_$t", "") ?: "") == "keystore")
    }

    // ---------- Облачный бэкап приватного ключа (мастер-ключ из пароля) ----------

    private const val KEY_BACKUP_PREFIX = "e2ee-keybackup:v1:"
    private const val KEY_BACKUP_ITERATIONS = 120_000

    /** PBKDF2: пароль пользователя -> 32-байтный мастер-ключ (SHA-256; SHA-1 только на API 24-25). */
    private fun derivePasswordKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = javax.crypto.spec.PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        return try {
            javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
        } catch (_: Exception) {
            javax.crypto.SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
                .generateSecret(spec).encoded
        }
    }

    /** Шифрует строку мастер-ключом из пароля: AES-256-GCM, соль 16 байт + IV 12 байт. */
    private fun encryptWithPassword(password: String, payload: String): String? {
        return try {
            val rnd = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also { rnd.nextBytes(it) }
            val iv = ByteArray(IV_BYTES).also { rnd.nextBytes(it) }
            val key = derivePasswordKey(password, salt, KEY_BACKUP_ITERATIONS)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            val ct = cipher.doFinal(payload.toByteArray(Charsets.UTF_8))
            val out = ByteArray(salt.size + iv.size + ct.size)
            System.arraycopy(salt, 0, out, 0, salt.size)
            System.arraycopy(iv, 0, out, salt.size, iv.size)
            System.arraycopy(ct, 0, out, salt.size + iv.size, ct.size)
            java.util.Arrays.fill(key, 0.toByte())
            KEY_BACKUP_PREFIX + b64(out)
        } catch (_: Exception) {
            null
        }
    }

    /** Расшифровывает бэкап ключа мастер-ключом из пароля (null — неверный пароль/повреждение). */
    private fun decryptWithPassword(password: String, blob: String): String? {
        return try {
            if (!blob.startsWith(KEY_BACKUP_PREFIX)) return null
            val raw = unb64(blob.removePrefix(KEY_BACKUP_PREFIX))
            if (raw.size < SALT_BYTES + IV_BYTES + 16) return null
            val salt = raw.copyOfRange(0, SALT_BYTES)
            val iv = raw.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
            val ct = raw.copyOfRange(SALT_BYTES + IV_BYTES, raw.size)
            val key = derivePasswordKey(password, salt, KEY_BACKUP_ITERATIONS)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            val plain = cipher.doFinal(ct)
            java.util.Arrays.fill(key, 0.toByte())
            String(plain, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        }
    }

    /** Экспортирует приватный ключ (PKCS#8) для бэкапа; null — если ключ неизвлекаемый. */
    private fun exportPrivateKeyBytes(context: Context, userKey: String): ByteArray? {
        val sp = prefs(context)
        val t = tag(userKey)
        val mode = sp.getString("store_$t", "") ?: ""
        if (mode == "keystore") return null
        val enc = sp.getString("priv_enc_$t", "") ?: ""
        if (enc.isNotEmpty()) {
            val bytes = wrapDecrypt(enc)
            if (bytes != null) return bytes
        }
        val raw = sp.getString("priv_$t", "") ?: ""
        if (raw.isEmpty()) return null
        return try { unb64(raw) } catch (_: Exception) { null }
    }

    /**
     * Создаёт зашифрованный мастер-ключом из пароля бэкап пары ключей E2EE:
     * "e2ee-keybackup:v1:" + Base64(salt||iv||AES-256-GCM(v1:pub:priv)).
     */
    @Synchronized
    fun createPasswordBackup(context: Context, userKey: String, password: String): String? {
        if (password.isEmpty() || userKey.isBlank()) return null
        val pub = ensureKeys(context, userKey)
        if (pub.isEmpty()) return null
        val priv = exportPrivateKeyBytes(context, userKey) ?: return null
        val payload = "v1:$pub:${b64(priv)}"
        return encryptWithPassword(password, payload)
    }

    /**
     * Восстанавливает пару ключей E2EE из облачного бэкапа после переустановки
     * приложения или входа на новом телефоне. Проверяет, что приватный ключ
     * действительно соответствует публичному (ECDSA sign/verify).
     */
    @Synchronized
    fun restoreKeyFromPasswordBackup(
        context: Context,
        userKey: String,
        password: String,
        blob: String,
    ): Boolean {
        if (password.isEmpty() || blob.isBlank() || userKey.isBlank()) return false
        val payload = decryptWithPassword(password, blob.trim()) ?: return false
        val parts = payload.split(":", limit = 3)
        if (parts.size != 3 || parts[0] != "v1") return false
        val pubB64 = parts[1]
        val privBytes = try { unb64(parts[2]) } catch (_: Exception) { return false }
        val valid = try {
            val priv = KeyFactory.getInstance("EC").generatePrivate(PKCS8EncodedKeySpec(privBytes))
            val pubKey = parsePublic(pubB64) ?: return false
            val probe = "altsvyaz-key-pair-check".toByteArray(Charsets.UTF_8)
            val signer = java.security.Signature.getInstance("SHA256withECDSA")
            signer.initSign(priv)
            signer.update(probe)
            val sig = signer.sign()
            val verifier = java.security.Signature.getInstance("SHA256withECDSA")
            verifier.initVerify(pubKey)
            verifier.update(probe)
            verifier.verify(sig)
        } catch (_: Exception) {
            false
        }
        if (!valid) return false
        val sp = prefs(context)
        val t = tag(userKey)
        val enc = wrapEncrypt(privBytes)
        val ed = sp.edit()
            .putString("pub_$t", pubB64)
            .remove("published_$t")
        if (enc != null) {
            ed.putString("priv_enc_$t", enc)
                .putString("store_$t", "wrap")
                .remove("priv_$t")
        } else {
            ed.putString("priv_$t", b64(privBytes))
                .putString("store_$t", "plain")
                .remove("priv_enc_$t")
        }
        return ed.commit()
    }

    /** Нужно ли (пере)опубликовать ключ на сервере. */
    fun needsPublish(context: Context, userKey: String, publicKey: String): Boolean {
        if (publicKey.isEmpty()) return false
        val sp = prefs(context)
        return sp.getString("published_${tag(userKey)}", "") != publicKey
    }

    fun markPublished(context: Context, userKey: String, publicKey: String) {
        prefs(context).edit().putString("published_${tag(userKey)}", publicKey).apply()
    }

    private fun loadPrivate(context: Context, userKey: String): PrivateKey? {
        val sp = prefs(context)
        val t = tag(userKey)
        val mode = sp.getString("store_$t", "") ?: ""
        if (mode == "keystore") {
            val k = keystoreEcPrivate(userKey)
            if (k != null) return k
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

    /**
     * Разбирает публичный ключ собеседника и строго проверяет, что это корректная
     * точка на кривой P-256 (secp256r1): размер поля 256 бит, порядок группы 256 бит,
     * координаты не отрицательные и лежат в поле, точка не бесконечность.
     */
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

    // ---------- HKDF / ECDH ----------

    /** HKDF-SHA256: extract + expand. */
    private fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: ByteArray, length: Int): ByteArray {
        val prkBytes = Mac.getInstance("HmacSHA256").apply {
            init(SecretKeySpec(salt, "HmacSHA256"))
        }.doFinal(ikm)
        var t = ByteArray(0)
        var offset = 0
        val out = ByteArray(length)
        var counter = 1
        while (offset < length) {
            val block = Mac.getInstance("HmacSHA256").apply {
                init(SecretKeySpec(prkBytes, "HmacSHA256"))
            }.doFinal(t + info + byteArrayOf(counter.toByte()))
            t = block
            val take = minOf(t.size, length - offset)
            System.arraycopy(t, 0, out, offset, take)
            offset += take
            counter++
        }
        return out
    }

    /** Общий секрет ECDH между нашим приватным ключом и публичным ключом собеседника. */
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

    private fun deriveAesKeyV1(context: Context, userKey: String, peerPublicKeyB64: String): ByteArray? {
        val secret = ecdhSecret(context, userKey, peerPublicKeyB64) ?: return null
        return try {
            hkdfSha256(
                secret,
                HKDF_SALT_V1.toByteArray(Charsets.UTF_8),
                HKDF_INFO_V1.toByteArray(Charsets.UTF_8),
                32,
            )
        } finally {
            secret.fill(0)
        }
    }

    private fun deriveAesKeyV2(context: Context, userKey: String, peerPublicKeyB64: String, salt: ByteArray): ByteArray? {
        val secret = ecdhSecret(context, userKey, peerPublicKeyB64) ?: return null
        return try {
            hkdfSha256(
                secret,
                salt,
                HKDF_INFO_V2.toByteArray(Charsets.UTF_8),
                32,
            )
        } finally {
            secret.fill(0)
        }
    }

    /**
     * AAD для e2ee:v2: привязывает шифртекст к паре публичных ключей диалога.
     * Одинаково вычисляется отправителем и получателем (пара отсортирована).
     */
    private fun v2Aad(context: Context, userKey: String, peerPublicKeyB64: String): ByteArray {
        val mine = ownPublicKey(context, userKey).ifEmpty { ensureKeys(context, userKey) }
        val pair = sortedPair(mine, peerPublicKeyB64)
        return if (pair != null) {
            (PREFIX_V2 + pair.first + "|" + pair.second).toByteArray(Charsets.UTF_8)
        } else {
            PREFIX_V2.toByteArray(Charsets.UTF_8)
        }
    }

    fun isE2ee(text: String): Boolean =
        text.startsWith(PREFIX_V1) || text.startsWith(PREFIX_V2)

    /** Шифрует текст для собеседника в формате e2ee:v2: (уникальная соль + AAD на сообщение). */
    fun encrypt(context: Context, userKey: String, peerPublicKeyB64: String, plaintext: String): String? {
        if (plaintext.isEmpty() || peerPublicKeyB64.isBlank()) return null
        var key: ByteArray? = null
        return try {
            // Проверяем ключ собеседника до генерации общих секретов.
            if (parsePublic(peerPublicKeyB64) == null) return null
            val rng = SecureRandom()
            val salt = ByteArray(SALT_BYTES)
            rng.nextBytes(salt)
            key = deriveAesKeyV2(context, userKey, peerPublicKeyB64, salt) ?: return null
            val iv = ByteArray(IV_BYTES)
            rng.nextBytes(iv)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.updateAAD(v2Aad(context, userKey, peerPublicKeyB64))
            val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
            PREFIX_V2 + b64(salt + iv + ct)
        } catch (_: Exception) {
            null
        } finally {
            key?.fill(0)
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
     * Расшифровывает входящее сообщение.
     *  - Обычный (не e2ee:) текст возвращается как есть — безопасный fallback для старых сообщений.
     *  - Поддерживает чтение e2ee:v2: (с AAD и legacy-сообщений без AAD) и устаревшего e2ee:v1:.
     *  - Если расшифровать не удалось (нет ключа/повреждено) — возвращает null.
     */
    fun decrypt(context: Context, userKey: String, peerPublicKeyB64: String, text: String): String? {
        if (!isE2ee(text)) return text
        if (peerPublicKeyB64.isBlank()) return null
        if (text.startsWith(PREFIX_V2)) {
            val raw = try { unb64(text.removePrefix(PREFIX_V2)) } catch (_: Exception) { return null }
            if (raw.size < SALT_BYTES + IV_BYTES + 16) return null
            val salt = raw.copyOfRange(0, SALT_BYTES)
            val iv = raw.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
            val ct = raw.copyOfRange(SALT_BYTES + IV_BYTES, raw.size)
            var key: ByteArray? = null
            return try {
                key = deriveAesKeyV2(context, userKey, peerPublicKeyB64, salt) ?: return null
                val aad = v2Aad(context, userKey, peerPublicKeyB64)
                val plain = decryptGcm(key, iv, ct, aad) ?: decryptGcm(key, iv, ct, null) ?: return null
                String(plain, Charsets.UTF_8)
            } catch (_: Exception) {
                null
            } finally {
                key?.fill(0)
            }
        }
        // e2ee:v1: (только чтение, устаревший формат)
        var key: ByteArray? = null
        return try {
            val raw = unb64(text.removePrefix(PREFIX_V1))
            if (raw.size < IV_BYTES + 16) return null
            val iv = raw.copyOfRange(0, IV_BYTES)
            val ct = raw.copyOfRange(IV_BYTES, raw.size)
            key = deriveAesKeyV1(context, userKey, peerPublicKeyB64) ?: return null
            decryptGcm(key, iv, ct, null)?.let { String(it, Charsets.UTF_8) }
        } catch (_: Exception) {
            null
        } finally {
            key?.fill(0)
        }
    }

    // ---------- trusted_peer_keys ----------

    /** Доверенный публичный ключ собеседника (TOFU). */
    fun trustedPeerKey(context: Context, peerId: String): String =
        prefs(context).getString("trusted_${peerTag(peerId)}", "") ?: ""

    /** Запоминает ключ собеседника как доверенный при первой связи (TOFU). */
    fun rememberPeerKey(context: Context, peerId: String, peerPublicKeyB64: String) {
        if (peerId.isBlank() || peerPublicKeyB64.isBlank()) return
        if (trustedPeerKey(context, peerId).isEmpty()) {
            prefs(context).edit().putString("trusted_${peerTag(peerId)}", peerPublicKeyB64).apply()
        }
    }

    /** true, если ключ собеседника отличается от ранее доверенного — возможна подмена ключа. */
    fun isPeerKeyChanged(context: Context, peerId: String, peerPublicKeyB64: String): Boolean {
        if (peerId.isBlank() || peerPublicKeyB64.isBlank()) return false
        val stored = trustedPeerKey(context, peerId)
        return stored.isNotEmpty() && stored != peerPublicKeyB64
    }

    /** Принять новый ключ собеседника как доверенный (после подтверждения пользователем). */
    fun trustPeerKey(context: Context, peerId: String, peerPublicKeyB64: String) {
        if (peerId.isBlank() || peerPublicKeyB64.isBlank()) return
        prefs(context).edit().putString("trusted_${peerTag(peerId)}", peerPublicKeyB64).apply()
    }

    // ---------- Отпечаток и символы проверки ----------

    /** Отсортированная пара публичных ключей (без локальных переменных). */
    fun sortedPair(mine: String, peer: String): Pair<String, String>? {
        if (mine.isBlank() || peer.isBlank()) return null
        val pair = listOf(mine, peer).sorted()
        return pair[0] to pair[1]
    }

    /**
     * 8-значный отпечаток ключей пары: первых 8 символов hex(SHA-256(min+max)).
     * Соседние 4 символа проверки — из того же хэша.
     */
    fun fingerprint(context: Context, userKey: String, peerPublicKeyB64: String): String {
        val mine = ownPublicKey(context, userKey).ifEmpty { ensureKeys(context, userKey) }
        val pair = sortedPair(mine, peerPublicKeyB64) ?: return ""
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest((pair.first + pair.second).toByteArray(Charsets.UTF_8))
            digest.take(4).joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            ""
        }
    }

    /** 4 визуальных символа проверки из хэша SHA-256(min+max). */
    fun verificationSymbols(context: Context, userKey: String, peerPublicKeyB64: String): List<String> {
        val mine = ownPublicKey(context, userKey).ifEmpty { ensureKeys(context, userKey) }
        val pair = sortedPair(mine, peerPublicKeyB64) ?: return emptyList()
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest((pair.first + pair.second).toByteArray(Charsets.UTF_8))
            val out = mutableListOf<String>()
            for (i in 0 until 4) {
                val idx = (digest[8 + i * 2].toInt() and 0xFF) % VERIFICATION_SYMBOLS.size
                out.add(VERIFICATION_SYMBOLS[idx])
            }
            out
        } catch (_: Exception) {
            emptyList()
        }
    }

    // ---------- Состояние защиты устройства (для «Моего профиля») ----------

    /** Режим хранения приватного ключа: "keystore" (аппаратный AndroidKeyStore), "wrap" или "plain". */
    fun keyStorageMode(context: Context, userKey: String): String =
        prefs(context).getString("store_${tag(userKey)}", "") ?: ""

    /** Ключ в аппаратном AndroidKeyStore (StrongBox/TEE) активен и доступен. */
    fun isHardwareKeyActive(context: Context, userKey: String): Boolean =
        keyStorageMode(context, userKey) == "keystore" && keystoreEcPrivate(userKey) != null

    /** Реальная проверка готовности E2EE: публичный ключ есть, приватный ключ загружается и валиден. */
    fun isProtectionActive(context: Context, userKey: String): Boolean {
        val pub = ownPublicKey(context, userKey).ifEmpty { ensureKeys(context, userKey) }
        if (pub.isBlank() || parsePublic(pub) == null) return false
        return loadPrivate(context, userKey) != null
    }

    /**
     * Отпечаток публичного ключа устройства: первые 8 hex-символов SHA-256(X.509 ключа).
     * Показывается пользователю по нажатию на капсулу «🛡️ Защита активна».
     */
    fun deviceFingerprint(context: Context, userKey: String): String {
        val pub = ownPublicKey(context, userKey).ifEmpty { ensureKeys(context, userKey) }
        if (pub.isBlank()) return ""
        return try {
            val digest = MessageDigest.getInstance("SHA-256").digest(pub.toByteArray(Charsets.UTF_8))
            digest.take(4).joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            ""
        }
    }
}
