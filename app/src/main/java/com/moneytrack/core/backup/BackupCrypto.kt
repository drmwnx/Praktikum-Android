package com.moneytrack.core.backup

import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupException(message: String) : Exception(message)

/** Format file: "MTBK1" + salt(16) + iv(12) + AES-256-GCM(isi). Kunci diturunkan dari password. */
object BackupCrypto {
    private val MAGIC = "MTBK1".toByteArray()
    private const val SALT = 16
    private const val IV = 12

    fun encrypt(plain: ByteArray, password: String): ByteArray {
        val random = SecureRandom()
        val salt = ByteArray(SALT).also(random::nextBytes)
        val iv = ByteArray(IV).also(random::nextBytes)
        return MAGIC + salt + iv + cipher(Cipher.ENCRYPT_MODE, password, salt, iv).doFinal(plain)
    }

    fun decrypt(data: ByteArray, password: String): ByteArray {
        val header = MAGIC.size + SALT + IV
        if (data.size <= header || !data.copyOfRange(0, MAGIC.size).contentEquals(MAGIC)) {
            throw BackupException("File ini bukan backup MoneyTrack")
        }
        val salt = data.copyOfRange(MAGIC.size, MAGIC.size + SALT)
        val iv = data.copyOfRange(MAGIC.size + SALT, header)
        return try {
            cipher(Cipher.DECRYPT_MODE, password, salt, iv).doFinal(data, header, data.size - header)
        } catch (e: AEADBadTagException) {
            throw BackupException("Password salah atau file rusak")
        }
    }

    private fun cipher(mode: Int, password: String, salt: ByteArray, iv: ByteArray): Cipher {
        // PBKDF2WithHmacSHA1 tersedia sejak minSdk 24.
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1")
            .generateSecret(PBEKeySpec(password.toCharArray(), salt, 120_000, 256)).encoded
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
        }
    }
}
