package com.moneytrack

import com.moneytrack.core.backup.BackupCrypto
import com.moneytrack.core.backup.BackupException
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class BackupCryptoTest {
    private val data = "{\"saldo\":1000}".toByteArray()

    @Test
    fun bisaDibukaDenganPasswordYangSama() =
        assertArrayEquals(data, BackupCrypto.decrypt(BackupCrypto.encrypt(data, "rahasia1"), "rahasia1"))

    @Test
    fun passwordSalahDitolak() {
        val file = BackupCrypto.encrypt(data, "rahasia1")
        assertThrows(BackupException::class.java) { BackupCrypto.decrypt(file, "rahasia2") }
    }

    @Test
    fun fileLainDitolak() {
        assertThrows(BackupException::class.java) { BackupCrypto.decrypt(ByteArray(64), "rahasia1") }
    }
}
