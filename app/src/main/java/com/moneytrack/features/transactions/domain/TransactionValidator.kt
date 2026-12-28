package com.moneytrack.features.transactions.domain

/** Validasi domain murni (tanpa Android/Room). Return null = valid, selain itu pesan error. */
object TransactionValidator {
    const val MAX_AMOUNT = 999_999_999_999L

    fun validate(
        type: String,
        amount: Long,
        accountId: String,
        destinationAccountId: String? = null,
        categoryId: String? = null,
        linkedTransactionId: String? = null
    ): String? {
        if (type !in TransactionType.all) return "Tipe transaksi tidak valid"
        // Penyesuaian boleh negatif, tetapi tidak boleh nol.
        if (type == TransactionType.ADJUSTMENT) {
            if (amount == 0L) return "Nominal penyesuaian tidak boleh Rp 0"
        } else if (amount <= 0) {
            return "Nominal harus lebih dari Rp 0"
        }
        if (amount > MAX_AMOUNT || amount < -MAX_AMOUNT) {
            return "Nominal terlalu besar (maks Rp 999.999.999.999)"
        }
        if (accountId.isBlank()) return "Pilih akun"
        if (TransactionType.needsDestination(type)) {
            if (destinationAccountId.isNullOrBlank()) return "Transfer memerlukan akun tujuan"
            if (destinationAccountId == accountId) return "Akun sumber dan tujuan tidak boleh sama"
        }
        if (TransactionType.needsCategory(type) && categoryId == null) return "Pilih kategori terlebih dahulu"
        if (TransactionType.needsLink(type) && linkedTransactionId == null) {
            return "Refund harus ditautkan ke transaksi pengeluaran asal"
        }
        return null
    }

    /** Total refund (lama + baru) tidak boleh melebihi pengeluaran asal. */
    fun validateRefund(
        refundAmount: Long,
        originalExpenseAmount: Long,
        existingRefundsTotal: Long,
        originalType: String,
        originalDeleted: Boolean
    ): String? {
        if (originalDeleted) return "Transaksi asal sudah dihapus"
        if (originalType != TransactionType.EXPENSE) return "Refund hanya bisa dari transaksi pengeluaran"
        val total = existingRefundsTotal + refundAmount
        if (total > originalExpenseAmount) {
            return "Total refund (Rp $total) melebihi pengeluaran asal (Rp $originalExpenseAmount)"
        }
        return null
    }
}
