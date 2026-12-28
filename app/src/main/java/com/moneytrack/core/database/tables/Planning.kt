package com.moneytrack.core.database.tables

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/** Anggaran satu periode. deletedAt != null → sudah dihapus (soft delete). */
@Entity(tableName = "budgets", indices = [Index(value = ["workspace_id", "period_start"], name = "idx_budget_workspace")])
data class Budget(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    val name: String,
    @ColumnInfo(name = "period_start") val periodStart: Long,
    @ColumnInfo(name = "period_end") val periodEnd: Long,
    @ColumnInfo(name = "total_limit") val totalLimit: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)

/** Limit per kategori dalam satu budget. */
@Entity(
    tableName = "budget_categories",
    primaryKeys = ["budget_id", "category_id"],
    indices = [Index(value = ["category_id"], name = "idx_budget_cat_category")]
)
data class BudgetCategory(
    @ColumnInfo(name = "budget_id") val budgetId: String,
    @ColumnInfo(name = "category_id") val categoryId: String,
    @ColumnInfo(name = "limit_amount") val limitAmount: Long
)

/** Target tabungan. status: "active" | "achieved" | "archived". */
@Entity(tableName = "savings_goals", indices = [Index(value = ["workspace_id", "status"], name = "idx_goal_workspace_status")])
data class SavingsGoal(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    val name: String,
    @ColumnInfo(name = "target_amount") val targetAmount: Long,
    @ColumnInfo(name = "target_date") val targetDate: Long? = null,
    @ColumnInfo(defaultValue = "'active'") val status: String = "active",
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "deleted_at") val deletedAt: Long? = null
)

/** Kontribusi ke target. transactionId menunjuk transaksi TRANSFER (bukan expense). */
@Entity(tableName = "savings_contributions", indices = [Index(value = ["goal_id"], name = "idx_contrib_goal")])
data class SavingsContribution(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "goal_id") val goalId: String,
    @ColumnInfo(name = "transaction_id") val transactionId: String? = null,
    val amount: Long,
    @ColumnInfo(name = "contribution_date") val contributionDate: Long,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Dao
interface PlanningDao {
    // Budget
    @Insert suspend fun insertBudget(budget: Budget)
    @Update suspend fun updateBudget(budget: Budget)
    @Insert suspend fun insertBudgetCategories(rows: List<BudgetCategory>)

    @Query("DELETE FROM budget_categories WHERE budget_id = :budgetId")
    suspend fun clearBudgetCategories(budgetId: String)

    @Query("SELECT * FROM budgets WHERE workspace_id = :workspaceId AND deleted_at IS NULL ORDER BY period_start DESC")
    fun watchBudgets(workspaceId: String): Flow<List<Budget>>

    @Query("SELECT * FROM budgets WHERE id = :id")
    suspend fun findBudget(id: String): Budget?

    @Query("SELECT * FROM budget_categories WHERE budget_id IN (SELECT id FROM budgets WHERE workspace_id = :workspaceId)")
    fun watchBudgetCategories(workspaceId: String): Flow<List<BudgetCategory>>

    @Query("SELECT * FROM budget_categories WHERE budget_id = :budgetId")
    suspend fun budgetCategories(budgetId: String): List<BudgetCategory>

    // Tabungan
    @Insert suspend fun insertGoal(goal: SavingsGoal)
    @Update suspend fun updateGoal(goal: SavingsGoal)
    @Insert suspend fun insertContribution(contribution: SavingsContribution)

    @Query("SELECT * FROM savings_goals WHERE workspace_id = :workspaceId AND deleted_at IS NULL ORDER BY created_at DESC")
    fun watchGoals(workspaceId: String): Flow<List<SavingsGoal>>

    @Query("SELECT * FROM savings_goals WHERE id = :id")
    suspend fun findGoal(id: String): SavingsGoal?

    /** Kontribusi yang transfernya sudah dihapus TIDAK dihitung (muncul lagi bila dipulihkan). */
    @Query(
        "SELECT c.* FROM savings_contributions c LEFT JOIN transactions t ON t.id = c.transaction_id " +
            "WHERE c.goal_id IN (SELECT id FROM savings_goals WHERE workspace_id = :workspaceId) " +
            "AND t.deleted_at IS NULL ORDER BY c.contribution_date DESC, c.created_at DESC"
    )
    fun watchContributions(workspaceId: String): Flow<List<SavingsContribution>>

    @Query(
        "SELECT COALESCE(SUM(c.amount), 0) FROM savings_contributions c " +
            "LEFT JOIN transactions t ON t.id = c.transaction_id WHERE c.goal_id = :goalId AND t.deleted_at IS NULL"
    )
    suspend fun savedAmount(goalId: String): Long

    @Query("SELECT goal_id FROM savings_contributions WHERE id = :id")
    suspend fun goalIdOfContribution(id: String): String?

    @Query("DELETE FROM savings_contributions WHERE id = :id")
    suspend fun deleteContribution(id: String)
}
