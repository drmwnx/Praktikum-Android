package com.moneytrack.features.accounts.data

import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.tables.Account
import com.moneytrack.features.accounts.domain.AccountType
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class AccountException(message: String) : Exception(message)

/** Satu-satunya gerbang UI → tabel `accounts`. */
class AccountRepository(db: AppDatabase) {
    private val dao = db.accountDao()

    /** Stream reaktif akun aktif — UI otomatis ter-update saat data berubah. */
    fun watchActive(workspaceId: String): Flow<List<Account>> = dao.watchActive(workspaceId)

    fun watchAll(workspaceId: String): Flow<List<Account>> = dao.watchAll(workspaceId)

    suspend fun findById(id: String): Account? = dao.findById(id)

    suspend fun create(workspaceId: String, name: String, type: String, openingBalance: Long): String {
        validate(name, type, openingBalance)
        val id = UUID.randomUUID().toString()
        dao.insert(
            Account(
                id = id,
                workspaceId = workspaceId,
                name = name.trim(),
                type = type,
                openingBalance = openingBalance,
                createdAt = System.currentTimeMillis()
            )
        )
        return id
    }

    suspend fun update(id: String, name: String, type: String, openingBalance: Long) {
        validate(name, type, openingBalance)
        if (dao.findById(id) == null) throw AccountException("Akun tidak ditemukan")
        dao.update(id, name.trim(), type, openingBalance)
    }

    /** Soft delete — akun dinonaktifkan, histori transaksi (Pertemuan 4) tetap aman. */
    suspend fun archive(id: String) = dao.archive(id)

    /** Room tidak punya `withLength(...)`, jadi batas 1–64 karakter dicek di sini. */
    private fun validate(name: String, type: String, openingBalance: Long) {
        if (name.isBlank()) throw AccountException("Nama akun tidak boleh kosong")
        if (name.trim().length > MAX_NAME) throw AccountException("Nama akun maksimal $MAX_NAME karakter")
        if (AccountType.entries.none { it.code == type }) throw AccountException("Tipe akun tidak valid")
        if (openingBalance < 0) throw AccountException("Saldo awal tidak boleh negatif")
    }

    companion object {
        const val MAX_NAME = 64
    }
}
