package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "wallets")
data class WalletEntity(
    @PrimaryKey val id: String,
    val nameBn: String,
    val initialBalance: Double = 0.0,
    val sortOrder: Int
)

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String, // "INCOME", "EXPENSE", "TRANSFER"
    val amount: Double,
    val walletId: String,
    val toWalletId: String? = null,
    val category: String,
    val dateMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
