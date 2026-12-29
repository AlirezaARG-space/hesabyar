package ir.hesabyar.app.presentation.navigation

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.hesabyar.app.presentation.accounts.AccountFormScreen
import ir.hesabyar.app.presentation.accounts.AccountsScreen
import ir.hesabyar.app.presentation.budgets.BudgetsScreen
import ir.hesabyar.app.presentation.dashboard.DashboardScreen
import ir.hesabyar.app.presentation.debts.DebtsScreen
import ir.hesabyar.app.presentation.finance.FinanceScreen
import ir.hesabyar.app.presentation.insights.InsightsScreen
import ir.hesabyar.app.presentation.savings.SavingsGoalsScreen
import ir.hesabyar.app.presentation.settings.SettingsScreen
import ir.hesabyar.app.presentation.sms.SmsReviewScreen
import ir.hesabyar.app.presentation.transactions.TransactionDetailScreen
import ir.hesabyar.app.presentation.transactions.TransactionDetailViewModel
import ir.hesabyar.app.presentation.transactions.TransactionsScreen

sealed class AppDestination(val route: String) {
    data object Dashboard : AppDestination("dashboard")
    data object Transactions : AppDestination("transactions")
    data object Accounts : AppDestination("accounts")
    data object Finance : AppDestination("finance")
    data object Settings : AppDestination("settings")
    data object SmsReview : AppDestination("sms_review")
    data object Budgets : AppDestination("budgets")
    data object SavingsGoals : AppDestination("savings_goals")
    data object Debts : AppDestination("debts")
    data object Insights : AppDestination("insights")

    data object AccountForm : AppDestination("account_form?accountId={accountId}") {
        const val ARG_ACCOUNT_ID = "accountId"
        fun createRoute(accountId: Long = -1L): String = "account_form?accountId=$accountId"
    }

    data object TransactionDetail : AppDestination("transaction/{transactionId}") {
        const val ARG_TRANSACTION_ID = "transactionId"
        fun createRoute(transactionId: Long): String = "transaction/$transactionId"
    }
}

private data class BottomNavItem(
    val destination: AppDestination,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector
)

private val bottomNavItems = listOf(
    BottomNavItem(AppDestination.Dashboard, "داشبورد", Icons.Outlined.Home, Icons.Filled.Home),
    BottomNavItem(
        AppDestination.Transactions,
        "تراکنش‌ها",
        Icons.AutoMirrored.Outlined.ReceiptLong,
        Icons.AutoMirrored.Filled.ReceiptLong
    ),
    BottomNavItem(AppDestination.Accounts, "حساب‌ها", Icons.Outlined.CreditCard, Icons.Filled.CreditCard),
    BottomNavItem(
        AppDestination.Finance,
        "دارایی دیجیتال",
        Icons.Outlined.AccountBalanceWallet,
        Icons.Filled.AccountBalanceWallet
    ),
    BottomNavItem(AppDestination.Settings, "تنظیمات", Icons.Outlined.Settings, Icons.Filled.Settings)
)

/**
 * Switches between the five top-level tabs.
 *
 * The tabs stay flat on top of the dashboard: every switch pops back to the dashboard and
 * then pushes the selected tab, so a tab press always ends on that tab.
 *
 * `saveState`/`restoreState` is deliberately not used here. Navigation 2.8 records the
 * popped tab's saved state under the destination passed to `popUpTo`, so navigating back to
 * the start destination with `restoreState = true` re-opened the tab that had just been
 * popped. That made the dashboard tab unresponsive after opening transactions from the
 * dashboard's "مشاهده همه".
 */
private fun NavController.navigateToTab(route: String) {
    if (currentDestination?.route == route) return
    val startRoute = AppDestination.Dashboard.route
    navigate(route) {
        popUpTo(startRoute) { inclusive = route == startRoute }
        launchSingleTop = true
    }
}

