package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionCategories
import com.example.data.model.TransactionType
import com.example.data.model.WalletType
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TransferBlue
import com.example.util.BengaliFormat

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionModalSheet(
    initialType: TransactionType,
    existingTransaction: TransactionEntity? = null,
    onDismiss: () -> Unit,
    onSave: (
        existingId: Long?,
        type: TransactionType,
        amount: Double,
        walletId: String,
        toWalletId: String?,
        category: String,
        dateMillis: Long,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember(existingTransaction, initialType) {
        mutableStateOf(
            existingTransaction?.let { TransactionType.fromValue(it.type) } ?: initialType
        )
    }

    var amountText by remember(existingTransaction) {
        mutableStateOf(
            existingTransaction?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }

    var selectedWalletId by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.walletId ?: WalletType.CASH.id)
    }

    var selectedToWalletId by remember(existingTransaction) {
        mutableStateOf(
            existingTransaction?.toWalletId
                ?: if (selectedWalletId == WalletType.BKASH.id) WalletType.CASH.id else WalletType.BKASH.id
        )
    }

    var selectedCategory by remember(existingTransaction, selectedType) {
        mutableStateOf(
            existingTransaction?.category
                ?.takeIf { cat ->
                    TransactionCategories.forType(selectedType).any { it.nameBn == cat }
                }
                ?: TransactionCategories.forType(selectedType).first().nameBn
        )
    }

    var selectedDateMillis by remember(existingTransaction) {
        mutableLongStateOf(existingTransaction?.dateMillis ?: System.currentTimeMillis())
    }

    var noteText by remember(existingTransaction) {
        mutableStateOf(existingTransaction?.note ?: "")
    }

    var amountError by remember { mutableStateOf<String?>(null) }
    var walletError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    val activeAccent = when (selectedType) {
        TransactionType.INCOME -> IncomeGreen
        TransactionType.EXPENSE -> ExpenseRed
        TransactionType.TRANSFER -> TransferBlue
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .imePadding()
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTransaction != null) "লেনদেন সম্পাদনা" else "নতুন লেনদেন",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_transaction_modal")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "বন্ধ করুন"
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 3-type segmented pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    TransactionType.entries.forEach { type ->
                        val isSelected = selectedType == type
                        val pillColor = when (type) {
                            TransactionType.INCOME -> IncomeGreen
                            TransactionType.EXPENSE -> ExpenseRed
                            TransactionType.TRANSFER -> TransferBlue
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isSelected) pillColor else Color.Transparent)
                                .testTag("tx_type_${type.value.lowercase()}")
                                .clickable {
                                    selectedType = type
                                    selectedCategory = TransactionCategories.forType(type).first().nameBn
                                    if (type == TransactionType.TRANSFER && selectedToWalletId == selectedWalletId) {
                                        selectedToWalletId = WalletType.entries
                                            .first { it.id != selectedWalletId }.id
                                    }
                                    walletError = null
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = type.labelBn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Amount Input
            OutlinedTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    amountError = null
                },
                label = { Text("পরিমাণ (টাকা ৳)") },
                placeholder = { Text("যেমন: ৫০০ বা 500") },
                prefix = {
                    Text(
                        text = "৳ ",
                        style = MaterialTheme.typography.titleLarge,
                        color = activeAccent,
                        fontWeight = FontWeight.Bold
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = amountError != null,
                supportingText = amountError?.let { err -> { Text(err) } },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("amount_input")
            )

            // Quick amount preset pills
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(100, 500, 1000, 2000, 5000).forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val current = BengaliFormat.parseAmount(amountText) ?: 0.0
                                val updated = (current + preset).toLong()
                                amountText = updated.toString()
                                amountError = null
                            }
                    ) {
                        Text(
                            text = "+${BengaliFormat.toBengaliDigits(preset.toString())}৳",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Wallet selection
            Text(
                text = if (selectedType == TransactionType.TRANSFER) {
                    "কোন ওয়ালেট থেকে (প্রেরক)"
                } else {
                    "ওয়ালেট নির্বাচন করুন"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            WalletSelectorRow(
                selectedWalletId = selectedWalletId,
                onSelect = { id ->
                    selectedWalletId = id
                    if (selectedType == TransactionType.TRANSFER && selectedToWalletId == id) {
                        selectedToWalletId = WalletType.entries.first { it.id != id }.id
                    }
                    walletError = null
                },
                tagPrefix = "from_wallet"
            )

            AnimatedVisibility(visible = selectedType == TransactionType.TRANSFER) {
                Column {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "কোন ওয়ালেটে (প্রাপক)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    WalletSelectorRow(
                        selectedWalletId = selectedToWalletId,
                        onSelect = { id ->
                            selectedToWalletId = id
                            walletError = null
                        },
                        tagPrefix = "to_wallet"
                    )
                }
            }

            if (walletError != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = walletError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Category Selection
            Text(
                text = "খাত / ক্যাটাগরি",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TransactionCategories.forType(selectedType).forEach { cat ->
                    val isSelected = selectedCategory == cat.nameBn
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat.nameBn },
                        label = { Text(cat.nameBn) },
                        leadingIcon = {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.Check else categoryIcon(cat.nameBn),
                                contentDescription = cat.nameBn,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = cat.color.copy(alpha = 0.16f),
                            selectedLabelColor = cat.color,
                            selectedLeadingIconColor = cat.color
                        ),
                        modifier = Modifier.testTag("category_chip_${cat.nameBn}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Date Picker row
            Text(
                text = "তারিখ",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedCard(
                onClick = { showDatePicker = true },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("date_picker_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = "তারিখ নির্বাচন",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = BengaliFormat.formatBengaliDate(selectedDateMillis),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Short Note
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("নোট / বিবরণ (ঐচ্ছিক)") },
                placeholder = { Text("যেমন: দুপুরের খাবার, বাসা ভাড়া...") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("note_input")
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Save Button
            Button(
                onClick = {
                    val parsed = BengaliFormat.parseAmount(amountText)
                    if (parsed == null || parsed <= 0.0) {
                        amountError = "সঠিক টাকার পরিমাণ লিখুন (০ এর বেশি)"
                        return@Button
                    }
                    if (selectedType == TransactionType.TRANSFER && selectedWalletId == selectedToWalletId) {
                        walletError = "প্রেরক ও প্রাপক ওয়ালেট ভিন্ন হতে হবে"
                        return@Button
                    }
                    onSave(
                        existingTransaction?.id,
                        selectedType,
                        parsed,
                        selectedWalletId,
                        if (selectedType == TransactionType.TRANSFER) selectedToWalletId else null,
                        selectedCategory,
                        selectedDateMillis,
                        noteText
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = activeAccent),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_transaction_button")
            ) {
                Text(
                    text = if (existingTransaction != null) "আপডেট করুন" else "সংরক্ষণ করুন",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { selectedDateMillis = it }
                        showDatePicker = false
                    }
                ) {
                    Text("ঠিক আছে")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("বাতিল")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun WalletSelectorRow(
    selectedWalletId: String,
    onSelect: (String) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        WalletType.entries.forEach { wallet ->
            val isSelected = selectedWalletId == wallet.id
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) wallet.brandColor else MaterialTheme.colorScheme.surfaceVariant,
                border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .testTag("${tagPrefix}_${wallet.id}")
                    .clickable { onSelect(wallet.id) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = walletIcon(wallet),
                        contentDescription = wallet.nameBn,
                        tint = if (isSelected) Color.White else wallet.brandColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = wallet.nameBn,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
