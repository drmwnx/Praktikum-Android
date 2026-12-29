package com.moneytrack.features.recurring.data

import androidx.room.withTransaction
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.tables.RecurringRule
import com.moneytrack.features.recurring.domain.RecurringDateMath
import com.moneytrack.features.recurring.domain.RecurringFrequency
import com.moneytrack.features.transactions.data.TransactionException
import com.moneytrack.features.transactions.data.TransactionRepository
import com.moneytrack.features.transactions.domain.startOfDay
import org.json.JSONObject
import java.util.UUID

class RecurringException(message: String) : Exception(message)

data class RecurringTemplate(val accountId: String, val categoryId: String, val type: String, val amount: Long) {
    fun toJson(): String = JSONObject()
        .put("accountId", accountId).put("categoryId", categoryId)
        .put("type", type).put("amount", amount).toString()

    companion object {
        fun fromJson(text: String): RecurringTemplate? = runCatching {
            JSONObject(text).let {
                RecurringTemplate(it.getString("accountId"), it.getString("categoryId"), it.getString("type"), it.getLong("amount"))
            }
        }.getOrNull()
    }
}

data class ProcessResult(val created: Int, val failedRules: List<String>)

class RecurringRepository(private val db: AppDatabase) {
    private val dao = db.obligationDao()
    private val transactions = TransactionRepository(db)

    fun watch(workspaceId: String) = dao.watchRules(workspaceId)

    suspend fun create(workspaceId: String, name: String, template: RecurringTemplate, frequency: String, start: Long) {
        val clean = name.trim()
        if (clean.isEmpty()) throw RecurringException("Nama aturan tidak boleh kosong")
        if (clean.length > 100) throw RecurringException("Nama maksimal 100 karakter")
        if (template.amount <= 0) throw RecurringException("Nominal harus > 0")
        if (frequency !in RecurringFrequency.all) throw RecurringException("Frekuensi tidak valid")
        val first = startOfDay(start)
        dao.insertRule(
            RecurringRule(
                id = UUID.randomUUID().toString(), workspaceId = workspaceId, name = clean,
                transactionTemplate = template.toJson(), frequency = frequency,
                startAt = first, nextRunAt = first, createdAt = System.currentTimeMillis()
            )
        )
    }

    /** Saat diaktifkan lagi, jadwal yang terlewat selama jeda TIDAK dibuat. */
    suspend fun setActive(id: String, active: Boolean) {
        db.withTransaction {
            val rule = dao.findRule(id) ?: return@withTransaction
            var next = rule.nextRunAt
            if (active && !rule.isActive) {
                val today = startOfDay(System.currentTimeMillis())
                if (next < today) next = RecurringDateMath.next(today - 1, rule.frequency, rule.startAt)
            }
            dao.updateRule(rule.copy(isActive = active, nextRunAt = next))
        }
    }

    suspend fun delete(id: String) {
        val rule = dao.findRule(id) ?: return
        dao.updateRule(rule.copy(deletedAt = System.currentTimeMillis()))
    }

    /**
     * Catch-up. Tiap kejadian = satu transaksi DB (buat transaksi + majukan jadwal), sehingga
     * dipanggil berkali-kali tetap aman. Bila gagal (misal akun diarsipkan), jadwal TIDAK
     * dimajukan agar transaksinya tidak hilang.
     */
    suspend fun processDue(workspaceId: String, now: Long = System.currentTimeMillis()): ProcessResult {
        var created = 0
        val failed = mutableListOf<String>()
        for (id in dao.dueRuleIds(workspaceId, now)) {
            var runs = 0
            try {
                while (runs < 365 && runOnce(id, now)) runs++
            } catch (e: TransactionException) {
                dao.findRule(id)?.let { failed.add(it.name) }
            }
            created += runs
        }
        return ProcessResult(created, failed)
    }

    private suspend fun runOnce(id: String, now: Long): Boolean = db.withTransaction {
        val rule = dao.findRule(id)
        val end = rule?.endAt
        if (rule == null || !rule.isActive || rule.nextRunAt > now || (end != null && rule.nextRunAt > end)) {
            false
        } else {
            val t = RecurringTemplate.fromJson(rule.transactionTemplate)
                ?: throw TransactionException("Template aturan rusak")
            transactions.create(
                workspaceId = rule.workspaceId, accountId = t.accountId, type = t.type, amount = t.amount,
                date = rule.nextRunAt, categoryId = t.categoryId, description = "${rule.name} (otomatis)"
            )
            val next = RecurringDateMath.next(rule.nextRunAt, rule.frequency, rule.startAt)
            dao.updateRule(rule.copy(nextRunAt = next, isActive = end == null || next <= end))
            true
        }
    }
}
