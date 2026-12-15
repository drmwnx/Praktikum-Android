package com.moneytrack.features.profile.data

import com.moneytrack.core.database.AppDatabase
import com.moneytrack.core.database.tables.AppProfile
import com.moneytrack.core.security.PinHasher
import java.util.UUID

class ProfileException(message: String) : Exception(message)

/** Satu-satunya gerbang UI → tabel `app_profiles`. */
class ProfileRepository(db: AppDatabase) {
    private val dao = db.appProfileDao()

    suspend fun createProfile(displayName: String, pin: String): AppProfile {
        if (displayName.isBlank()) throw ProfileException("Nama tidak boleh kosong")
        if (!PinHasher.isValidPin(pin)) throw ProfileException("PIN harus 6 digit angka")
        val salt = PinHasher.generateSalt()
        val profile = AppProfile(
            id = UUID.randomUUID().toString(),
            displayName = displayName.trim(),
            pinHash = PinHasher.hash(pin, salt),
            pinSalt = salt,
            createdAt = System.currentTimeMillis()
        )
        dao.insert(profile)
        return profile
    }

    suspend fun findById(id: String): AppProfile? = dao.findById(id)

    suspend fun getAll(): List<AppProfile> = dao.getAll()

    suspend fun verifyPin(profileId: String, pin: String): Boolean {
        val profile = findById(profileId) ?: throw ProfileException("Profil tidak ditemukan")
        val hash = profile.pinHash
        val salt = profile.pinSalt
        if (hash == null || salt == null) throw ProfileException("Profil belum mengatur PIN")
        return PinHasher.verify(pin, salt, hash)
    }

    suspend fun changePin(profileId: String, oldPin: String, newPin: String) {
        if (!verifyPin(profileId, oldPin)) throw ProfileException("PIN lama salah")
        if (!PinHasher.isValidPin(newPin)) throw ProfileException("PIN baru harus 6 digit angka")
        val salt = PinHasher.generateSalt()
        dao.updatePin(profileId, PinHasher.hash(newPin, salt), salt)
    }
}
