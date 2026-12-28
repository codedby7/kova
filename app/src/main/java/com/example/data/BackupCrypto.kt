package com.example.data

import android.util.Base64
import org.json.JSONObject
import org.libsodium.jni.Sodium
import java.util.Arrays

/**
 * Password-based encryption for backup files, powered by libsodium:
 * key derivation via Argon2id (`crypto_pwhash`) and authenticated
 * encryption via XSalsa20-Poly1305 (`crypto_secretbox_easy`).
 *
 * No custom cryptographic constructions are implemented here; this class
 * only marshals inputs/outputs for the audited libsodium primitives.
 * The password is never stored anywhere.
 */
object BackupCrypto {
    private const val FORMAT = "kova-backup"
    private const val VERSION = 1

    init {
        System.loadLibrary("sodiumjni")
        // libsodium's JNI binding also initializes on first use; calling
        // sodium_init explicitly surfaces native-load failures early.
        Sodium.sodium_init()
    }

    fun encrypt(plaintext: ByteArray, password: String): String {
        require(password.isNotEmpty()) { "Password must not be empty" }
        val salt = ByteArray(Sodium.crypto_pwhash_saltbytes()).also { Sodium.randombytes_buf(it, it.size) }
        val nonce = ByteArray(Sodium.crypto_secretbox_noncebytes()).also { Sodium.randombytes_buf(it, it.size) }
        val key = deriveKey(password, salt)
        try {
            val cipher = ByteArray(plaintext.size + Sodium.crypto_secretbox_macbytes())
            val result = Sodium.crypto_secretbox_easy(
                cipher,
                plaintext,
                plaintext.size,
                nonce,
                key,
            )
            check(result == 0) { "Encryption failed" }
            val envelope = JSONObject()
            envelope.put("format", FORMAT)
            envelope.put("version", VERSION)
            envelope.put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            envelope.put("nonce", Base64.encodeToString(nonce, Base64.NO_WRAP))
            envelope.put("ciphertext", Base64.encodeToString(cipher, Base64.NO_WRAP))
            return envelope.toString()
        } finally {
            Arrays.fill(key, 0)
        }
    }

    fun decrypt(envelopeJson: String, password: String): ByteArray {
        val envelope = JSONObject(envelopeJson)
        require(envelope.optString("format") == FORMAT) { "Not a Kova backup file" }
        require(envelope.optInt("version") == VERSION) { "Unsupported backup version" }
        val salt = Base64.decode(envelope.getString("salt"), Base64.NO_WRAP)
        val nonce = Base64.decode(envelope.getString("nonce"), Base64.NO_WRAP)
        val cipher = Base64.decode(envelope.getString("ciphertext"), Base64.NO_WRAP)
        val key = deriveKey(password, salt)
        try {
            val plain = ByteArray(cipher.size - Sodium.crypto_secretbox_macbytes())
            val result = Sodium.crypto_secretbox_open_easy(plain, cipher, cipher.size, nonce, key)
            check(result == 0) { "Wrong password or corrupted backup" }
            return plain
        } finally {
            Arrays.fill(key, 0)
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val passwordBytes = password.toByteArray(Charsets.UTF_8)
        try {
            val key = ByteArray(Sodium.crypto_secretbox_keybytes())
            val result = Sodium.crypto_pwhash(
                key,
                key.size,
                passwordBytes,
                passwordBytes.size,
                salt,
                Sodium.crypto_pwhash_opslimit_interactive(),
                Sodium.crypto_pwhash_memlimit_interactive(),
                Sodium.crypto_pwhash_alg_default(),
            )
            check(result == 0) { "Key derivation failed" }
            return key
        } finally {
            Arrays.fill(passwordBytes, 0)
        }
    }
}
