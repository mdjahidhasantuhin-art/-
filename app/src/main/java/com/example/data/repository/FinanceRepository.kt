package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.AppDatabase
import com.example.data.local.TransactionDao
import com.example.data.local.TransactionEntity
import com.example.data.local.WalletDao
import com.example.data.local.WalletEntity
import com.example.data.model.TransactionType
import com.example.data.model.WalletBalance
import com.example.data.model.WalletType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class FinanceRepository(
    private val database: AppDatabase,
    private val walletDao: WalletDao = database.walletDao(),
    private val transactionDao: TransactionDao = database.transactionDao()
) {
    val allTransactions: Flow<List<TransactionEntity>> = transactionDao.observeAllTransactions()

    val walletsWithBalances: Flow<List<WalletBalance>> = combine(
        walletDao.observeWallets(),
        transactionDao.observeAllTransactions()
    ) { walletEntities, transactions ->
        val effectiveWallets = if (walletEntities.isEmpty()) {
            AppDatabase.defaultWallets()
        } else {
            walletEntities
        }

        val cal = Calendar.getInstance()
        val currentMonth = cal.get(Calendar.MONTH)
        val currentYear = cal.get(Calendar.YEAR)

        effectiveWallets.map { entity ->
            val walletType = WalletType.fromId(entity.id)
            var balance = entity.initialBalance
            var monthInc = 0.0
            var monthExp = 0.0

            transactions.forEach { tx ->
                val txCal = Calendar.getInstance().apply { timeInMillis = tx.dateMillis }
                val isCurrentMonth = txCal.get(Calendar.MONTH) == currentMonth &&
                    txCal.get(Calendar.YEAR) == currentYear

                when (TransactionType.fromValue(tx.type)) {
                    TransactionType.INCOME -> {
                        if (tx.walletId == entity.id) {
                            balance += tx.amount
                            if (isCurrentMonth) monthInc += tx.amount
                        }
                    }
                    TransactionType.EXPENSE -> {
                        if (tx.walletId == entity.id) {
                            balance -= tx.amount
                            if (isCurrentMonth) monthExp += tx.amount
                        }
                    }
                    TransactionType.TRANSFER -> {
                        if (tx.walletId == entity.id) {
                            balance -= tx.amount
                        }
                        if (tx.toWalletId == entity.id) {
                            balance += tx.amount
                        }
                    }
                }
            }

            WalletBalance(
                walletType = walletType,
                initialBalance = entity.initialBalance,
                currentBalance = balance,
                monthlyIncome = monthInc,
                monthlyExpense = monthExp
            )
        }
    }

    suspend fun ensureWalletsSeeded() {
        if (walletDao.getWalletCount() == 0) {
            walletDao.insertAll(AppDatabase.defaultWallets())
        }
    }

    suspend fun addTransaction(transaction: TransactionEntity) {
        ensureWalletsSeeded()
        transactionDao.insert(transaction)
    }

    suspend fun updateTransaction(transaction: TransactionEntity) {
        transactionDao.update(transaction)
    }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.deleteById(id)
    }

    suspend fun updateWalletInitialBalance(walletId: String, amount: Double) {
        ensureWalletsSeeded()
        walletDao.updateInitialBalance(walletId, amount)
    }

    suspend fun resetAllData() {
        database.withTransaction {
            transactionDao.deleteAll()
            walletDao.resetAllInitialBalances()
        }
    }

    suspend fun exportCsv(): String {
        val transactions = transactionDao.getAllTransactionsOnce()
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel renders Bengali text correctly
        sb.append('\uFEFF')
        sb.appendLine("ID,তারিখ,ধরন,ওয়ালেট,প্রাপক ওয়ালেট,খাত,পরিমাণ (টাকা),নোট")
        transactions.forEach { tx ->
            val typeBn = TransactionType.fromValue(tx.type).labelBn
            val fromWallet = WalletType.fromId(tx.walletId).nameBn
            val toWallet = tx.toWalletId?.let { WalletType.fromId(it).nameBn } ?: ""
            val dateStr = dateFormat.format(Date(tx.dateMillis))
            sb.appendLine(
                listOf(
                    tx.id.toString(),
                    csvEscape(dateStr),
                    csvEscape(typeBn),
                    csvEscape(fromWallet),
                    csvEscape(toWallet),
                    csvEscape(tx.category),
                    String.format(Locale.US, "%.2f", tx.amount),
                    csvEscape(tx.note)
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    suspend fun exportJson(): String {
        val wallets = walletDao.getAllWalletsOnce().ifEmpty { AppDatabase.defaultWallets() }
        val transactions = transactionDao.getAllTransactionsOnce()

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val walletsArray = JSONArray()
        wallets.forEach { w ->
            walletsArray.put(
                JSONObject().apply {
                    put("id", w.id)
                    put("nameBn", w.nameBn)
                    put("initialBalance", w.initialBalance)
                    put("sortOrder", w.sortOrder)
                }
            )
        }
        root.put("wallets", walletsArray)

        val txArray = JSONArray()
        transactions.forEach { tx ->
            txArray.put(
                JSONObject().apply {
                    put("type", tx.type)
                    put("amount", tx.amount)
                    put("walletId", tx.walletId)
                    put("toWalletId", tx.toWalletId ?: JSONObject.NULL)
                    put("category", tx.category)
                    put("dateMillis", tx.dateMillis)
                    put("note", tx.note)
                    put("createdAt", tx.createdAt)
                }
            )
        }
        root.put("transactions", txArray)
        return root.toString(2)
    }

    suspend fun importJson(jsonString: String): Result<Int> {
        return runCatching {
            val root = JSONObject(jsonString)
            val walletsArray = root.optJSONArray("wallets")
            val txArray = root.getJSONArray("transactions")

            val parsedWallets = mutableListOf<WalletEntity>()
            if (walletsArray != null && walletsArray.length() > 0) {
                for (i in 0 until walletsArray.length()) {
                    val obj = walletsArray.getJSONObject(i)
                    val id = obj.getString("id")
                    val walletType = WalletType.fromId(id)
                    parsedWallets.add(
                        WalletEntity(
                            id = walletType.id,
                            nameBn = walletType.nameBn,
                            initialBalance = obj.optDouble("initialBalance", 0.0),
                            sortOrder = walletType.sortOrder
                        )
                    )
                }
            }
            // Ensure all 5 canonical wallets exist
            val walletMap = AppDatabase.defaultWallets().associateBy { it.id }.toMutableMap()
            parsedWallets.forEach { walletMap[it.id] = it }

            val parsedTx = mutableListOf<TransactionEntity>()
            for (i in 0 until txArray.length()) {
                val obj = txArray.getJSONObject(i)
                val toWallet = if (obj.isNull("toWalletId")) null else obj.optString("toWalletId")
                val amount = obj.getDouble("amount")
                if (amount > 0.0) {
                    parsedTx.add(
                        TransactionEntity(
                            type = TransactionType.fromValue(obj.getString("type")).value,
                            amount = amount,
                            walletId = WalletType.fromId(obj.getString("walletId")).id,
                            toWalletId = toWallet?.takeIf { it.isNotBlank() }?.let {
                                WalletType.fromId(it).id
                            },
                            category = obj.optString("category", "অন্যান্য"),
                            dateMillis = obj.optLong("dateMillis", System.currentTimeMillis()),
                            note = obj.optString("note", ""),
                            createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }

            database.withTransaction {
                transactionDao.deleteAll()
                walletDao.insertAll(walletMap.values.sortedBy { it.sortOrder })
                if (parsedTx.isNotEmpty()) {
                    transactionDao.insertAll(parsedTx)
                }
            }
            parsedTx.size
        }
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
