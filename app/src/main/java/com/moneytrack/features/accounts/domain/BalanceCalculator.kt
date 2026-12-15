package com.moneytrack.features.accounts.domain

import com.moneytrack.features.transactions.domain.TransactionEntry
import com.moneytrack.features.transactions.domain.TransactionType

/**
 * Kalkulator saldo akun — pure domain logic.
 * Tidak tahu Room, tidak tahu Compose, tidak butuh Android → bisa di-unit test
 * di JVM tanpa emulator (cepat & deterministik).
 *
 * Blueprint §10:
 *  Saldo = saldo awal + pemasukan − pengeluaran + transfer masuk − transfer keluar ± penyesuaian
 *
 * Aturan:
 * - Semua nominal integer rupiah (tidak ada floating point)
 * - Transfer mengurangi sumber dan menambah tujuan
 * - Refund menambah saldo (karena mengurangi pengeluaran)
 * - Transaksi yang di-soft-delete tidak dihitung
 */
object BalanceCalculator {

    /**
     * Hitung saldo terkini sebuah akun.
     *
     * @param openingBalance saldo awal dari tabel accounts
     * @param entries semua transaksi; boleh berisi transaksi akun lain (akan difilter)
     */
    fun compute(accountId: String, openingBalance: Long, entries: List<TransactionEntry>): Long {
        var balance = openingBalance
        for (e in entries) {
            if (e.isDeleted) continue
            when (e.type) {
                TransactionType.INCOME,
                TransactionType.REFUND,
                TransactionType.ADJUSTMENT -> if (e.accountId == accountId) balance += e.amount // uang masuk

                TransactionType.EXPENSE -> if (e.accountId == accountId) balance -= e.amount // uang keluar

                TransactionType.TRANSFER -> { // 1 transaksi, 2 efek
                    if (e.accountId == accountId) balance -= e.amount // keluar dari sumber
                    if (e.destinationAccountId == accountId) balance += e.amount // masuk ke tujuan
                }
            }
        }
        return balance
    }

    /**
     * Hitung total saldo dari semua akun.
     * Transfer TIDAK mengubah total — uang hanya pindah tempat (masuk − keluar = 0).
     *
     * @param openingBalances accountId → saldo awal
     */
    fun computeTotal(openingBalances: Map<String, Long>, entries: List<TransactionEntry>): Long {
        var total = openingBalances.values.sum()
        for (e in entries) {
            if (e.isDeleted) continue
            when (e.type) {
                TransactionType.INCOME,
                TransactionType.REFUND,
                TransactionType.ADJUSTMENT -> total += e.amount

                TransactionType.EXPENSE -> total -= e.amount

                TransactionType.TRANSFER -> Unit // total tetap
            }
        }
        return total
    }
}
