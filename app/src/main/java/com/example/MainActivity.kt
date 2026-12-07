package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Analytics
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.repository.FinanceRepository
import com.example.ui.components.TransactionModalSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BackupSettingsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.AmarWalletTheme
import com.example.ui.viewmodel.FinanceViewModel

sealed class AppDestination(
    val route: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Dashboard : AppDestination(
        route = "dashboard",
        labelBn = "ড্যাশবোর্ড",
        selectedIcon = Icons.Rounded.AccountBalanceWallet,
        unselectedIcon = Icons.Outlined.AccountBalanceWallet
    )

    data object Transactions : AppDestination(
        route = "transactions",
        labelBn = "লেনদেন",
        selectedIcon = Icons.Rounded.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong
    )

    data object Analytics : AppDestination(
        route = "analytics",
        labelBn = "বিশ্লেষণ",
        selectedIcon = Icons.Rounded.Analytics,
        unselectedIcon = Icons.Outlined.Analytics
    )

    data object Backup : AppDestination(
        route = "backup",
        labelBn = "ব্যাকআপ",
        selectedIcon = Icons.Rounded.CloudDownload,
        unselectedIcon = Icons.Outlined.CloudDownload
    )
}

private val bottomDestinations = listOf(
    AppDestination.Dashboard,
    AppDestination.Transactions,
    AppDestination.Analytics,
    AppDestination.Backup
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val db = AppDatabase.getInstance(applicationContext)
        val repository = FinanceRepository(db)

        setContent {
            AmarWalletTheme {
                val viewModel: FinanceViewModel = viewModel(
                    factory = FinanceViewModel.Factory(repository)
                )
                AmarWalletApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun AmarWalletApp(viewModel: FinanceViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppDestination.Dashboard.route

    val snackbarHostState = remember { SnackbarHostState() }

    var showTransactionSheet by remember { mutableStateOf(false) }
    var sheetInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isWideScreen = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 4.dp
                    ) {
                        bottomDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelBn
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.labelBn,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                modifier = Modifier.testTag("nav_${dest.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == AppDestination.Dashboard.route ||
                    currentRoute == AppDestination.Transactions.route
                ) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingTransaction = null
                            sheetInitialType = TransactionType.EXPENSE
                            showTransactionSheet = true
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "নতুন লেনদেন"
                            )
                        },
                        text = {
                            Text(
                                text = "নতুন লেনদেন",
                                fontWeight = FontWeight.Bold
                            )
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.testTag("fab_add_transaction")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        header = {
                            FloatingActionButton(
                                onClick = {
                                    editingTransaction = null
                                    sheetInitialType = TransactionType.EXPENSE
                                    showTransactionSheet = true
                                },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                                modifier = Modifier
                                    .padding(top = 12.dp)
                                    .testTag("rail_add_transaction")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "নতুন লেনদেন"
                                )
                            }
                        }
                    ) {
                        bottomDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.labelBn
                                    )
                                },
                                label = { Text(dest.labelBn) },
                                modifier = Modifier.testTag("rail_nav_${dest.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = AppDestination.Dashboard.route,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(AppDestination.Dashboard.route) {
                            DashboardScreen(
                                uiState = uiState,
                                onToggleBalanceVisibility = viewModel::toggleBalanceVisibility,
                                onQuickAddTransaction = { type ->
                                    editingTransaction = null
                                    sheetInitialType = type
                                    showTransactionSheet = true
                                },
                                onWalletClicked = { walletType ->
                                    viewModel.setWalletFilter(walletType.id)
                                    navigateToTab(AppDestination.Transactions.route)
                                },
                                onSeeAllTransactions = {
                                    viewModel.resetFilters()
                                    navigateToTab(AppDestination.Transactions.route)
                                },
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    sheetInitialType = TransactionType.fromValue(tx.type)
                                    showTransactionSheet = true
                                },
                                onQuickExportClick = {
                                    navigateToTab(AppDestination.Backup.route)
                                }
                            )
                        }

                        composable(AppDestination.Transactions.route) {
                            TransactionsScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::setSearchQuery,
                                onTypeFilterChange = viewModel::setTypeFilter,
                                onWalletFilterChange = viewModel::setWalletFilter,
                                onDateFilterChange = viewModel::setDateFilter,
                                onCustomDateRangeSelected = viewModel::setCustomDateRange,
                                onResetFilters = viewModel::resetFilters,
                                onEditTransaction = { tx ->
                                    editingTransaction = tx
                                    sheetInitialType = TransactionType.fromValue(tx.type)
                                    showTransactionSheet = true
                                },
                                onDeleteTransaction = viewModel::deleteTransaction
                            )
                        }

                        composable(AppDestination.Analytics.route) {
                            AnalyticsScreen(
                                uiState = uiState,
                                onPreviousMonth = { viewModel.shiftAnalyticsMonth(-1) },
                                onNextMonth = { viewModel.shiftAnalyticsMonth(1) }
                            )
                        }

                        composable(AppDestination.Backup.route) {
                            BackupSettingsScreen(
                                uiState = uiState,
                                onGenerateCsv = viewModel::generateCsvContent,
                                onGenerateJson = viewModel::generateJsonContent,
                                onRestoreJson = viewModel::restoreFromJson,
                                onNotify = viewModel::notifyMessage,
                                onUpdateInitialBalance = viewModel::updateWalletInitialBalance,
                                onResetAllData = viewModel::resetAllData
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTransactionSheet) {
        TransactionModalSheet(
            initialType = sheetInitialType,
            existingTransaction = editingTransaction,
            onDismiss = {
                showTransactionSheet = false
                editingTransaction = null
            },
            onSave = { existingId, type, amount, walletId, toWalletId, category, dateMillis, note ->
                viewModel.saveTransaction(
                    existingId = existingId,
                    type = type,
                    amount = amount,
                    walletId = walletId,
                    toWalletId = toWalletId,
                    category = category,
                    dateMillis = dateMillis,
                    note = note
                )
                showTransactionSheet = false
                editingTransaction = null
            }
        )
    }
}
