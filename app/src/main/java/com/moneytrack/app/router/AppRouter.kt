package com.moneytrack.app.router

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.moneytrack.features.accounts.presentation.AccountFormScreen
import com.moneytrack.features.accounts.presentation.AccountListScreen
import com.moneytrack.features.categories.presentation.CategoryFormScreen
import com.moneytrack.features.categories.presentation.CategoryListScreen
import com.moneytrack.features.categories.presentation.TagManagementScreen
import com.moneytrack.features.dashboard.presentation.PlaceholderScreen

/** Konstanta route — hindari hardcode string di banyak tempat. */
object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val BUDGET = "budget"
    const val REPORTS = "reports"
    const val PROFILE = "profile"

    // Pertemuan 3: layar Akun (di luar 5 tab — bottom bar disembunyikan)
    const val ACCOUNTS = "accounts"
    const val ACCOUNT_NEW = "accounts/new"
    const val ACCOUNT_EDIT = "accounts/{id}/edit"
    fun accountEdit(id: String) = "accounts/$id/edit"

    // Pertemuan 3: Kategori & Tag
    const val CATEGORIES = "categories"
    const val CATEGORY_NEW = "categories/new?type={type}"
    const val CATEGORY_EDIT = "categories/{id}/edit"
    const val TAGS = "tags"
    fun categoryNew(type: String) = "categories/new?type=$type"
    fun categoryEdit(id: String) = "categories/$id/edit"
}

private data class Tab(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

/** Blueprint §6: 5 tab utama → Home, Transactions, Budget, Reports, Profile. */
private val tabs = listOf(
    Tab(Routes.HOME, "Home", Icons.Outlined.Home, Icons.Filled.Home),
    Tab(Routes.TRANSACTIONS, "Transaksi", Icons.AutoMirrored.Outlined.ReceiptLong, Icons.AutoMirrored.Filled.ReceiptLong),
    Tab(Routes.BUDGET, "Anggaran", Icons.Outlined.PieChart, Icons.Filled.PieChart),
    Tab(Routes.REPORTS, "Laporan", Icons.Outlined.BarChart, Icons.Filled.BarChart),
    Tab(Routes.PROFILE, "Profil", Icons.Outlined.Person, Icons.Filled.Person)
)

/**
 * App shell dengan bottom navigation + NavHost.
 *
 * Perpindahan tab memakai saveState/restoreState, sehingga tiap tab menyimpan
 * posisinya sendiri (setara StatefulShellRoute.indexedStack di versi Flutter).
 */
@Composable
fun AppShell(
    workspaceId: String = "",
    actions: @Composable RowScope.() -> Unit = {},
    profileContent: @Composable (navigate: (String) -> Unit) -> Unit = { PlaceholderScreen("Profil", Icons.Filled.Person) }
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val cs = MaterialTheme.colorScheme
    // Bottom bar hanya tampil di 5 tab utama; layar form/daftar (push) memakai AppBar + tombol kembali.
    val showBottomBar = currentRoute == null || tabs.any { it.route == currentRoute }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) NavigationBar(containerColor = cs.surface, tonalElevation = 0.dp) {
                tabs.forEach { tab ->
                    val selected = currentRoute == tab.route
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(tab.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null) },
                        label = {
                            Text(
                                tab.label,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = cs.primary,
                            selectedTextColor = cs.primary,
                            unselectedIconColor = cs.onSurfaceVariant,
                            unselectedTextColor = cs.onSurfaceVariant,
                            indicatorColor = cs.primary.copy(alpha = 0.12f)
                        )
                    )
                }
            }
        }
    ) { inner ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(inner).consumeWindowInsets(inner)
        ) {
            composable(Routes.HOME) { PlaceholderScreen("Home", Icons.Filled.Home, actions) }
            composable(Routes.TRANSACTIONS) { PlaceholderScreen("Transaksi", Icons.AutoMirrored.Filled.ReceiptLong, actions) }
            composable(Routes.BUDGET) { PlaceholderScreen("Anggaran", Icons.Filled.PieChart, actions) }
            composable(Routes.REPORTS) { PlaceholderScreen("Laporan", Icons.Filled.BarChart, actions) }
            composable(Routes.PROFILE) { profileContent { route -> navController.navigate(route) } }

            // Pertemuan 3: Akun Keuangan
            composable(Routes.ACCOUNTS) {
                AccountListScreen(
                    workspaceId = workspaceId,
                    onBack = { navController.popBackStack() },
                    onNew = { navController.navigate(Routes.ACCOUNT_NEW) },
                    onEdit = { id -> navController.navigate(Routes.accountEdit(id)) }
                )
            }
            composable(Routes.ACCOUNT_NEW) {
                AccountFormScreen(workspaceId, accountId = null, onDone = { navController.popBackStack() })
            }
            composable(
                Routes.ACCOUNT_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                AccountFormScreen(
                    workspaceId,
                    accountId = entry.arguments?.getString("id"),
                    onDone = { navController.popBackStack() }
                )
            }

            // Pertemuan 3: Kategori & Tag
            composable(Routes.CATEGORIES) {
                CategoryListScreen(
                    workspaceId = workspaceId,
                    onBack = { navController.popBackStack() },
                    onNew = { type -> navController.navigate(Routes.categoryNew(type)) },
                    onEdit = { id -> navController.navigate(Routes.categoryEdit(id)) },
                    onOpenTags = { navController.navigate(Routes.TAGS) }
                )
            }
            composable(
                Routes.CATEGORY_NEW,
                arguments = listOf(navArgument("type") { type = NavType.StringType; defaultValue = "expense" })
            ) { entry ->
                CategoryFormScreen(
                    workspaceId,
                    categoryId = null,
                    initialType = entry.arguments?.getString("type"),
                    onDone = { navController.popBackStack() }
                )
            }
            composable(
                Routes.CATEGORY_EDIT,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                CategoryFormScreen(
                    workspaceId,
                    categoryId = entry.arguments?.getString("id"),
                    initialType = null,
                    onDone = { navController.popBackStack() }
                )
            }
            composable(Routes.TAGS) {
                TagManagementScreen(workspaceId, onBack = { navController.popBackStack() })
            }
        }
    }
}
