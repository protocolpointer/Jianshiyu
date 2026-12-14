package com.fatloss.diary.ui.quotes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class QuotesTest {

    @Test
    fun `has 120 unique curated quotes`() {
        assertEquals(120, Quotes.all.size)
        assertEquals(Quotes.all.size, Quotes.all.toSet().size)
    }

    @Test
    fun `quotes stay concise and use full width punctuation`() {
        Quotes.all.forEach { quote ->
            assertTrue("长度超出显示范围: $quote", quote.length in 8..34)
            assertTrue("不应含半角标点: $quote", quote.none { it in ",.;:!?\"'()[]{}<>" })
            assertTrue("应含中文: $quote", quote.any { it in '\u4e00'..'\u9fff' })
        }
    }

    @Test
    fun `for date is stable and changes the next day`() {
        val date = LocalDate.of(2026, 12, 14)
        val quote = Quotes.forDate(date)
        assertEquals(quote, Quotes.forDate(date))
        assertTrue(quote in Quotes.all)
        assertNotEquals(quote, Quotes.forDate(date.plusDays(1)))
    }

    @Test
    fun `next walks the list and wraps around`() {
        val first = Quotes.all.first()
        assertEquals(Quotes.all[1], Quotes.next(first))
        assertEquals(first, Quotes.next(Quotes.all.last()))
        assertEquals(first, Quotes.next("不存在的语录"))
    }
}
