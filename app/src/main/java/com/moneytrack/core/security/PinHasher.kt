@file:OptIn(ExperimentalEncodingApi::class)

package com.moneytrack.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

/**
 * Hashing PIN: SHA-256("salt:pin") dengan salt acak per profil.
 *
 * Salt membuat dua user dengan PIN sama tetap punya hash berbeda.
 * Untuk produksi, gunakan KDF lambat (PBKDF2/bcrypt/argon2) karena PIN 6 digit
 * mudah dicoba satu per satu bila database bocor.
 */
object PinHasher {
    private const val SALT_LENGTH = 16

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(bytes)
        return Base64.encode(bytes)
    }

    fun hash(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest("$salt:$pin".toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

    /** Perbandingan constant-time: tidak berhenti di karakter pertama yang beda. */
    fun verify(pin: String, salt: String, expectedHash: String): Boolean {
        val actual = hash(pin, salt)
        if (actual.length != expectedHash.length) return false
        var result = 0
        for (i in actual.indices) {
            result = result or (actual[i].code xor expectedHash[i].code)
        }
        return result == 0
    }

    fun isValidPin(pin: String): Boolean = pin.length == 6 && pin.all { it in '0'..'9' }
}
