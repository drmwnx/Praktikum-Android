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
 * Akun keuangan (tempat uang disimpan).
 * Blueprint §9: id, workspace_id, name, type, opening_balance, is_active.
 *
 * - type: "cash" | "bank" | "ewallet" | "card" | "other"
 * - openingBalance: saldo awal dalam rupiah utuh. Pakai [Long] (bukan Int)
 *   supaya aman untuk nominal di atas Rp 2,1 miliar.
 * - isActive: flag soft-delete — akun tidak dihapus, cukup dinonaktifkan,
 *   supaya histori transaksi (Pertemuan 4) tetap valid.
 * - name: 1–64 karakter (divalidasi di repository, Room tidak punya withLength).
 */
@Entity(tableName = "accounts", indices = [Index("workspace_id")])
data class Account(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    val name: String,
    val type: String,
    @ColumnInfo(name = "opening_balance") val openingBalance: Long = 0L,
    @ColumnInfo(name = "is_active") val isActive: Boolean = true,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Dao
interface AccountDao {
    @Insert suspend fun insert(account: Account)

    /** Stream reaktif: UI otomatis ter-update saat data berubah. */
    @Query("SELECT * FROM accounts WHERE workspace_id = :workspaceId AND is_active = 1 ORDER BY name COLLATE NOCASE")
    fun watchActive(workspaceId: String): Flow<List<Account>>

    /** Termasuk yang diarsipkan — untuk menampilkan histori transaksi. */
    @Query("SELECT * FROM accounts WHERE workspace_id = :workspaceId ORDER BY name COLLATE NOCASE")
    fun watchAll(workspaceId: String): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun findById(id: String): Account?

    @Query("UPDATE accounts SET name = :name, type = :type, opening_balance = :openingBalance WHERE id = :id")
    suspend fun update(id: String, name: String, type: String, openingBalance: Long)

    /** Soft delete: nonaktifkan akun tanpa menghapus histori. */
    @Query("UPDATE accounts SET is_active = 0 WHERE id = :id")
    suspend fun archive(id: String)
}
