package com.moneytrack.domain

import com.moneytrack.core.database.defaultCategories
import org.junit.Assert.assertEquals
import org.junit.Test

class SeedTest {
    @Test
    fun kategoriBawaanTotal13() {
        assertEquals(13, defaultCategories.size)
    }

    @Test
    fun delapanPengeluaranDanLimaPemasukan() {
        assertEquals(8, defaultCategories.count { it.type == "expense" })
        assertEquals(5, defaultCategories.count { it.type == "income" })
    }

    @Test
    fun namaUnikDalamSatuTipe() {
        // "Lain-lain" boleh muncul di expense & income, tapi tidak dobel dalam satu tipe
        val perTipe = defaultCategories.groupBy { it.type }
        perTipe.values.forEach { list -> assertEquals(list.size, list.map { it.name }.toSet().size) }
    }
}
