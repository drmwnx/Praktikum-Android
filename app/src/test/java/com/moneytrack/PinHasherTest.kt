package com.moneytrack

import com.moneytrack.core.security.PinHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinHasherTest {
    @Test
    fun hashDeterministikDenganSaltSama() {
        assertEquals(PinHasher.hash("123456", "abc123"), PinHasher.hash("123456", "abc123"))
    }

    @Test
    fun saltBerbedaHashBerbeda() {
        assertNotEquals(PinHasher.hash("123456", "saltA"), PinHasher.hash("123456", "saltB"))
    }

    @Test
    fun verifyBenarUntukPinCocok() {
        val salt = PinHasher.generateSalt()
        assertTrue(PinHasher.verify("123456", salt, PinHasher.hash("123456", salt)))
    }

    @Test
    fun verifySalahUntukPinBeda() {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hash("123456", salt)
        assertFalse(PinHasher.verify("654321", salt, hash))
        assertFalse(PinHasher.verify("123457", salt, hash))
        assertFalse(PinHasher.verify("", salt, hash))
        assertFalse(PinHasher.verify("1234567890", salt, hash))
    }
}
