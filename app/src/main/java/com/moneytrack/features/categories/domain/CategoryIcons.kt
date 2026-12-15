package com.moneytrack.features.categories.domain

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Redeem
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Category
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Kumpulan ikon yang bisa dipilih user saat membuat kategori.
 *
 * Database menyimpan NAMA ikon (String), bukan objek ikonnya, supaya jika
 * library ikon berubah, data lama tetap valid. Nama sengaja memakai gaya
 * snake_case yang sama dengan versi Flutter.
 */
object CategoryIcons {
    private val map: Map<String, ImageVector> = linkedMapOf(
        "restaurant" to Icons.Filled.Restaurant,
        "local_cafe" to Icons.Filled.LocalCafe,
        "shopping_bag" to Icons.Filled.ShoppingBag,
        "shopping_cart" to Icons.Filled.ShoppingCart,
        "directions_car" to Icons.Filled.DirectionsCar,
        "directions_bus" to Icons.Filled.DirectionsBus,
        "local_gas_station" to Icons.Filled.LocalGasStation,
        "flight" to Icons.Filled.Flight,
        "home" to Icons.Filled.Home,
        "receipt_long" to Icons.AutoMirrored.Filled.ReceiptLong,
        "movie" to Icons.Filled.Movie,
        "sports_esports" to Icons.Filled.SportsEsports,
        "fitness_center" to Icons.Filled.FitnessCenter,
        "local_hospital" to Icons.Filled.LocalHospital,
        "school" to Icons.Filled.School,
        "book" to Icons.Filled.Book,
        "pets" to Icons.Filled.Pets,
        "child_care" to Icons.Filled.ChildCare,
        "payments" to Icons.Filled.Payments,
        "redeem" to Icons.Filled.Redeem,
        "trending_up" to Icons.AutoMirrored.Filled.TrendingUp,
        "card_giftcard" to Icons.Filled.CardGiftcard,
        "work" to Icons.Filled.Work,
        "savings" to Icons.Filled.Savings,
        "more_horiz" to Icons.Filled.MoreHoriz,
    )

    val names: List<String> = map.keys.toList()

    /** Nama tak dikenal / null → ikon kategori generik. */
    fun fromName(name: String?): ImageVector = map[name] ?: Icons.Outlined.Category
}
