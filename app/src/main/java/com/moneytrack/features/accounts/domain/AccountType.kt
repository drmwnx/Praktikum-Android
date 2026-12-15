package com.moneytrack.features.accounts.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Money
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Tipe akun keuangan (5 jenis).
 * Blueprint §4.5: tunai, rekening bank, e-wallet, kartu, lainnya.
 *
 * Database menyimpan [code] (String), bukan nama enum, supaya data lama tetap
 * terbaca walau nama konstanta di kode berubah.
 */
enum class AccountType(val code: String, val label: String, val icon: ImageVector) {
    CASH("cash", "Tunai", Icons.Outlined.Money),
    BANK("bank", "Bank", Icons.Outlined.AccountBalance),
    EWALLET("ewallet", "E-Wallet", Icons.Outlined.Smartphone),
    CARD("card", "Kartu", Icons.Outlined.CreditCard),
    OTHER("other", "Lainnya", Icons.Outlined.AccountBalanceWallet);

    companion object {
        /** Kode tak dikenal → [OTHER], supaya UI tidak crash. */
        fun fromCode(code: String): AccountType = entries.firstOrNull { it.code == code } ?: OTHER
    }
}
