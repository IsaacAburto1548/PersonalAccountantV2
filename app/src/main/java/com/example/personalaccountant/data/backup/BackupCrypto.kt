package com.example.personalaccountant.data.backup

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import org.json.JSONObject

object BackupCrypto {
    private const val FORMAT = "FINANCIFY_ENCRYPTED_BACKUP"
    private const val VERSION = 1
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12

    fun isEncrypted(raw: String): Boolean {
        return runCatching {
            JSONObject(raw).optString("format") == FORMAT
        }.getOrDefault(false)
    }

    fun encrypt(plainText: String, password: String): String {
        require(password.isNotBlank()) { "La contraseña no puede estar vacía." }
        val salt = SecureRandom().generateBytes(SALT_BYTES)
        val iv = SecureRandom().generateBytes(IV_BYTES)
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val cipherText = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))

        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("algorithm", "AES-256-GCM")
            .put("kdf", "PBKDF2WithHmacSHA256")
            .put("iterations", ITERATIONS)
            .put("salt", salt.base64())
            .put("iv", iv.base64())
            .put("cipherText", cipherText.base64())
            .toString(2)
    }

    fun decrypt(encryptedJson: String, password: String): String {
        require(password.isNotBlank()) { "La contraseña no puede estar vacía." }
        val root = JSONObject(encryptedJson)
        require(root.optString("format") == FORMAT) { "El archivo no es un respaldo cifrado de Financify." }
        require(root.optInt("version") == VERSION) { "Versión de respaldo cifrado no soportada." }

        val salt = root.getString("salt").fromBase64()
        val iv = root.getString("iv").fromBase64()
        val cipherText = root.getString("cipherText").fromBase64()
        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_BITS)
        val secret = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec)
        return SecretKeySpec(secret.encoded, "AES")
    }

    private fun SecureRandom.generateBytes(size: Int): ByteArray {
        return ByteArray(size).also(::nextBytes)
    }

    private fun ByteArray.base64(): String = Base64.encodeToString(this, Base64.NO_WRAP)

    private fun String.fromBase64(): ByteArray = Base64.decode(this, Base64.NO_WRAP)
}
