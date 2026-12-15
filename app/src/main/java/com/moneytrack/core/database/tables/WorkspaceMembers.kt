package com.moneytrack.core.database.tables

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.Query

/**
 * Keanggotaan profil di sebuah workspace (Blueprint §9).
 *
 * - role: "owner" | "member" | "viewer"
 * - status: "active" | "inactive"
 *
 * Primary key gabungan: satu profil hanya bisa jadi member sekali per workspace.
 */
@Entity(tableName = "workspace_members", primaryKeys = ["workspace_id", "profile_id"])
data class WorkspaceMember(
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    @ColumnInfo(name = "profile_id") val profileId: String,
    val role: String,
    @ColumnInfo(defaultValue = "'active'") val status: String = "active",
    @ColumnInfo(name = "joined_at") val joinedAt: Long
)

@Dao
interface WorkspaceMemberDao {
    @Insert suspend fun insert(member: WorkspaceMember)

    @Query("SELECT role FROM workspace_members WHERE workspace_id = :workspaceId AND profile_id = :profileId")
    suspend fun roleOf(workspaceId: String, profileId: String): String?
}
