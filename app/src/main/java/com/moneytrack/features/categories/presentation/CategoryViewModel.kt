package com.moneytrack.features.categories.presentation

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.moneytrack.core.database.DatabaseProvider
import com.moneytrack.core.database.tables.Category
import com.moneytrack.core.database.tables.Tag
import com.moneytrack.features.categories.data.CategoryRepository
import com.moneytrack.features.categories.data.TagRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * Penghubung layar Kategori & Tag ↔ repository (padanan `categoriesProvider` / `tagsProvider`).
 * Fungsi tulis memakai `onResult(error)`: `null` = berhasil.
 */
class CategoryViewModel(app: Application) : AndroidViewModel(app) {
    private val db = DatabaseProvider.get(app)
    private val categories = CategoryRepository(db)
    private val tags = TagRepository(db)

    // ---- Kategori ----
    fun watchCategories(workspaceId: String, type: String): Flow<List<Category>> =
        categories.watchByWorkspace(workspaceId, type)

    /** Lazy seed untuk workspace lama; aman dipanggil berkali-kali. */
    fun ensureSeeded(workspaceId: String) {
        viewModelScope.launch {
            try {
                categories.ensureSeeded(workspaceId)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                // gagal seed tidak boleh menjatuhkan layar; daftar akan tampil kosong
            }
        }
    }

    suspend fun findCategory(id: String): Category? = categories.findById(id)

    fun createCategory(
        workspaceId: String, name: String, type: String, icon: String?, color: Int?,
        onResult: (String?) -> Unit
    ) = launchSafely(onResult) { categories.create(workspaceId, name, type, icon, color) }

    fun updateCategory(id: String, name: String, icon: String?, color: Int?, onResult: (String?) -> Unit) =
        launchSafely(onResult) { categories.update(id, name, icon, color) }

    fun deleteCategory(id: String, onResult: (String?) -> Unit) =
        launchSafely(onResult) { categories.delete(id) }

    fun reorderCategories(orderedIds: List<String>, onResult: (String?) -> Unit = {}) =
        launchSafely(onResult) { categories.reorder(orderedIds) }

    // ---- Tag ----
    fun watchTags(workspaceId: String): Flow<List<Tag>> = tags.watchByWorkspace(workspaceId)

    fun saveTag(workspaceId: String, existing: Tag?, name: String, onResult: (String?) -> Unit) =
        launchSafely(onResult) {
            if (existing == null) tags.create(workspaceId, name) else tags.update(existing.id, name, existing.color)
        }

    fun deleteTag(id: String, onResult: (String?) -> Unit = {}) = launchSafely(onResult) { tags.delete(id) }

    private fun launchSafely(onResult: (String?) -> Unit, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                onResult(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onResult(e.message ?: "Terjadi kesalahan")
            }
        }
    }
}
