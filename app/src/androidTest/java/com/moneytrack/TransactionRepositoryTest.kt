package com.moneytrack

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.features.accounts.data.AccountRepository
import com.moneytrack.features.categories.data.CategoryRepository
import com.moneytrack.features.categories.domain.CategoryKind
import com.moneytrack.features.transactions.data.TransactionException
import com.moneytrack.features.transactions.data.TransactionRepository
import com.moneytrack.features.transactions.domain.TransactionType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Uji repository Pertemuan 4 (butuh emulator / HP). */
@RunWith(AndroidJUnit4::class)
class TransactionRepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: TransactionRepository
    private lateinit var a: String
    private lateinit var b: String
    private lateinit var food: String

    @Before
    fun setUp() = runBlocking {
        db = AppDatabase.forTesting(ApplicationProvider.getApplicationContext())
        repo = TransactionRepository(db)
        val accounts = AccountRepository(db)
        a = accounts.create("ws", "A", "bank", 100_000)
        b = accounts.create("ws", "B", "cash", 0)
        food = CategoryRepository(db).create("ws", "Makan", CategoryKind.EXPENSE, null, null)
    }

    @After
    fun tearDown() = db.close()

    private fun expense(amount: Long) = runBlocking {
        repo.create("ws", a, TransactionType.EXPENSE, amount, 1_000, categoryId = food)
    }

    private fun refund(of: String, amount: Long) = runBlocking {
        repo.create("ws", a, TransactionType.REFUND, amount, 2_000, linkedTransactionId = of)
    }

    @Test
    fun refundParsialDanBatasnya() = runBlocking {
        val id = expense(100_000)
        refund(id, 30_000)
        refund(id, 50_000)
        assertThrows(TransactionException::class.java) { refund(id, 30_000) }
        assertEquals(80_000L, repo.sumRefundsFor(id))
    }

    @Test
    fun pulihkanRefundTidakBolehMelewatiBatas() = runBlocking {
        val id = expense(100_000)
        val first = refund(id, 80_000)
        repo.softDelete(first)
        refund(id, 80_000)
        assertThrows(TransactionException::class.java) { runBlocking { repo.restore(first) } }
        Unit
    }

    @Test
    fun transferSatuBaris() = runBlocking {
        repo.create("ws", a, TransactionType.TRANSFER, 40_000, 1_000, destinationAccountId = b)
        val rows = repo.watchByWorkspace("ws").first()
        assertEquals(1, rows.size)
        assertEquals(b, rows[0].destinationAccountId)
    }

    @Test
    fun softDeleteHilangDariDaftar() = runBlocking {
        val id = expense(10_000)
        repo.softDelete(id)
        assertTrue(repo.watchByWorkspace("ws").first().isEmpty())
    }

    @Test
    fun akunTidakDikenalDitolak() {
        assertThrows(TransactionException::class.java) {
            runBlocking { repo.create("ws", "tidak-ada", TransactionType.ADJUSTMENT, 1, 1_000) }
        }
    }
}
