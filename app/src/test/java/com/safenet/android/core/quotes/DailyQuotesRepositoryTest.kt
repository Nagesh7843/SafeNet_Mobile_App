package com.safenet.android.core.quotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyQuotesRepositoryTest {

    @Test
    fun `repository contains all 100 unique numbered quotes and lessons`() {
        val quotes = DailyQuotesRepository.allQuotes
        assertEquals(100, quotes.size)

        val numbers = quotes.map { it.number }
        assertEquals((1..100).toList(), numbers)

        for (item in quotes) {
            assertTrue("Category empty for quote ${item.number}", item.category.isNotBlank())
            assertTrue("Quote empty for quote ${item.number}", item.quote.isNotBlank())
            assertTrue("Lesson empty for quote ${item.number}", item.lesson.isNotBlank())
        }
    }

    @Test
    fun `epoch day lookup rotates across all 100 quotes`() {
        val day0 = DailyQuotesRepository.getQuoteForEpochDay(0)
        val day100 = DailyQuotesRepository.getQuoteForEpochDay(100)
        val day1 = DailyQuotesRepository.getQuoteForEpochDay(1)

        assertEquals(1, day0.number)
        assertEquals(1, day100.number)
        assertEquals(2, day1.number)
    }

    @Test
    fun `quote lookup by number clamps bounds cleanly`() {
        assertEquals(1, DailyQuotesRepository.getQuoteByNumber(0).number)
        assertEquals(42, DailyQuotesRepository.getQuoteByNumber(42).number)
        assertEquals(100, DailyQuotesRepository.getQuoteByNumber(150).number)
    }
}
