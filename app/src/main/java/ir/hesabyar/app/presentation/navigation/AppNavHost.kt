package ir.hesabyar.app.presentation.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.hesabyar.app.presentation.accounts.AccountFormScreen
import ir.hesabyar.app.presentation.accounts.AccountsScreen
import ir.hesabyar.app.presentation.dashboard.DashboardScreen
import ir.hesabyar.app.presentation.finance.FinanceScreen
import ir.hesabyar.app.presentation.settings.SettingsScreen
import ir.hesabyar.app.presentation.sms.SmsReviewScreen
import ir.hesabyar.app.presentation.transactions.TransactionsScreen

sealed class AppDestination(val route: String) {
    data object Dashboard : AppDestination("dashboard")
    data object Transactions : AppDestination("transactions")
    data object Accounts : AppDestination("accounts")
    data object Finance : AppDestination("finance")
    data object Settings : AppDestination("settings")
    data object SmsReview : AppDestination("sms_review")

    data object AccountForm : AppDestination("account_form?accountId={accountId}") {
        const val ARG_ACCOUNT_ID = "accountId"
        fun createRoute(accountId: Long = -1L): String = "account_form?accountId=$accountId"
    }
}

private data class BottomNavItem(
    val destination: AppDestination,
    val label: String,
    val icon: ImageVector,
)

private val bottomNavItems = listOf(
    BottomNavItem(AppDestination.Dashboard, "داشبورد", Icons.Outlined.Home),
    BottomNavItem(AppDestination.Transactions, "تراکنش‌ها", Icons.Outlined.ReceiptLong),
    BottomNavItem(AppDestination.Accounts, "حساب‌ها", Icons.Outlined.CreditCard),
    BottomNavItem(AppDestination.Finance, "دارایی", Icons.Outlined.AccountBalanceWallet),
    BottomNavItem(AppDestination.Settings, "تنظیمات", Icons.Outlined.Settings),
)

@Composable
fun AppNavHost() {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomNavItems.any { it.destination.route == currentRoute }

    val addAccount: () -> Unit = {
        navController.navigate(AppDestination.AccountForm.createRoute())
    }
    val editAccount: (Long) -> Unit = { accountId ->
        navController.navigate(AppDestination.AccountForm.createRoute(accountId))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing.only(
            WindowInsetsSides.Top + WindowInsetsSides.Horizontal,
        ),
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.destination.route,
                            onClick = {
                                navController.navigate(item.destination.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding),
        ) {
            composable(AppDestination.Dashboard.route) {
                DashboardScreen(
                    onNavigateToAccounts = {
                        navController.navigate(AppDestination.Accounts.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToTransactions = {
                        navController.navigate(AppDestination.Transactions.route) {
                            launchSingleTop = true
                        }
                    },
                    onAddAccount = addAccount,
                    onEditAccount = editAccount,
                )
            }

            composable(AppDestination.Transactions.route) {
                TransactionsScreen(onAddAccount = addAccount)
            }

            composable(AppDestination.Accounts.route) {
                AccountsScreen(
                    onAddAccount = addAccount,
                    onEditAccount = editAccount,
                )
            }

            composable(AppDestination.Finance.route) {
                FinanceScreen()
            }

            composable(AppDestination.Settings.route) {
                SettingsScreen(
                    onNavigateToSmsReview = {
                        navController.navigate(AppDestination.SmsReview.route) {
                            launchSingleTop = true
                        }
                    },
                )
            }

            composable(AppDestination.SmsReview.route) {
                SmsReviewScreen(onBack = { navController.popBackStack() })
            }

            composable(
                route = AppDestination.AccountForm.route,
                arguments = listOf(
                    navArgument(AppDestination.AccountForm.ARG_ACCOUNT_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    },
                ),
            ) {
                AccountFormScreen(
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
