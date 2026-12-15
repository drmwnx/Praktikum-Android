package com.moneytrack.features.categories.data

import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.tables.Tag
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TagException(message: String) : Exception(message)

/** Satu-satunya gerbang UI → tabel `tags`. */
class TagRepository(db: AppDatabase) {
    private val dao = db.tagDao()

    fun watchByWorkspace(workspaceId: String): Flow<List<Tag>> = dao.watchByWorkspace(workspaceId)

    suspend fun create(workspaceId: String, name: String, color: Int? = null): String {
        validateName(name)
        val id = UUID.randomUUID().toString()
        dao.insert(
            Tag(
                id = id,
                workspaceId = workspaceId,
                name = name.trim(),
                color = color,
                createdAt = System.currentTimeMillis()
            )
        )
        return id
    }

    suspend fun update(id: String, name: String, color: Int? = null) {
        validateName(name)
        dao.update(id, name.trim(), color)
    }

    suspend fun delete(id: String) = dao.deleteById(id)

    private fun validateName(name: String) {
        if (name.isBlank()) throw TagException("Nama tag tidak boleh kosong")
        if (name.trim().length > MAX_NAME) throw TagException("Nama tag maksimal $MAX_NAME karakter")
    }

    companion object {
        const val MAX_NAME = 32
    }
}
