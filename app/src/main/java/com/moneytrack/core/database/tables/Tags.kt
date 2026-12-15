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
 * Tag transaksi (many-to-many lewat `transaction_tag_links`, dibuat di Pertemuan 4).
 * Blueprint §9: id, workspace_id, name, color.
 *
 * - name: 1–32 karakter (divalidasi di repository)
 * - color: ARGB sebagai Int
 */
@Entity(tableName = "tags", indices = [Index("workspace_id")])
data class Tag(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "workspace_id") val workspaceId: String,
    val name: String,
    val color: Int? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Dao
interface TagDao {
    @Insert suspend fun insert(tag: Tag)

    @Query("SELECT * FROM tags WHERE workspace_id = :workspaceId ORDER BY name COLLATE NOCASE")
    fun watchByWorkspace(workspaceId: String): Flow<List<Tag>>

    @Query("UPDATE tags SET name = :name, color = :color WHERE id = :id")
    suspend fun update(id: String, name: String, color: Int?)

    @Query("DELETE FROM tags WHERE id = :id")
    suspend fun deleteById(id: String)
}
