package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.FilterAltOff
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import com.example.ui.viewmodel.DateFilterOption
import com.example.ui.viewmodel.FinanceUiState
import com.example.util.BengaliFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    uiState: FinanceUiState,
    onSearchChange: (String) -> Unit,
    onTypeFilterChange: (TransactionType?) -> Unit,
    onWalletFilterChange: (String?) -> Unit,
    onDateFilterChange: (DateFilterOption) -> Unit,
    onCustomDateRangeSelected: (Long, Long) -> Unit,
    onResetFilters: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val filter = uiState.filterState
    var pendingDeleteTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showDateRangeDialog by remember { mutableStateOf(false) }

    val hasActiveFilter = filter.searchQuery.isNotBlank() ||
        filter.selectedType != null ||
        filter.selectedWalletId != null ||
        filter.dateFilter != DateFilterOption.ALL

    Column(modifier = modifier.fillMaxSize()) {
        // Top Header + Search
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "লেনদেনের তালিকা",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (hasActiveFilter) {
                    TextButton(
                        onClick = onResetFilters,
                        modifier = Modifier.testTag("reset_filters_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FilterAltOff,
                            contentDescription = "ফিল্টার মুছুন",
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ফিল্টার মুছুন")
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedTextField(
                value = filter.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("খুঁজুন (খাত, নোট বা ওয়ালেট)...") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "খুঁজুন"
                    )
                },
                trailingIcon = {
                    if (filter.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "মুছুন"
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_transactions_input")
            )
        }

        // Filter Chips: Type
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filter.selectedType == null,
                onClick = { onTypeFilterChange(null) },
                label = { Text("সব ধরন") },
                modifier = Modifier.testTag("filter_type_all")
            )
            TransactionType.entries.forEach { type ->
                val accent = when (type) {
                    TransactionType.INCOME -> IncomeGreen
                    TransactionType.EXPENSE -> ExpenseRed
                    TransactionType.TRANSFER -> TransferBlue
                }
                FilterChip(
                    selected = filter.selectedType == type,
                    onClick = {
                        onTypeFilterChange(if (filter.selectedType == type) null else type)
                    },
                    label = { Text(type.labelBn) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent.copy(alpha = 0.16f),
                        selectedLabelColor = accent
                    ),
                    modifier = Modifier.testTag("filter_type_${type.value.lowercase()}")
                )
            }
        }

        // Filter Chips: Wallets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = filter.selectedWalletId == null,
                onClick = { onWalletFilterChange(null) },
                label = { Text("সব ওয়ালেট") },
                modifier = Modifier.testTag("filter_wallet_all")
            )
            WalletType.entries.forEach { wallet ->
                FilterChip(
                    selected = filter.selectedWalletId == wallet.id,
                    onClick = {
                        onWalletFilterChange(
                            if (filter.selectedWalletId == wallet.id) null else wallet.id
                        )
                    },
                    label = { Text(wallet.nameBn) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = wallet.brandColor.copy(alpha = 0.16f),
                        selectedLabelColor = wallet.brandColor
                    ),
                    modifier = Modifier.testTag("filter_wallet_${wallet.id}")
                )
            }
        }

        // Filter Chips: Date
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DateFilterOption.entries.forEach { option ->
                val isSelected = filter.dateFilter == option
                val label = if (option == DateFilterOption.CUSTOM &&
                    filter.dateFilter == DateFilterOption.CUSTOM &&
                    filter.customStartMillis != null &&
                    filter.customEndMillis != null
                ) {
                    "${BengaliFormat.formatShortBengaliDate(filter.customStartMillis)} - ${
                        BengaliFormat.formatShortBengaliDate(filter.customEndMillis)
                    }"
                } else {
                    option.labelBn
                }

                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (option == DateFilterOption.CUSTOM) {
                            showDateRangeDialog = true
                        } else {
                            onDateFilterChange(option)
                        }
                    },
                    leadingIcon = if (option == DateFilterOption.CUSTOM) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.DateRange,
                                contentDescription = "তারিখ রেঞ্জ",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    label = { Text(label) },
                    modifier = Modifier.testTag("filter_date_${option.name.lowercase()}")
                )
            }
        }

        // Result Count Summary
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "মোট ${BengaliFormat.toBengaliDigits(uiState.filteredTransactions.size.toString())}টি লেনদেন",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val netFiltered = uiState.filteredTransactions.sumOf { tx ->
                    when (TransactionType.fromValue(tx.type)) {
                        TransactionType.INCOME -> tx.amount
                        TransactionType.EXPENSE -> -tx.amount
                        TransactionType.TRANSFER -> 0.0
                    }
                }
                Text(
                    text = "নিট: ${BengaliFormat.formatTaka(netFiltered, hidden = uiState.isBalanceHidden)}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (netFiltered >= 0) IncomeGreen else ExpenseRed
                )
            }
        }

        if (uiState.filteredTransactions.isEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = if (hasActiveFilter) {
                            "এই ফিল্টারের সাথে কোনো লেনদেন পাওয়া যায়নি"
                        } else {
                            "এখনো কোনো লেনদেন নেই"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    if (hasActiveFilter) {
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(onClick = onResetFilters) {
                            Text("সব লেনদেন দেখুন")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(uiState.filteredTransactions, key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        isBalanceHidden = uiState.isBalanceHidden,
                        showActions = true,
                        onEdit = { onEditTransaction(tx) },
                        onDelete = { pendingDeleteTx = tx },
                        onClick = { onEditTransaction(tx) }
                    )
                }
            }
        }
    }

    pendingDeleteTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { pendingDeleteTx = null },
            title = { Text("লেনদেন মুছে ফেলবেন?") },
            text = {
                Text(
                    "\"${tx.category}\" (${BengaliFormat.formatTaka(tx.amount)}) লেনদেনটি মুছে ফেললে সংশ্লিষ্ট ওয়ালেটের ব্যালেন্স স্বয়ংক্রিয়ভাবে সমন্বয় হবে।"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteTransaction(tx.id)
                        pendingDeleteTx = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = ExpenseRed)
                ) {
                    Text("মুছে ফেলুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteTx = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    if (showDateRangeDialog) {
        val rangeState = rememberDateRangePickerState(
            initialSelectedStartDateMillis = filter.customStartMillis,
            initialSelectedEndDateMillis = filter.customEndMillis
        )
        DatePickerDialog(
            onDismissRequest = { showDateRangeDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val s = rangeState.selectedStartDateMillis
                        val e = rangeState.selectedEndDateMillis ?: s
                        if (s != null && e != null) {
                            onCustomDateRangeSelected(s, e)
                        }
                        showDateRangeDialog = false
                    }
                ) {
                    Text("প্রয়োগ করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDateRangeDialog = false }) {
                    Text("বাতিল")
                }
            }
        ) {
            DateRangePicker(
                state = rangeState,
                modifier = Modifier.height(420.dp)
            )
        }
    }
}
