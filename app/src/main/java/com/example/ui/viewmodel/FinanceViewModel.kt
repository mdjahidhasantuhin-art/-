package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.TransactionEntity
import com.example.data.model.TransactionCategories
import com.example.data.model.TransactionType
import com.example.data.model.WalletBalance
import com.example.data.model.WalletType
import com.example.data.repository.FinanceRepository
import com.example.util.BengaliFormat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar

enum class DateFilterOption(val labelBn: String) {
    ALL("সব সময়"),
    TODAY("আজ"),
    THIS_WEEK("এই সপ্তাহ"),
    THIS_MONTH("এই মাস"),
    CUSTOM("নির্দিষ্ট তারিখ")
}

data class MonthlyBarData(
    val monthLabel: String,
    val year: Int,
    val monthZeroBased: Int,
    val income: Double,
    val expense: Double
)

data class CategoryBreakdown(
    val category: String,
    val amount: Double,
    val percentage: Float
)

data class TransactionFilterState(
    val searchQuery: String = "",
    val selectedType: TransactionType? = null,
    val selectedWalletId: String? = null,
    val dateFilter: DateFilterOption = DateFilterOption.ALL,
    val customStartMillis: Long? = null,
    val customEndMillis: Long? = null
)

data class FinanceUiState(
    val wallets: List<WalletBalance> = emptyList(),
    val totalNetBalance: Double = 0.0,
    val currentMonthIncome: Double = 0.0,
    val currentMonthExpense: Double = 0.0,
    val allTransactions: List<TransactionEntity> = emptyList(),
    val filteredTransactions: List<TransactionEntity> = emptyList(),
    val filterState: TransactionFilterState = TransactionFilterState(),
    val isBalanceHidden: Boolean = false,
    val analyticsYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val analyticsMonth: Int = Calendar.getInstance().get(Calendar.MONTH),
    val monthlyAnalyticsIncome: Double = 0.0,
    val monthlyAnalyticsExpense: Double = 0.0,
    val categoryBreakdowns: List<CategoryBreakdown> = emptyList(),
    val sixMonthComparison: List<MonthlyBarData> = emptyList(),
    val isLoading: Boolean = true
)

