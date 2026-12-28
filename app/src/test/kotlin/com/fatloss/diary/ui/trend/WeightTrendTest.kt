package com.fatloss.diary.ui.trend

import com.fatloss.diary.domain.model.DiaryDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class WeightTrendTest {

    private fun day(date: String, weightKg: Double? = null, weightTime: String? = null) =
        DiaryDay(date = LocalDate.parse(date), weightKg = weightKg, weightTime = weightTime)

    @Test
    fun `seven day range uses today and the previous six days`() {
        val today = LocalDate.parse("2026-12-28")
        val trend = buildWeightTrend(
            listOf(
                day("2026-12-21", 81.0),
                day("2026-12-22", 80.0),
                day("2026-12-23", 79.8),
                day("2026-12-24"),
                day("2026-12-28", 79.5),
                day("2026-12-29", 70.0),
            ),
            TrendRange.WEEK,
            today,
        )

        assertEquals(LocalDate.parse("2026-12-22"), trend.startDate)
        assertEquals(today, trend.endDate)
        assertEquals(
            listOf("2026-12-22", "2026-12-23", "2026-12-28"),
            trend.points.map { it.date.toString() },
        )
        assertEquals(-0.5, trend.changeKg!!, 0.0001)
    }

    @Test
    fun `thirty day range starts twenty nine days before today`() {
        val today = LocalDate.parse("2026-12-28")
        val trend = buildWeightTrend(
            listOf(
                day("2026-11-28", 81.0),
                day("2026-11-29", 80.5),
                day("2026-12-28", 79.5),
            ),
            TrendRange.MONTH,
            today,
        )

        assertEquals(LocalDate.parse("2026-11-29"), trend.startDate)
        assertEquals(today, trend.endDate)
        assertEquals(2, trend.points.size)
        assertEquals(
            listOf("2026-11-29", "2026-12-28"),
            trend.points.map { it.date.toString() },
        )
    }

    @Test
    fun `all range uses first and last weigh in and ignores future days`() {
        val today = LocalDate.parse("2026-12-28")
        val trend = buildWeightTrend(
            listOf(
                day("2026-12-29", 70.0),
                day("2026-05-10", 80.0),
                day("2026-12-13", 79.0),
            ),
            TrendRange.ALL,
            today,
        )

        assertEquals(LocalDate.parse("2026-05-10"), trend.startDate)
        assertEquals(LocalDate.parse("2026-12-13"), trend.endDate)
        assertEquals(2, trend.points.size)
        assertEquals(-1.0, trend.changeKg!!, 0.0001)
    }

    @Test
    fun `empty and single point ranges have no change`() {
        val today = LocalDate.parse("2026-12-28")
        val empty = buildWeightTrend(emptyList(), TrendRange.ALL, today)
        assertTrue(empty.points.isEmpty())
        assertNull(empty.changeKg)
        assertEquals(today, empty.startDate)
        assertEquals(today, empty.endDate)

        val single = buildWeightTrend(
            listOf(day("2026-12-20", 80.0)),
            TrendRange.MONTH,
            today,
        )
        assertEquals(1, single.points.size)
        assertNull(single.changeKg)
    }

    @Test
    fun `point detail includes weigh time and the previous weigh in`() {
        val detail = buildPointDetail(
            listOf(
                day("2026-12-10", 80.0, "07:30"),
                day("2026-12-11", null, "08:00"),
                day("2026-12-12", 79.5),
                day("2026-12-13", 79.8, "08:15"),
            ),
            LocalDate.parse("2026-12-13"),
            LocalDate.parse("2026-12-28"),
        )!!

        assertEquals(LocalDate.parse("2026-12-13"), detail.date)
        assertEquals(79.8, detail.weightKg, 0.0001)
        assertEquals("08:15", detail.weightTime)
        assertEquals(LocalDate.parse("2026-12-12"), detail.previousDate)
        assertEquals(0.3, detail.changeKg!!, 0.0001)
    }

    @Test
    fun `point detail needs a weight and first weigh has no previous change`() {
        val today = LocalDate.parse("2026-12-28")
        val days = listOf(
            day("2026-12-10", null, "07:30"),
            day("2026-12-11", 80.0),
        )

        assertNull(buildPointDetail(days, LocalDate.parse("2026-12-10"), today))
        val first = buildPointDetail(days, LocalDate.parse("2026-12-11"), today)!!
        assertNull(first.previousDate)
        assertNull(first.weightTime)
        assertNull(first.changeKg)
    }
}
