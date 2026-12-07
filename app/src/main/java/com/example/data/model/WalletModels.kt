package com.example.data.model

import androidx.compose.ui.graphics.Color

enum class WalletType(
    val id: String,
    val nameBn: String,
    val subtitleBn: String,
    val brandColor: Color,
    val secondaryColor: Color,
    val badgeBgColor: Color,
    val sortOrder: Int
) {
    CASH(
        id = "cash",
        nameBn = "ক্যাশ",
        subtitleBn = "হাতে নগদ টাকা",
        brandColor = Color(0xFF0F9D58),
        secondaryColor = Color(0xFF0B7A43),
        badgeBgColor = Color(0xFFE6F4EA),
        sortOrder = 0
    ),
    BKASH(
        id = "bkash",
        nameBn = "বিকাশ",
        subtitleBn = "বিকাশ একাউন্ট",
        brandColor = Color(0xFFE2136E),
        secondaryColor = Color(0xFFB80D58),
        badgeBgColor = Color(0xFFFCE4EE),
        sortOrder = 1
    ),
    NAGAD(
        id = "nagad",
        nameBn = "নগদ",
        subtitleBn = "নগদ একাউন্ট",
        brandColor = Color(0xFFF25C19),
        secondaryColor = Color(0xFFD63B14),
        badgeBgColor = Color(0xFFFFEDE5),
        sortOrder = 2
    ),
    ROCKET(
        id = "rocket",
        nameBn = "রকেট",
        subtitleBn = "রকেট মোবাইল ব্যাংকিং",
        brandColor = Color(0xFF8C3494),
        secondaryColor = Color(0xFF6A2170),
        badgeBgColor = Color(0xFFF4E8F6),
        sortOrder = 3
    ),
    BANK(
        id = "bank",
        nameBn = "ব্যাংক",
        subtitleBn = "ব্যাংক একাউন্ট",
        brandColor = Color(0xFF1565C0),
        secondaryColor = Color(0xFF0D47A1),
        badgeBgColor = Color(0xFFE3F2FD),
        sortOrder = 4
    );

    companion object {
        fun fromId(id: String): WalletType =
            entries.find { it.id == id } ?: CASH
    }
}

enum class TransactionType(val value: String, val labelBn: String) {
    INCOME("INCOME", "আয়"),
    EXPENSE("EXPENSE", "ব্যয়"),
    TRANSFER("TRANSFER", "ট্রান্সফার");

    companion object {
        fun fromValue(value: String): TransactionType =
            entries.find { it.value == value } ?: EXPENSE
    }
}

data class CategoryInfo(
    val nameBn: String,
    val color: Color
)

object TransactionCategories {
    val expenseCategories = listOf(
        CategoryInfo("খাবার", Color(0xFFFF6B6B)),
        CategoryInfo("বাজার", Color(0xFF10B981)),
        CategoryInfo("যাতায়াত", Color(0xFF3B82F6)),
        CategoryInfo("বিল", Color(0xFFF59E0B)),
        CategoryInfo("কেনাকাটা", Color(0xFFEC4899)),
        CategoryInfo("স্বাস্থ্য", Color(0xFF06B6D4)),
        CategoryInfo("শিক্ষা", Color(0xFF8B5CF6)),
        CategoryInfo("অন্যান্য", Color(0xFF64748B))
    )

    val incomeCategories = listOf(
        CategoryInfo("বেতন", Color(0xFF059669)),
        CategoryInfo("ব্যবসা", Color(0xFF0EA5E9)),
        CategoryInfo("ফ্রিল্যান্স", Color(0xFF6366F1)),
        CategoryInfo("উপহার", Color(0xFFF43F5E)),
        CategoryInfo("বোনাস", Color(0xFFD97706)),
        CategoryInfo("অন্যান্য", Color(0xFF64748B))
    )

    val transferCategories = listOf(
        CategoryInfo("ট্রান্সফার", Color(0xFF2563EB)),
        CategoryInfo("ক্যাশ ইন", Color(0xFF0D9488)),
        CategoryInfo("ক্যাশ আউট", Color(0xFF7C3AED)),
        CategoryInfo("ব্যাংক ট্রান্সফার", Color(0xFF1D4ED8))
    )

    fun colorFor(nameBn: String): Color {
        return (expenseCategories + incomeCategories + transferCategories)
            .find { it.nameBn == nameBn }?.color ?: Color(0xFF64748B)
    }

    fun forType(type: TransactionType): List<CategoryInfo> = when (type) {
        TransactionType.INCOME -> incomeCategories
        TransactionType.EXPENSE -> expenseCategories
        TransactionType.TRANSFER -> transferCategories
    }
}

data class WalletBalance(
    val walletType: WalletType,
    val initialBalance: Double,
    val currentBalance: Double,
    val monthlyIncome: Double,
    val monthlyExpense: Double
)
