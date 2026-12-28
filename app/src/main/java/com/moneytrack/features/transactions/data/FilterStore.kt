package com.moneytrack.features.transactions.data

import android.content.Context
import com.moneytrack.features.transactions.domain.TransactionFilter

/** Menyimpan filter per workspace di SharedPreferences (Tugas 2), agar bertahan setelah restart. */
class FilterStore(context: Context) {
    private val prefs = context.getSharedPreferences("transaction_filter", Context.MODE_PRIVATE)

    fun load(ws: String) = TransactionFilter(
        from = prefs.getLong("$ws.from", -1).takeIf { it >= 0 },
        to = prefs.getLong("$ws.to", -1).takeIf { it >= 0 },
        accountId = prefs.getString("$ws.account", null),
        categoryId = prefs.getString("$ws.category", null),
        type = prefs.getString("$ws.type", null)
    )

    fun save(ws: String, f: TransactionFilter) {
        prefs.edit()
            .putLong("$ws.from", f.from ?: -1)
            .putLong("$ws.to", f.to ?: -1)
            .putString("$ws.account", f.accountId)
            .putString("$ws.category", f.categoryId)
            .putString("$ws.type", f.type)
            .apply()
    }
}
