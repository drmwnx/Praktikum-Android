package com.moneytrack.features.savings.data

import androidx.room.withTransaction
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.tables.SavingsContribution
import com.moneytrack.core.database.tables.SavingsGoal
import com.moneytrack.features.savings.domain.SavingsProgress
import com.moneytrack.features.transactions.data.TransactionRepository
import com.moneytrack.features.transactions.domain.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

class SavingsException(message: String) : Exception(message)

data class GoalWithProgress(
    val goal: SavingsGoal,
    val progress: SavingsProgress,
    val contributions: List<SavingsContribution>
)

class SavingsRepository(private val db: AppDatabase) {
    private val dao = db.planningDao()
    private val transactions = TransactionRepository(db)

    fun watchGoals(workspaceId: String): Flow<List<GoalWithProgress>> =
        combine(dao.watchGoals(workspaceId), dao.watchContributions(workspaceId)) { goals, all ->
            val byGoal = all.groupBy { it.goalId }
            goals.map { g ->
                val own = byGoal[g.id].orEmpty()
                GoalWithProgress(g, SavingsProgress(own.sumOf { it.amount }, g.targetAmount), own)
            }
        }

    suspend fun find(id: String): SavingsGoal? = dao.findGoal(id)

    /** [id] null = buat baru. */
    suspend fun saveGoal(workspaceId: String, id: String?, name: String, target: Long, targetDate: Long?) {
        val cleanName = name.trim()
        if (cleanName.isEmpty()) throw SavingsException("Nama target tidak boleh kosong")
        if (cleanName.length > 64) throw SavingsException("Nama target maksimal 64 karakter")
        if (target <= 0) throw SavingsException("Target nominal harus > 0")
        db.withTransaction {
            if (id == null) {
                dao.insertGoal(
                    SavingsGoal(
                        id = UUID.randomUUID().toString(), workspaceId = workspaceId, name = cleanName,
                        targetAmount = target, targetDate = targetDate, createdAt = System.currentTimeMillis()
                    )
                )
            } else {
                dao.updateGoal(activeGoal(id).copy(name = cleanName, targetAmount = target, targetDate = targetDate))
                syncStatus(id)
            }
        }
    }

    suspend fun archive(id: String) {
        db.withTransaction {
            dao.updateGoal(activeGoal(id).copy(status = "archived", deletedAt = System.currentTimeMillis()))
        }
    }

    /**
     * Bila akun diisi, dibuat transaksi TRANSFER (bukan expense) lalu kontribusi ditautkan.
     * Keduanya atomik. Return milestone yang baru dilewati (25/50/75/100) atau null.
     */
    suspend fun addContribution(
        goalId: String, amount: Long, date: Long, sourceId: String?, destinationId: String?, note: String
    ): Int? {
        if (amount <= 0) throw SavingsException("Nominal kontribusi harus > 0")
        if ((sourceId == null) != (destinationId == null)) {
            throw SavingsException("Isi kedua akun (sumber & tujuan) atau kosongkan keduanya")
        }
        return db.withTransaction {
            val goal = activeGoal(goalId)
            val before = dao.savedAmount(goalId)
            val transactionId = if (sourceId != null && destinationId != null) {
                transactions.create(
                    workspaceId = goal.workspaceId,
                    accountId = sourceId,
                    destinationAccountId = destinationId,
                    type = TransactionType.TRANSFER,
                    amount = amount,
                    date = date,
                    description = if (note.isBlank()) "Kontribusi target: ${goal.name}" else "Kontribusi: ${note.trim()}"
                )
            } else null
            dao.insertContribution(
                SavingsContribution(
                    id = UUID.randomUUID().toString(), goalId = goalId, transactionId = transactionId,
                    amount = amount, contributionDate = date, createdAt = System.currentTimeMillis()
                )
            )
            syncStatus(goalId)
            SavingsProgress.crossedMilestone(before, before + amount, goal.targetAmount)
        }
    }

    /** Transaksi transfernya tetap ada; hapus dari menu Transaksi bila saldo harus kembali. */
    suspend fun deleteContribution(id: String) {
        db.withTransaction {
            val goalId = dao.goalIdOfContribution(id) ?: return@withTransaction
            dao.deleteContribution(id)
            syncStatus(goalId)
        }
    }

    private suspend fun activeGoal(id: String): SavingsGoal =
        dao.findGoal(id)?.takeIf { it.deletedAt == null } ?: throw SavingsException("Target tidak ditemukan")

    private suspend fun syncStatus(goalId: String) {
        val goal = activeGoal(goalId)
        val achieved = SavingsProgress(dao.savedAmount(goalId), goal.targetAmount).isAchieved
        dao.updateGoal(goal.copy(status = if (achieved) "achieved" else "active"))
    }
}
