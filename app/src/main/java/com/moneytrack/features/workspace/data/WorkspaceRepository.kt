package com.moneytrack.features.workspace.data

import androidx.room.withTransaction
import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.seedDefaultCategories
import com.moneytrack.core.database.tables.Workspace
import com.moneytrack.core.database.tables.WorkspaceMember
import java.util.UUID

class WorkspaceException(message: String) : Exception(message)

class WorkspaceRepository(private val db: AppDatabase) {

    /**
     * Membuat workspace + memasukkan owner sebagai member + seed 13 kategori bawaan
     * dalam SATU transaksi. Kalau salah satu gagal, semuanya di-rollback: tidak
     * pernah ada workspace tanpa pemilik akses atau tanpa kategori.
     */
    suspend fun createWorkspace(name: String, type: String, ownerProfileId: String): Workspace {
        if (name.isBlank()) throw WorkspaceException("Nama workspace tidak boleh kosong")
        if (type != "personal" && type != "family") throw WorkspaceException("Tipe workspace tidak valid")
        val now = System.currentTimeMillis()
        val workspace = Workspace(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            type = type,
            ownerProfileId = ownerProfileId,
            createdAt = now
        )
        db.withTransaction {
            db.workspaceDao().insert(workspace)
            db.workspaceMemberDao().insert(
                WorkspaceMember(workspaceId = workspace.id, profileId = ownerProfileId, role = "owner", joinedAt = now)
            )
            // Pertemuan 3: seed kategori bawaan (harus di dalam transaksi yang sama)
            seedDefaultCategories(db, workspace.id)
        }
        return workspace
    }

    suspend fun forProfile(profileId: String): List<Workspace> = db.workspaceDao().forProfile(profileId)

    suspend fun roleOf(workspaceId: String, profileId: String): String? =
        db.workspaceMemberDao().roleOf(workspaceId, profileId)
}