@Composable
fun AppNavHost(openTransactionId: Long? = null, onOpenTransactionHandled: () -> Unit = {}) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = bottomNavItems.any { it.destination.route == currentRoute }

    LaunchedEffect(currentRoute) {
        if (!currentRoute.isNullOrBlank()) {
            ir.hesabyar.app.data.debug.AppLogStore.info("Nav", "Route -> $currentRoute")
        }
    }

    // Opening a transaction from its notification: navigate once the host is on screen
    // (MainActivity only composes this after onboarding/unlock).
    LaunchedEffect(openTransactionId) {
        val id = openTransactionId?.takeIf { it > 0L } ?: return@LaunchedEffect
        navController.navigate(AppDestination.TransactionDetail.createRoute(id)) {
            launchSingleTop = true
        }
        onOpenTransactionHandled()
    }

    val addAccount: () -> Unit = {
        navController.navigate(AppDestination.AccountForm.createRoute())
    }
    val editAccount: (Long) -> Unit = { accountId ->
        navController.navigate(AppDestination.AccountForm.createRoute(accountId))
    }
    val openTransaction: (Long) -> Unit = { transactionId ->
        navController.navigate(AppDestination.TransactionDetail.createRoute(transactionId))
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (showBottomBar) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 12.dp
                ) {
                    androidx.compose.foundation.layout.Column {
                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                        )
                        val currentDensity = LocalDensity.current
                        CompositionLocalProvider(
                            LocalDensity provides Density(
                                density = currentDensity.density,
                                fontScale = currentDensity.fontScale.coerceAtMost(1.0f)
                            )
                        ) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp
                            ) {
                                bottomNavItems.forEach { item ->
                                    val selected = currentRoute == item.destination.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navController.navigateToTab(item.destination.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) item.selectedIcon else item.icon,
                                                contentDescription = item.label
                                            )
                                        },
                                        label = {
                                            Text(
                                                text = item.label,
                                                fontSize = 10.5.sp,
                                                lineHeight = 13.sp,
                                                letterSpacing = (-0.15).sp,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppDestination.Dashboard.route,
            modifier = Modifier.padding(innerPadding),
            enterTransition = {
                androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 180,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                ) + androidx.compose.animation.slideInHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 200,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    ),
                    initialOffsetX = { fullWidth -> fullWidth / 14 }
                )
            },
            exitTransition = {
                androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 140,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            },
            popEnterTransition = {
                androidx.compose.animation.fadeIn(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 180,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                ) + androidx.compose.animation.slideInHorizontally(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 200,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    ),
                    initialOffsetX = { fullWidth -> -fullWidth / 14 }
                )
            },
            popExitTransition = {
                androidx.compose.animation.fadeOut(
                    animationSpec = androidx.compose.animation.core.tween(
                        durationMillis = 140,
                        easing = androidx.compose.animation.core.FastOutSlowInEasing
                    )
                )
            }
        ) {
            composable(AppDestination.Dashboard.route) {
                DashboardScreen(
                    onNavigateToAccounts = {
                        navController.navigateToTab(AppDestination.Accounts.route)
                    },
                    onNavigateToTransactions = {
                        navController.navigateToTab(AppDestination.Transactions.route)
                    },
                    onNavigateToBudgets = {
                        navController.navigate(AppDestination.Budgets.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToSavingsGoals = {
                        navController.navigate(AppDestination.SavingsGoals.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToDebts = {
                        navController.navigate(AppDestination.Debts.route) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToInsights = {
                        navController.navigate(AppDestination.Insights.route) {
                            launchSingleTop = true
                        }
                    },
                    onAddAccount = addAccount,
                    onEditAccount = editAccount,
                    onOpenTransaction = openTransaction
                )
            }

            composable(AppDestination.Transactions.route) {
                TransactionsScreen(
                    onAddAccount = addAccount,
                    onOpenTransaction = openTransaction
                )
            }

            composable(AppDestination.Accounts.route) {
                AccountsScreen(
                    onAddAccount = addAccount,
                    onEditAccount = editAccount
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
                    }
                )
            }

            composable(AppDestination.SmsReview.route) {
                SmsReviewScreen(onBack = { navController.popBackStack() })
            }

            composable(AppDestination.Budgets.route) {
                BudgetsScreen(onBack = { navController.popBackStack() })
            }

            composable(AppDestination.SavingsGoals.route) {
                SavingsGoalsScreen(onBack = { navController.popBackStack() })
            }

            composable(AppDestination.Debts.route) {
                DebtsScreen(onBack = { navController.popBackStack() })
            }

            composable(AppDestination.Insights.route) {
                InsightsScreen(onBack = { navController.popBackStack() })
            }

            composable(
                route = AppDestination.AccountForm.route,
                arguments = listOf(
                    navArgument(AppDestination.AccountForm.ARG_ACCOUNT_ID) {
                        type = NavType.LongType
                        defaultValue = -1L
                    }
                )
            ) {
                AccountFormScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = AppDestination.TransactionDetail.route,
                arguments = listOf(
                    navArgument(TransactionDetailViewModel.ARG_TRANSACTION_ID) {
                        type = NavType.LongType
                    }
                )
            ) {
                TransactionDetailScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
