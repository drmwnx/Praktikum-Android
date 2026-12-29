package com.moneytrack.core.backup

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.moneytrack.core.database.AppDatabase
import org.json.JSONArray
import org.json.JSONObject

/** Seluruh isi database ↔ JSON. Tabel dibaca otomatis, jadi tabel baru ikut ter-backup. */
class DatabaseBackup(private val db: AppDatabase) {

    suspend fun export(): String = db.withTransaction {
        val sql = db.openHelper.writableDatabase
        val tables = JSONObject()
        tableNames(sql).forEach { table ->
            val rows = JSONArray()
            sql.query("SELECT * FROM `$table`").use { c ->
                while (c.moveToNext()) {
                    val row = JSONObject()
                    for (i in 0 until c.columnCount) {
                        val value: Any = when (c.getType(i)) {
                            Cursor.FIELD_TYPE_NULL -> JSONObject.NULL
                            Cursor.FIELD_TYPE_INTEGER -> c.getLong(i)
                            Cursor.FIELD_TYPE_FLOAT -> c.getDouble(i)
                            else -> c.getString(i)
                        }
                        row.put(c.getColumnName(i), value)
                    }
                    rows.put(row)
                }
            }
            tables.put(table, rows)
        }
        JSONObject().put("schemaVersion", sql.version).put("tables", tables).toString()
    }

    /** MENGGANTI semua data. Satu transaksi: kalau gagal, data lama tetap utuh. */
    suspend fun restore(json: String) {
        val root = JSONObject(json)
        val tables = root.getJSONObject("tables")
        if ((tables.optJSONArray("app_profiles")?.length() ?: 0) == 0) {
            throw BackupException("Backup tidak berisi profil")
        }
        db.withTransaction {
            val sql = db.openHelper.writableDatabase
            if (root.getInt("schemaVersion") > sql.version) {
                throw BackupException("Backup dibuat oleh versi aplikasi yang lebih baru. Perbarui aplikasi dulu.")
            }
            // Nama tabel & kolom diambil dari database ini, bukan dari file.
            tableNames(sql).forEach { table ->
                sql.execSQL("DELETE FROM `$table`")
                val columns = mutableListOf<String>()
                sql.query("PRAGMA table_info(`$table`)").use { c ->
                    while (c.moveToNext()) columns.add(c.getString(c.getColumnIndexOrThrow("name")))
                }
                val rows = tables.optJSONArray(table) ?: JSONArray()
                for (i in 0 until rows.length()) {
                    val row = rows.getJSONObject(i)
                    val values = ContentValues()
                    columns.filter { row.has(it) }.forEach { column ->
                        when (val v = row.get(column)) {
                            JSONObject.NULL -> values.putNull(column)
                            is Int -> values.put(column, v.toLong())
                            is Long -> values.put(column, v)
                            is Number -> values.put(column, v.toDouble())
                            else -> values.put(column, v.toString())
                        }
                    }
                    sql.insert(table, SQLiteDatabase.CONFLICT_ABORT, values)
                }
            }
        }
    }

    private fun tableNames(sql: SupportSQLiteDatabase): List<String> {
        val names = mutableListOf<String>()
        sql.query(
            "SELECT name FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%' " +
                "AND name NOT IN ('android_metadata', 'room_master_table')"
        ).use { c -> while (c.moveToNext()) names.add(c.getString(0)) }
        return names
    }
}
