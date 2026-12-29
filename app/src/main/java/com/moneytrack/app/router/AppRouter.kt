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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moneytrack.features.budgets.data.BudgetWithUsage
import com.moneytrack.features.budgets.presentation.BudgetDetailScreen
import com.moneytrack.features.budgets.presentation.BudgetFormScreen
import com.moneytrack.features.budgets.presentation.BudgetListScreen
import com.moneytrack.features.budgets.presentation.BudgetViewModel
import com.moneytrack.features.savings.presentation.SavingsDetailScreen
import com.moneytrack.features.savings.presentation.SavingsFormScreen
import com.moneytrack.features.savings.presentation.SavingsListScreen
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.moneytrack.core.notifications.BillReminders
import com.moneytrack.features.bills.presentation.BillFormScreen
import com.moneytrack.features.bills.presentation.BillListScreen
import com.moneytrack.features.debts.domain.DebtKind
import com.moneytrack.features.debts.presentation.DebtDetailScreen
import com.moneytrack.features.debts.presentation.DebtFormScreen
import com.moneytrack.features.debts.presentation.DebtListScreen
import com.moneytrack.features.debts.presentation.ObligationViewModel
import com.moneytrack.features.recurring.presentation.RecurringFormScreen
import com.moneytrack.features.recurring.presentation.RecurringListScreen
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
import com.moneytrack.features.transactions.presentation.TransactionDetailScreen
import com.moneytrack.features.transactions.presentation.TransactionFormScreen
import com.moneytrack.features.transactions.presentation.TransactionListScreen

/** Konstanta route — hindari hardcode string di banyak tempat. */
object Routes {
    const val HOME = "home"
    const val TRANSACTIONS = "transactions"
    const val BUDGET = "budget"
    const val REPORTS = "reports"
    const val PROFILE = "profile"

    // Pertemuan 6: Utang, Tagihan, Berulang
    const val DEBTS = "debts"
    const val DEBT_NEW = "debt_new/{kind}"
    const val DEBT_DETAIL = "debt_detail/{kind}/{id}"
    const val BILLS = "bills"
    const val BILL_FORM = "bill_form?id={id}"
    const val RECURRING = "recurring"
    const val RECURRING_NEW = "recurring_new"
    fun debtNew(kind: DebtKind) = "debt_new/${kind.name}"
    fun debtDetail(kind: DebtKind, id: String) = "debt_detail/${kind.name}/$id"
    fun billForm(id: String? = null) = if (id == null) "bill_form" else "bill_form?id=$id"

    // Pertemuan 5: Anggaran & Tabungan
    const val BUDGET_FORM = "budget_form?id={id}"
    const val BUDGET_DETAIL = "budget_detail/{id}"
    const val SAVINGS = "savings"
    const val SAVINGS_FORM = "savings_form?id={id}"
    const val SAVINGS_DETAIL = "savings_detail/{id}"
    fun budgetForm(id: String? = null) = if (id == null) "budget_form" else "budget_form?id=$id"
    fun budgetDetail(id: String) = "budget_detail/$id"
    fun savingsForm(id: String? = null) = if (id == null) "savings_form" else "savings_form?id=$id"
    fun savingsDetail(id: String) = "savings_detail/$id"

    // Pertemuan 4: Transaksi (awalan berbeda dari tab agar tidak bentrok)
    const val TRANSACTION_NEW = "transaction_new?refundFrom={refundFrom}"
    const val TRANSACTION_DETAIL = "transaction/{id}"
    fun transactionNew(refundFrom: String? = null) =
        if (refundFrom == null) "transaction_new" else "transaction_new?refundFrom=$refundFrom"
    fun transactionDetail(id: String) = "transaction/$id"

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
@OptIn(ExperimentalMaterial3Api::class)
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

    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // Badge tab Anggaran: jumlah budget aktif yang sudah ≥ 90%.
    val warningCount = if (workspaceId.isEmpty()) 0 else {
        val vm: BudgetViewModel = viewModel()
        val budgets by remember(workspaceId) { vm.watch(workspaceId) }
            .collectAsStateWithLifecycle(initialValue = emptyList<BudgetWithUsage>())
        val now = System.currentTimeMillis()
        budgets.count { now in it.budget.periodStart..it.budget.periodEnd && it.usage.isWarning }
    }

