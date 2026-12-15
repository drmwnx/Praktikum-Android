package com.moneytrack.core.database.tables

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Workspace: personal atau family.
 * Blueprint §9: id, name, type, owner_profile_id, currency_code.
 *
 * - type: "personal" | "family"
 * - currencyCode: ISO 4217, default IDR (default diberikan lewat nilai default Kotlin)
 * - name: 1–64 karakter (divalidasi di lapisan atas)
 * - createdAt: epoch milidetik
 */
@Entity(tableName = "workspaces")
data class Workspace(
    @PrimaryKey val id: String,
    val name: String,
    val type: String,
    @ColumnInfo(name = "owner_profile_id") val ownerProfileId: String,
    @ColumnInfo(name = "currency_code") val currencyCode: String = "IDR",
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Dao
interface WorkspaceDao {
    @Insert suspend fun insert(workspace: Workspace)
    @Query("SELECT * FROM workspaces") suspend fun getAll(): List<Workspace>
    @Query("SELECT * FROM workspaces") fun watchAll(): Flow<List<Workspace>>
    @Query("SELECT * FROM workspaces WHERE id = :id") suspend fun findById(id: String): Workspace?
    @Query("DELETE FROM workspaces WHERE id = :id") suspend fun deleteById(id: String)

    /** Semua workspace yang bisa diakses profil ini (lewat keanggotaan aktif). */
    @Query(
        "SELECT w.* FROM workspaces w " +
            "INNER JOIN workspace_members m ON m.workspace_id = w.id " +
            "WHERE m.profile_id = :profileId AND m.status = 'active' " +
            "ORDER BY w.created_at"
    )
    suspend fun forProfile(profileId: String): List<Workspace>
}
