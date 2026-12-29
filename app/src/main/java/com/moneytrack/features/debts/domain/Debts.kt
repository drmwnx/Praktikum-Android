package com.moneytrack.features.debts.domain

/** Kategori sistem untuk arus kas utang/piutang — BUKAN konsumsi, dikecualikan dari ringkasan. */
object DebtCategories {
    const val DEBT_PAYMENT = "Pembayaran Utang"
    const val RECEIVABLE_PAYMENT = "Penerimaan Piutang"
    const val LOAN_IN = "Pinjaman Masuk"
    const val LOAN_OUT = "Pinjaman Keluar"
    val all = setOf(DEBT_PAYMENT, RECEIVABLE_PAYMENT, LOAN_IN, LOAN_OUT)
}

enum class DebtKind { DEBT, RECEIVABLE }

data class DebtProgress(val principal: Long, val paid: Long) {
    val remaining: Long get() = (principal - paid).coerceAtLeast(0)
    val percentage: Double get() = if (principal <= 0) 0.0 else (paid * 100.0 / principal).coerceAtMost(100.0)
    val isPaidOff: Boolean get() = principal > 0 && paid >= principal

    /** null = valid. */
    fun validatePayment(amount: Long): String? = when {
        amount <= 0 -> "Nominal pembayaran harus > 0"
        amount > remaining -> "Pembayaran (Rp $amount) melebihi sisa (Rp $remaining)"
        else -> null
    }
}
