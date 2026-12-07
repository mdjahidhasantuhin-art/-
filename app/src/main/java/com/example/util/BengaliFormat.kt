package com.example.util

import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

object BengaliFormat {
    private val bnDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val bnMonths = listOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    private val bnMonthsShort = listOf(
        "জানু", "ফেব", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bnDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toEnglishDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = bnDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0'.code + idx).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseAmount(raw: String): Double? {
        val normalized = toEnglishDigits(raw.trim())
            .replace(",", "")
            .replace("৳", "")
            .trim()
        return normalized.toDoubleOrNull()
    }

    fun formatTaka(
        amount: Double,
        hidden: Boolean = false,
        withPrefixSign: String = ""
    ): String {
        if (hidden) return "৳ •••••"
        val isNegative = amount < -0.004
        val absValue = abs(amount)
        val roundedCents = (absValue * 100.0).roundToLong()
        val wholePart = roundedCents / 100
        val fracPart = (roundedCents % 100).toInt()

        val grouped = formatBangladeshiGrouping(wholePart)
        val numberStr = if (fracPart > 0) {
            val fracStr = String.format(Locale.US, "%02d", fracPart)
            "$grouped.$fracStr"
        } else {
            grouped
        }

        val bnNumber = toBengaliDigits(numberStr)
        val sign = when {
            isNegative -> "-"
            withPrefixSign.isNotEmpty() -> withPrefixSign
            else -> ""
        }
        return if (sign.isNotEmpty()) "$sign ৳ $bnNumber" else "৳ $bnNumber"
    }

    fun formatPlainNumber(amount: Double): String {
        val roundedCents = (abs(amount) * 100.0).roundToLong()
        val wholePart = roundedCents / 100
        val fracPart = (roundedCents % 100).toInt()
        val grouped = formatBangladeshiGrouping(wholePart)
        val str = if (fracPart > 0) "$grouped.${String.format(Locale.US, "%02d", fracPart)}" else grouped
        return toBengaliDigits(str)
    }

    private fun formatBangladeshiGrouping(value: Long): String {
        val s = value.toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        val remaining = s.dropLast(3)
        val sb = StringBuilder()
        var count = 0
        for (i in remaining.length - 1 downTo 0) {
            sb.append(remaining[i])
            count++
            if (count == 2 && i != 0) {
                sb.append(',')
                count = 0
            }
        }
        return sb.reverse().toString() + "," + lastThree
    }

    fun formatBengaliDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = toBengaliDigits(cal.get(Calendar.DAY_OF_MONTH).toString())
        val month = bnMonths[cal.get(Calendar.MONTH)]
        val year = toBengaliDigits(cal.get(Calendar.YEAR).toString())
        return "$day $month, $year"
    }

    fun formatShortBengaliDate(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = toBengaliDigits(cal.get(Calendar.DAY_OF_MONTH).toString())
        val month = bnMonthsShort[cal.get(Calendar.MONTH)]
        return "$day $month"
    }

    fun formatBengaliMonthYear(year: Int, monthZeroBased: Int): String {
        val monthName = bnMonths[monthZeroBased.coerceIn(0, 11)]
        val yr = toBengaliDigits(year.toString())
        return "$monthName, $yr"
    }

    fun shortMonthName(monthZeroBased: Int): String {
        return bnMonthsShort[monthZeroBased.coerceIn(0, 11)]
    }
}
