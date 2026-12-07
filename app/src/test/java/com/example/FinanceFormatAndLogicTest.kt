package com.example

import com.example.util.BengaliFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceFormatAndLogicTest {
    @Test
    fun parseAmount_handlesEnglishAndBengaliDigits() {
        assertEquals(1500.0, BengaliFormat.parseAmount("1500") ?: 0.0, 0.001)
        assertEquals(1500.0, BengaliFormat.parseAmount("১৫০০") ?: 0.0, 0.001)
        assertEquals(250.5, BengaliFormat.parseAmount("২৫০.৫") ?: 0.0, 0.001)
    }

    @Test
    fun formatTaka_formatsBangladeshiGroupingWithBengaliDigits() {
        assertEquals("৳ ১,২৫,৪৫০", BengaliFormat.formatTaka(125450.0))
        assertEquals("৳ ০", BengaliFormat.formatTaka(0.0))
        assertEquals("৳ •••••", BengaliFormat.formatTaka(5000.0, hidden = true))
    }
}
