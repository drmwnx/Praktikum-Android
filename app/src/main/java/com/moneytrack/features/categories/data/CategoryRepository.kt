package com.moneytrack.features.categories.data

import androidx.room.withTransaction
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.ensureCategoriesSeeded
import com.moneytrack.core.database.tables.Category
import com.moneytrack.features.categories.domain.CategoryKind
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class CategoryException(message: String) : Exception(message)

/** Satu-satunya gerbang UI → tabel `categories`. */
class CategoryRepository(private val db: AppDatabase) {
    private val dao = db.categoryDao()

    /** Stream kategori per workspace; [type] null → semua jenis. */
    fun watchByWorkspace(workspaceId: String, type: String? = null): Flow<List<Category>> =
        if (type == null) dao.watchByWorkspace(workspaceId) else dao.watchByType(workspaceId, type)

    /**
     * Daftar kategori sebuah workspace.
     * Lazy seed: workspace lama (dibuat di Pertemuan 2) yang belum punya kategori
     * langsung diisi 13 kategori bawaan saat pertama kali diakses.
     */
    suspend fun forWorkspace(workspaceId: String, type: String? = null): List<Category> {
        ensureCategoriesSeeded(db, workspaceId)
        val all = dao.getByWorkspace(workspaceId)
        return if (type == null) all else all.filter { it.type == type }
    }

    suspend fun findById(id: String): Category? = dao.findById(id)

    /** Pastikan workspace (termasuk yang lama dari Pertemuan 2) sudah punya kategori bawaan. */
    suspend fun ensureSeeded(workspaceId: String) {
        ensureCategoriesSeeded(db, workspaceId)
    }

    suspend fun create(workspaceId: String, name: String, type: String, icon: String?, color: Int?): String {
        validateName(name)
        if (type !in CategoryKind.all) throw CategoryException("Jenis kategori tidak valid")
        val id = UUID.randomUUID().toString()
        dao.insert(
            Category(
                id = id,
                workspaceId = workspaceId,
                name = name.trim(),
                type = type,
                icon = icon,
                color = color,
                isSystem = false,
                createdAt = System.currentTimeMillis(),
                sortOrder = (dao.maxSortOrder(workspaceId, type) ?: -1) + 1 // taruh di paling bawah
            )
        )
        return id
    }

    suspend fun update(id: String, name: String, icon: String?, color: Int?) {
        val existing = dao.findById(id) ?: throw CategoryException("Kategori tidak ditemukan")
        if (existing.isSystem) throw CategoryException("Kategori sistem tidak bisa diubah")
        validateName(name)
        dao.update(id, name.trim(), icon, color)
    }

    suspend fun delete(id: String) {
        val existing = dao.findById(id) ?: return
        if (existing.isSystem) throw CategoryException("Kategori sistem tidak bisa dihapus")
        dao.deleteById(id)
    }

    /**
     * Simpan urutan baru hasil drag & drop: kategori ke-i mendapat `sort_order = i`.
     * Satu transaksi → urutan tidak pernah setengah tersimpan.
     */
    suspend fun reorder(orderedIds: List<String>) {
        db.withTransaction {
            orderedIds.forEachIndexed { index, id -> dao.setSortOrder(id, index) }
        }
    }

    private fun validateName(name: String) {
        if (name.isBlank()) throw CategoryException("Nama kategori tidak boleh kosong")
        if (name.trim().length > MAX_NAME) throw CategoryException("Nama kategori maksimal $MAX_NAME karakter")
    }

    companion object {
        const val MAX_NAME = 64
    }
}
