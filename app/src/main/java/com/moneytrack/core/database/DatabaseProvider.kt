package com.moneytrack.core.database

import android.content.Context

/**
 * Penyedia singleton [AppDatabase].
 *
 * Database harus hidup selama aplikasi aktif — tidak ditutup saat user
 * pindah layar, jadi cukup satu instance untuk seluruh proses.
 */
object DatabaseProvider {
    @Volatile private var instance: AppDatabase? = null

    fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
        instance ?: AppDatabase.build(context).also { instance = it }
    }
}