    if (workspaceId.isNotEmpty()) {
        val obligations: ObligationViewModel = viewModel()
        val appContext = LocalContext.current.applicationContext
        // Catch-up transaksi berulang setiap app dibuka / ganti workspace.
        LaunchedEffect(workspaceId) {
            val result = obligations.processDue(workspaceId)
            val messages = buildList {
                if (result.created > 0) add("${result.created} transaksi otomatis dibuat dari jadwal berulang.")
                if (result.failedRules.isNotEmpty()) add("Gagal diproses: ${result.failedRules.joinToString()}. Cek akunnya.")
            }
            if (messages.isNotEmpty()) snackbar.showSnackbar(messages.joinToString(" "), duration = SnackbarDuration.Long)
        }
        // Jadwal pengingat mengikuti perubahan tagihan.
        LaunchedEffect(Unit) {
            obligations.bills.watchAll().collect { BillReminders.sync(appContext, it) }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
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
                        icon = {
                            BadgedBox(badge = {
                                if (tab.route == Routes.BUDGET && warningCount > 0) Badge { Text("$warningCount") }
                            }) {
                                Icon(if (selected) tab.selectedIcon else tab.icon, contentDescription = null)
                            }
                        },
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
            composable(Routes.TRANSACTIONS) {
                TransactionListScreen(
                    workspaceId = workspaceId,
                    onNew = { navController.navigate(Routes.transactionNew()) },
                    onOpen = { id -> navController.navigate(Routes.transactionDetail(id)) },
                    actions = actions
                )
            }
            composable(
                Routes.TRANSACTION_NEW,
                arguments = listOf(navArgument("refundFrom") { type = NavType.StringType; nullable = true })
            ) { entry ->
                TransactionFormScreen(
                    workspaceId,
                    refundFrom = entry.arguments?.getString("refundFrom"),
                    onDone = { navController.popBackStack() },
                    onBudgetWarning = { item ->
                        // Snackbar milik shell, jadi tetap tampil setelah form ditutup.
                        scope.launch {
                            val result = snackbar.showSnackbar(
                                message = "Budget \"${item.budget.name}\" sudah ${item.usage.percentage.toInt()}%!",
                                actionLabel = "Lihat",
                                duration = SnackbarDuration.Long
                            )
                            if (result == SnackbarResult.ActionPerformed) {
                                navController.navigate(Routes.budgetDetail(item.budget.id))
                            }
                        }
                    }
                )
            }
            composable(
                Routes.TRANSACTION_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                TransactionDetailScreen(
                    workspaceId,
                    id = entry.arguments?.getString("id").orEmpty(),
                    onBack = { navController.popBackStack() },
                    onRefund = { id -> navController.navigate(Routes.transactionNew(id)) },
                    onOpen = { id -> navController.navigate(Routes.transactionDetail(id)) }
                )
            }
            composable(Routes.BUDGET) {
                // Tanpa workspace (mis. UI test shell) cukup tampilkan placeholder.
                if (workspaceId.isEmpty()) PlaceholderScreen("Anggaran", Icons.Filled.PieChart, actions)
                else BudgetListScreen(
                    workspaceId = workspaceId,
                    onNew = { navController.navigate(Routes.budgetForm()) },
                    onOpen = { id -> navController.navigate(Routes.budgetDetail(id)) },
                    onSavings = { navController.navigate(Routes.SAVINGS) },
                    actions = actions
                )
            }
            composable(
                Routes.BUDGET_FORM,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true })
            ) { entry ->
                BudgetFormScreen(workspaceId, entry.arguments?.getString("id"), onDone = { navController.popBackStack() })
            }
            composable(
                Routes.BUDGET_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                BudgetDetailScreen(
                    workspaceId, id,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.budgetForm(id)) }
                )
            }
            composable(Routes.DEBTS) {
                DebtListScreen(
                    workspaceId,
                    onBack = { navController.popBackStack() },
                    onNew = { kind -> navController.navigate(Routes.debtNew(kind)) },
                    onOpen = { kind, id -> navController.navigate(Routes.debtDetail(kind, id)) }
                )
            }
            composable(Routes.DEBT_NEW, arguments = listOf(navArgument("kind") { type = NavType.StringType })) { entry ->
                val kind = DebtKind.valueOf(entry.arguments?.getString("kind") ?: DebtKind.DEBT.name)
                DebtFormScreen(workspaceId, kind, onDone = { navController.popBackStack() })
            }
            composable(
                Routes.DEBT_DETAIL,
                arguments = listOf(
                    navArgument("kind") { type = NavType.StringType },
                    navArgument("id") { type = NavType.StringType }
                )
            ) { entry ->
                val kind = DebtKind.valueOf(entry.arguments?.getString("kind") ?: DebtKind.DEBT.name)
                DebtDetailScreen(
                    workspaceId, kind, entry.arguments?.getString("id").orEmpty(),
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Routes.BILLS) {
                BillListScreen(
                    workspaceId,
                    onBack = { navController.popBackStack() },
                    onNew = { navController.navigate(Routes.billForm()) },
                    onEdit = { id -> navController.navigate(Routes.billForm(id)) }
                )
            }
            composable(
                Routes.BILL_FORM,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true })
            ) { entry ->
                BillFormScreen(workspaceId, entry.arguments?.getString("id"), onDone = { navController.popBackStack() })
            }
            composable(Routes.RECURRING) {
                RecurringListScreen(
                    workspaceId,
                    onBack = { navController.popBackStack() },
                    onNew = { navController.navigate(Routes.RECURRING_NEW) }
                )
            }
            composable(Routes.RECURRING_NEW) {
                RecurringFormScreen(workspaceId, onDone = { navController.popBackStack() })
            }
            composable(Routes.SAVINGS) {
                SavingsListScreen(
                    workspaceId,
                    onBack = { navController.popBackStack() },
                    onNew = { navController.navigate(Routes.savingsForm()) },
                    onOpen = { id -> navController.navigate(Routes.savingsDetail(id)) }
                )
            }
            composable(
                Routes.SAVINGS_FORM,
                arguments = listOf(navArgument("id") { type = NavType.StringType; nullable = true })
            ) { entry ->
                SavingsFormScreen(
                    workspaceId, entry.arguments?.getString("id"),
                    onDone = { navController.popBackStack() },
                    onArchived = { navController.popBackStack(Routes.SAVINGS, inclusive = false) }
                )
            }
            composable(
                Routes.SAVINGS_DETAIL,
                arguments = listOf(navArgument("id") { type = NavType.StringType })
            ) { entry ->
                val id = entry.arguments?.getString("id").orEmpty()
                SavingsDetailScreen(
                    workspaceId, id,
                    onBack = { navController.popBackStack() },
                    onEdit = { navController.navigate(Routes.savingsForm(id)) }
                )
            }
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
