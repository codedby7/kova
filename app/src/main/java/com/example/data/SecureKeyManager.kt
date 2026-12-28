package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Holds the SQLCipher database passphrase wrapped by an Android-Keystore key.
 *
 * The passphrase itself is random, generated on first run, never hardcoded,
 * never logged, and only exists in memory while a database is being opened.
 * If the wrapped key file or the Keystore key is lost, the encrypted local
 * store is unrecoverable by design.
 */
object SecureKeyManager {
    private const val KEY_ALIAS = "kova_db_master_v1"
    private const val WRAPPED_FILE = "secure_store_key.bin"
    private const val PASSPHRASE_BYTES = 32
    private const val GCM_TAG_BITS = 128

    @Synchronized
    fun getOrCreatePassphrase(context: Context): ByteArray {
        val file = File(context.filesDir, WRAPPED_FILE)
        if (file.isFile && file.length() > 0) {
            runCatching {
                val raw = Base64.decode(file.readText().trim(), Base64.NO_WRAP)
                return unwrap(raw)
            }
        }
        val passphrase = ByteArray(PASSPHRASE_BYTES).also { SecureRandom().nextBytes(it) }
        val wrapped = wrap(passphrase)
        val tmp = File(context.filesDir, "$WRAPPED_FILE.tmp")
        tmp.writeText(Base64.encodeToString(wrapped, Base64.NO_WRAP))
        check(tmp.renameTo(file) || file.delete().also { tmp.renameTo(file) }) { "Failed to persist wrapped key" }
        return passphrase
    }

    private fun keystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    private fun wrap(passphrase: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, keystoreKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(passphrase)
        return byteArrayOf(iv.size.toByte()) + iv + ciphertext
    }

    private fun unwrap(raw: ByteArray): ByteArray {
        require(raw.isNotEmpty()) { "Empty wrapped key" }
        val ivLength = raw[0].toInt() and 0xFF
        require(raw.size > 1 + ivLength) { "Truncated wrapped key" }
        val iv = raw.copyOfRange(1, 1 + ivLength)
        val ciphertext = raw.copyOfRange(1 + ivLength, raw.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, keystoreKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        return cipher.doFinal(ciphertext)
    }
}
