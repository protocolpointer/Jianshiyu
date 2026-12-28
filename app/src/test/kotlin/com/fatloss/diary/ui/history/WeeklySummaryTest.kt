package com.fatloss.diary.ui.history

import com.fatloss.diary.domain.model.DiaryDay
import com.fatloss.diary.domain.model.WeightUnit
import com.fatloss.diary.ui.common.formatWeightChange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WeeklySummaryTest {

    private fun item(
        date: String,
        weightKg: Double? = null,
        intakeKcal: Int? = null,
        burnedKcal: Int? = null,
        deficitKcal: Int? = null,
        exerciseKcal: Int? = null,
    ) = HistoryItem(
        day = DiaryDay(
            date = LocalDate.parse(date),
            weightKg = weightKg,
            breakfastKcal = intakeKcal,
            exerciseKcal = exerciseKcal,
        ),
        tdeeKcal = burnedKcal,
        burnedKcal = burnedKcal,
        deficitKcal = deficitKcal,
    )

    @Test
    fun `summarizes one week and ignores days outside it`() {
        val weekStart = LocalDate.parse("2026-12-07")
        val summary = summarizeWeek(
            listOf(
                item("2026-12-06", weightKg = 85.0, intakeKcal = 3000, deficitKcal = 1000),
                item("2026-12-07", weightKg = 80.0, intakeKcal = 2000, burnedKcal = 2400, deficitKcal = 400),
                item(
                    "2026-12-09",
                    weightKg = 79.5,
                    intakeKcal = 1800,
                    burnedKcal = 2250,
                    deficitKcal = 700,
                    exerciseKcal = 250,
                ),
                item(
                    "2026-12-13",
                    weightKg = 79.8,
                    burnedKcal = null,
                    exerciseKcal = 300,
                ),
                item("2026-12-14", weightKg = 70.0, intakeKcal = 1000, deficitKcal = 1000),
            ),
            weekStart,
        )

        assertEquals(3, summary.recordedDays)
        assertEquals(3, summary.weighedDays)
        assertEquals(-0.2, summary.weightChangeKg!!, 0.0001)
        assertEquals(2, summary.intakeDays)
        assertEquals(1900, summary.averageIntakeKcal)
        assertEquals(0, summary.lowIntakeDays)
        assertEquals(2, summary.deficitDays)
        assertEquals(550, summary.averageDeficitKcal)
        assertEquals(550, summary.exerciseBurnKcal)
        assertEquals(2, summary.exerciseDays)
    }

    @Test
    fun `weight change and averages stay empty without enough data`() {
        val summary = summarizeWeek(
            listOf(
                item("2026-12-08", weightKg = 80.0),
                item("2026-12-09", intakeKcal = 1200, deficitKcal = null),
            ),
            LocalDate.parse("2026-12-07"),
        )

        assertEquals(2, summary.recordedDays)
        assertEquals(1, summary.weighedDays)
        assertNull(summary.weightChangeKg)
        assertEquals(1, summary.intakeDays)
        assertEquals(1200, summary.averageIntakeKcal)
        assertEquals(0, summary.deficitDays)
        assertNull(summary.averageDeficitKcal)
    }

    @Test
    fun `empty week has zero counts and no averages`() {
        val summary = summarizeWeek(emptyList(), LocalDate.parse("2026-12-07"))

        assertEquals(0, summary.recordedDays)
        assertEquals(0, summary.weighedDays)
        assertNull(summary.weightChangeKg)
        assertNull(summary.averageIntakeKcal)
        assertNull(summary.averageDeficitKcal)
        assertEquals(0, summary.exerciseBurnKcal)
    }

    @Test
    fun `low intake days are counted for the warning`() {
        val summary = summarizeWeek(
            listOf(
                item("2026-12-08", intakeKcal = 100),
                item("2026-12-09", intakeKcal = 1200),
            ),
            LocalDate.parse("2026-12-07"),
        )

        assertEquals(2, summary.intakeDays)
        assertEquals(1, summary.lowIntakeDays)
    }

    @Test
    fun `week starts on monday`() {
        assertEquals(LocalDate.parse("2026-12-07"), weekStartOf(LocalDate.parse("2026-12-07")))
        assertEquals(LocalDate.parse("2026-12-07"), weekStartOf(LocalDate.parse("2026-12-13")))
        assertEquals(LocalDate.parse("2026-12-28"), weekStartOf(LocalDate.parse("2026-12-31")))
    }

    @Test
    fun `weight change is formatted in the selected unit with a sign`() {
        assertEquals("-0.2 kg", formatWeightChange(-0.2, WeightUnit.KG))
        assertEquals("+0.4 斤", formatWeightChange(0.2, WeightUnit.JIN))
        assertEquals("0.0 kg", formatWeightChange(0.0, WeightUnit.KG))
        assertEquals("—", formatWeightChange(null, WeightUnit.KG))
    }

    @Test
    fun `week range label adds year only when needed`() {
        val today = LocalDate.parse("2026-12-28")
        assertEquals("12月7日–12月13日", weekRangeLabel(LocalDate.parse("2026-12-07"), today))
        assertEquals(
            "2026年12月28日–2027年1月3日",
            weekRangeLabel(LocalDate.parse("2026-12-28"), today),
        )
        assertEquals(
            "2025年12月8日–12月14日",
            weekRangeLabel(LocalDate.parse("2025-12-08"), today),
        )
    }
}
