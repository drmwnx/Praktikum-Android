package com.moneytrack.core.database.tables

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Profil lokal pada perangkat.
 * Blueprint §9: id, display_name, pin_hash, created_at.
 *
 * Catatan:
 * - id: UUID v4 (TEXT)
 * - pinHash & pinSalt nullable → profile tanpa PIN diizinkan
 *   (user bisa set PIN belakangan)
 * - displayName: 1–64 karakter (divalidasi di lapisan atas, Room tidak punya withLength)
 * - createdAt: epoch milidetik
 */
@Entity(tableName = "app_profiles")
data class AppProfile(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "display_name") val displayName: String,
    @ColumnInfo(name = "pin_hash") val pinHash: String? = null,
    @ColumnInfo(name = "pin_salt") val pinSalt: String? = null,
    @ColumnInfo(name = "created_at") val createdAt: Long
)

@Dao
interface AppProfileDao {
    @Insert suspend fun insert(profile: AppProfile)
    @Query("SELECT * FROM app_profiles ORDER BY created_at") suspend fun getAll(): List<AppProfile>
    @Query("SELECT * FROM app_profiles WHERE id = :id") suspend fun findById(id: String): AppProfile?
    @Query("UPDATE app_profiles SET pin_hash = :hash, pin_salt = :salt WHERE id = :id")
    suspend fun updatePin(id: String, hash: String, salt: String)
    @Query("SELECT * FROM app_profiles") fun watchAll(): Flow<List<AppProfile>>
    @Query("DELETE FROM app_profiles WHERE id = :id") suspend fun deleteById(id: String)
}
