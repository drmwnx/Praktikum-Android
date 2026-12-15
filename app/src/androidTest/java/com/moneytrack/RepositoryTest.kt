package com.moneytrack

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.features.accounts.data.AccountException
import com.moneytrack.features.accounts.data.AccountRepository
import com.moneytrack.features.categories.data.CategoryException
import com.moneytrack.features.categories.data.CategoryRepository
import com.moneytrack.features.categories.domain.CategoryKind
import com.moneytrack.features.workspace.data.WorkspaceRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** Uji repository Pertemuan 3 dengan database in-memory (butuh emulator / HP). */
@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private lateinit var db: AppDatabase
    private lateinit var accounts: AccountRepository
    private lateinit var categories: CategoryRepository

    @Before
    fun setUp() {
        db = AppDatabase.forTesting(ApplicationProvider.getApplicationContext())
        accounts = AccountRepository(db)
        categories = CategoryRepository(db)
    }

    @After
    fun tearDown() = db.close()

    @Test
    fun akun_dibuatDanMuncul() = runBlocking {
        accounts.create("ws1", "  BCA  ", "bank", 5_000_000L)
        val list = accounts.watchActive("ws1").first()
        assertEquals(1, list.size)
        assertEquals("BCA", list[0].name) // di-trim
        assertEquals(5_000_000L, list[0].openingBalance)
    }

    @Test
    fun akun_validasiMenolakInputSalah() = runBlocking {
        listOf(
            { runBlocking { accounts.create("ws1", "  ", "cash", 0) } },
            { runBlocking { accounts.create("ws1", "A", "bukan-tipe", 0) } },
            { runBlocking { accounts.create("ws1", "A", "cash", -1) } },
            { runBlocking { accounts.create("ws1", "x".repeat(65), "cash", 0) } },
        ).forEach { block ->
            try {
                block()
                fail("Seharusnya melempar AccountException")
            } catch (_: AccountException) {
            }
        }
        assertEquals(0, accounts.watchActive("ws1").first().size)
    }

    @Test
    fun akun_updateDanArsipSoftDelete() = runBlocking {
        val id = accounts.create("ws1", "Dompet", "cash", 0)
        accounts.update(id, "Dompet Utama", "ewallet", 250_000L)
        val updated = accounts.findById(id)!!
        assertEquals("Dompet Utama", updated.name)
        assertEquals("ewallet", updated.type)

        accounts.archive(id)
        assertEquals(0, accounts.watchActive("ws1").first().size) // hilang dari daftar
        assertNotNull(accounts.findById(id)) // tapi barisnya tetap ada
        assertEquals(false, accounts.findById(id)!!.isActive)
    }

    @Test
    fun akun_terpisahPerWorkspace() = runBlocking {
        accounts.create("ws1", "A", "cash", 0)
        accounts.create("ws2", "B", "cash", 0)
        assertEquals(listOf("A"), accounts.watchActive("ws1").first().map { it.name })
    }

    @Test
    fun kategori_lazySeedUntukWorkspaceLama() = runBlocking {
        assertEquals(13, categories.forWorkspace("ws-lama").size)
        assertEquals(13, categories.forWorkspace("ws-lama").size) // tidak dobel
        assertEquals(8, categories.forWorkspace("ws-lama", CategoryKind.EXPENSE).size)
        assertEquals(5, categories.forWorkspace("ws-lama", CategoryKind.INCOME).size)
    }

    @Test
    fun kategori_sistemTidakBisaDiubahAtauDihapus() = runBlocking {
        val sistem = categories.forWorkspace("ws1").first()
        try {
            categories.update(sistem.id, "Ganti", null, null)
            fail("Kategori sistem tidak boleh diubah")
        } catch (_: CategoryException) {
        }
        try {
            categories.delete(sistem.id)
            fail("Kategori sistem tidak boleh dihapus")
        } catch (_: CategoryException) {
        }
        assertNotNull(categories.findById(sistem.id))
    }

    @Test
    fun kategori_customBisaDibuatDiubahDihapus() = runBlocking {
        val id = categories.create("ws1", "Kopi", CategoryKind.EXPENSE, "local_cafe", 0xFF78716C.toInt())
        categories.update(id, "Kopi & Teh", "local_cafe", null)
        assertEquals("Kopi & Teh", categories.findById(id)!!.name)
        categories.delete(id)
        assertNull(categories.findById(id))
    }

    @Test
    fun workspaceBaru_langsungPunya13Kategori() = runBlocking {
        val ws = WorkspaceRepository(db).createWorkspace("Rumah", "personal", "profil-1")
        val count = db.categoryDao().countByWorkspace(ws.id)
        assertEquals(13, count)
    }

    @Test
    fun kategori_reorderTersimpanDanKategoriBaruDiBawah() = runBlocking {
        val awal = categories.forWorkspace("ws1", CategoryKind.EXPENSE)
        val terbalik = awal.map { it.id }.reversed()
        categories.reorder(terbalik)
        assertEquals(terbalik, categories.watchByWorkspace("ws1", CategoryKind.EXPENSE).first().map { it.id })

        // kategori baru tidak loncat ke atas: ditaruh setelah urutan terakhir
        val baru = categories.create("ws1", "Kopi", CategoryKind.EXPENSE, "local_cafe", null)
        assertEquals(baru, categories.watchByWorkspace("ws1", CategoryKind.EXPENSE).first().last().id)

        // jenis lain tidak terpengaruh
        assertEquals(5, categories.watchByWorkspace("ws1", CategoryKind.INCOME).first().size)
    }
}