class FinanceViewModel(
    private val repository: FinanceRepository
) : ViewModel() {

    private val _filterState = MutableStateFlow(TransactionFilterState())
    private val _isBalanceHidden = MutableStateFlow(false)
    private val _analyticsPeriod = MutableStateFlow(
        Calendar.getInstance().let {
            it.get(Calendar.YEAR) to it.get(Calendar.MONTH)
        }
    )

    init {
        viewModelScope.launch {
            repository.ensureWalletsSeeded()
        }
    }

    val uiState: StateFlow<FinanceUiState> = combine(
        repository.walletsWithBalances,
        repository.allTransactions,
        _filterState,
        _isBalanceHidden,
        _analyticsPeriod
    ) { wallets, transactions, filter, hidden, period ->
        val totalBalance = wallets.sumOf { it.currentBalance }
        val totalMonthIncome = wallets.sumOf { it.monthlyIncome }
        val totalMonthExpense = wallets.sumOf { it.monthlyExpense }

        val filtered = applyFilters(transactions, filter)

        val (selectedYear, selectedMonth) = period
        var periodIncome = 0.0
        var periodExpense = 0.0
        val categoryTotals = mutableMapOf<String, Double>()

        transactions.forEach { tx ->
            val cal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
            if (cal.get(Calendar.YEAR) == selectedYear && cal.get(Calendar.MONTH) == selectedMonth) {
                when (TransactionType.fromValue(tx.type)) {
                    TransactionType.INCOME -> periodIncome += tx.amount
                    TransactionType.EXPENSE -> {
                        periodExpense += tx.amount
                        categoryTotals[tx.category] = (categoryTotals[tx.category] ?: 0.0) + tx.amount
                    }
                    TransactionType.TRANSFER -> Unit
                }
            }
        }

        val breakdowns = categoryTotals.entries
            .sortedByDescending { it.value }
            .map { (cat, amt) ->
                CategoryBreakdown(
                    category = cat,
                    amount = amt,
                    percentage = if (periodExpense > 0) (amt / periodExpense * 100.0).toFloat() else 0f
                )
            }

        val sixMonths = computeSixMonthBars(transactions, selectedYear, selectedMonth)

        FinanceUiState(
            wallets = wallets,
            totalNetBalance = totalBalance,
            currentMonthIncome = totalMonthIncome,
            currentMonthExpense = totalMonthExpense,
            allTransactions = transactions,
            filteredTransactions = filtered,
            filterState = filter,
            isBalanceHidden = hidden,
            analyticsYear = selectedYear,
            analyticsMonth = selectedMonth,
            monthlyAnalyticsIncome = periodIncome,
            monthlyAnalyticsExpense = periodExpense,
            categoryBreakdowns = breakdowns,
            sixMonthComparison = sixMonths,
            isLoading = false
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FinanceUiState()
    )

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    fun clearToast() {
        _toastMessage.value = null
    }

    fun toggleBalanceVisibility() {
        _isBalanceHidden.update { !it }
    }

    fun setSearchQuery(query: String) {
        _filterState.update { it.copy(searchQuery = query) }
    }

    fun setTypeFilter(type: TransactionType?) {
        _filterState.update { it.copy(selectedType = type) }
    }

    fun setWalletFilter(walletId: String?) {
        _filterState.update { it.copy(selectedWalletId = walletId) }
    }

    fun setDateFilter(option: DateFilterOption) {
        _filterState.update { it.copy(dateFilter = option) }
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        _filterState.update {
            it.copy(
                dateFilter = DateFilterOption.CUSTOM,
                customStartMillis = startMillis,
                customEndMillis = endMillis
            )
        }
    }

    fun resetFilters() {
        _filterState.value = TransactionFilterState()
    }

    fun shiftAnalyticsMonth(delta: Int) {
        _analyticsPeriod.update { (year, month) ->
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, delta)
            }
            cal.get(Calendar.YEAR) to cal.get(Calendar.MONTH)
        }
    }

    fun saveTransaction(
        existingId: Long?,
        type: TransactionType,
        amount: Double,
        walletId: String,
        toWalletId: String?,
        category: String,
        dateMillis: Long,
        note: String
    ) {
        viewModelScope.launch {
            val cleanCategory = category.ifBlank {
                TransactionCategories.forType(type).first().nameBn
            }
            val entity = TransactionEntity(
                id = existingId ?: 0L,
                type = type.value,
                amount = amount,
                walletId = walletId,
                toWalletId = if (type == TransactionType.TRANSFER) toWalletId else null,
                category = cleanCategory,
                dateMillis = dateMillis,
                note = note.trim(),
                createdAt = System.currentTimeMillis()
            )
            if (existingId != null && existingId > 0L) {
                repository.updateTransaction(entity)
                _toastMessage.value = "লেনদেন আপডেট করা হয়েছে"
            } else {
                repository.addTransaction(entity)
                _toastMessage.value = "নতুন লেনদেন সংরক্ষিত হয়েছে"
            }
        }
    }

    fun deleteTransaction(id: Long) {
        viewModelScope.launch {
            repository.deleteTransaction(id)
            _toastMessage.value = "লেনদেন মুছে ফেলা হয়েছে"
        }
    }

    fun updateWalletInitialBalance(walletId: String, amount: Double) {
        viewModelScope.launch {
            repository.updateWalletInitialBalance(walletId, amount)
            _toastMessage.value = "${WalletType.fromId(walletId).nameBn} এর প্রাথমিক ব্যালেন্স আপডেট হয়েছে"
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            repository.resetAllData()
            _toastMessage.value = "সকল ডেটা রিসেট করা হয়েছে"
        }
    }

    suspend fun generateCsvContent(): String = repository.exportCsv()

    suspend fun generateJsonContent(): String = repository.exportJson()

    fun restoreFromJson(jsonString: String) {
        viewModelScope.launch {
            val result = repository.importJson(jsonString)
            result.onSuccess { count ->
                _toastMessage.value = "${BengaliFormat.toBengaliDigits(count.toString())}টি লেনদেন সফলভাবে রিস্টোর হয়েছে"
            }.onFailure {
                _toastMessage.value = "ব্যাকআপ ফাইলটি সঠিক নয় বা পড়া যায়নি"
            }
        }
    }

    fun notifyMessage(message: String) {
        _toastMessage.value = message
    }

    private fun applyFilters(
        transactions: List<TransactionEntity>,
        filter: TransactionFilterState
    ): List<TransactionEntity> {
        val now = Calendar.getInstance()
        val startOfToday = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        val startOfWeek = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_YEAR, -6)
        }.timeInMillis

        val currentMonth = now.get(Calendar.MONTH)
        val currentYear = now.get(Calendar.YEAR)

        val query = filter.searchQuery.trim().lowercase()

        return transactions.filter { tx ->
            val matchesType = filter.selectedType == null ||
                tx.type == filter.selectedType.value

            val matchesWallet = filter.selectedWalletId == null ||
                tx.walletId == filter.selectedWalletId ||
                tx.toWalletId == filter.selectedWalletId

            val matchesDate = when (filter.dateFilter) {
                DateFilterOption.ALL -> true
                DateFilterOption.TODAY -> tx.dateMillis >= startOfToday
                DateFilterOption.THIS_WEEK -> tx.dateMillis >= startOfWeek
                DateFilterOption.THIS_MONTH -> {
                    val txCal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                    txCal.get(Calendar.MONTH) == currentMonth && txCal.get(Calendar.YEAR) == currentYear
                }
                DateFilterOption.CUSTOM -> {
                    val s = filter.customStartMillis
                    val e = filter.customEndMillis
                    if (s != null && e != null) {
                        tx.dateMillis in s..(e + 86_399_999L)
                    } else true
                }
            }

            val matchesQuery = if (query.isEmpty()) {
                true
            } else {
                val fromWalletBn = WalletType.fromId(tx.walletId).nameBn
                val toWalletBn = tx.toWalletId?.let { WalletType.fromId(it).nameBn } ?: ""
                val typeBn = TransactionType.fromValue(tx.type).labelBn
                tx.note.lowercase().contains(query) ||
                    tx.category.lowercase().contains(query) ||
                    fromWalletBn.lowercase().contains(query) ||
                    toWalletBn.lowercase().contains(query) ||
                    typeBn.lowercase().contains(query)
            }

            matchesType && matchesWallet && matchesDate && matchesQuery
        }
    }

    private fun computeSixMonthBars(
        transactions: List<TransactionEntity>,
        anchorYear: Int,
        anchorMonth: Int
    ): List<MonthlyBarData> {
        val result = mutableListOf<MonthlyBarData>()
        for (offset in -5..0) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.YEAR, anchorYear)
                set(Calendar.MONTH, anchorMonth)
                set(Calendar.DAY_OF_MONTH, 1)
                add(Calendar.MONTH, offset)
            }
            val yr = cal.get(Calendar.YEAR)
            val mo = cal.get(Calendar.MONTH)

            var inc = 0.0
            var exp = 0.0
            transactions.forEach { tx ->
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                if (txCal.get(Calendar.YEAR) == yr && txCal.get(Calendar.MONTH) == mo) {
                    when (TransactionType.fromValue(tx.type)) {
                        TransactionType.INCOME -> inc += tx.amount
                        TransactionType.EXPENSE -> exp += tx.amount
                        TransactionType.TRANSFER -> Unit
                    }
                }
            }

            result.add(
                MonthlyBarData(
                    monthLabel = BengaliFormat.shortMonthName(mo),
                    year = yr,
                    monthZeroBased = mo,
                    income = inc,
                    expense = exp
                )
            )
        }
        return result
    }

    class Factory(private val repository: FinanceRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return FinanceViewModel(repository) as T
        }
    }
}
