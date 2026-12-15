package com.moneytrack.core.database.tables

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Kategori transaksi.
 * Blueprint §9: id, workspace_id, name, type, icon, color, is_system.
 *
 * - type: "income" | "expense"
 * - icon: NAMA ikon (dipetakan lewat `CategoryIcons.fromName`), bukan kode ikonnya
 * - color: ARGB sebagai Int (hasil `Color.toArgb()`)
 * - isSystem: true → tidak boleh diubah/dihapus (Makan & Minum, Gaji, dll.)
 * - sortOrder (v4, Tugas 2): urutan tampil yang diatur user lewat drag & drop;
 *   nilai sama → diurutkan alfabetis.
 */
@Entity(tableName = "categories", indices = [Index("workspace_id")])
data class Category(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    val name: String,
    val type: String,
    val icon: String? = null,
    val color: Int? = null,
    @ColumnInfo(name = "is_system") val isSystem: Boolean = false,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "sort_order", defaultValue = "0") val sortOrder: Int = 0
)

@Dao
interface CategoryDao {
    @Insert suspend fun insert(category: Category)
    @Insert suspend fun insertAll(categories: List<Category>)

    @Query("SELECT * FROM categories WHERE workspace_id = :workspaceId ORDER BY sort_order, name COLLATE NOCASE")
    fun watchByWorkspace(workspaceId: String): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE workspace_id = :workspaceId AND type = :type ORDER BY sort_order, name COLLATE NOCASE")
    fun watchByType(workspaceId: String, type: String): Flow<List<Category>>

    @Query("SELECT * FROM categories WHERE workspace_id = :workspaceId ORDER BY sort_order, name COLLATE NOCASE")
    suspend fun getByWorkspace(workspaceId: String): List<Category>

    @Query("SELECT * FROM categories WHERE id = :id")
    suspend fun findById(id: String): Category?

    @Query("SELECT COUNT(*) FROM categories WHERE workspace_id = :workspaceId")
    suspend fun countByWorkspace(workspaceId: String): Int

    @Query("UPDATE categories SET name = :name, icon = :icon, color = :color WHERE id = :id")
    suspend fun update(id: String, name: String, icon: String?, color: Int?)

    @Query("UPDATE categories SET sort_order = :sortOrder WHERE id = :id")
    suspend fun setSortOrder(id: String, sortOrder: Int)

    /** Urutan terbesar di satu jenis — kategori baru ditaruh setelahnya. */
    @Query("SELECT MAX(sort_order) FROM categories WHERE workspace_id = :workspaceId AND type = :type")
    suspend fun maxSortOrder(workspaceId: String, type: String): Int?

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: String)
}
