package com.fatloss.diary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 进度计算的边界比看起来多：除零、超额完成、目标非法、还没记录。
 * 这些算错了界面就会显示 115% 或 NaN，所以全部钉住。
 */
class GoalProgressTest {

    private val monday = LocalDate.of(2026, 1, 5)

    private fun progress(
        start: Double = 82.0,
        goal: Double = 75.0,
        current: Double? = 78.5,
        startDate: LocalDate = monday,
        targetDate: LocalDate = monday.plusDays(70),
        today: LocalDate = monday.plusDays(35),
    ) = GoalProgress(
        startWeightKg = start,
        goalWeightKg = goal,
        currentWeightKg = current,
        startDate = startDate,
        targetDate = targetDate,
        today = today,
    )

    @Test
    fun `half way in both weight and time is on track`() {
        val p = progress(current = 78.5, today = monday.plusDays(35))
        assertEquals(0.5f, p.weightFraction, 0.001f)
        assertEquals(0.5f, p.timeFraction, 0.001f)
        assertEquals(PaceStatus.ON_TRACK, p.status)
    }

    @Test
    fun `lost more than time elapsed is ahead`() {
        val p = progress(current = 76.0, today = monday.plusDays(35))
        assertTrue(p.weightFraction > p.timeFraction)
        assertEquals(PaceStatus.AHEAD, p.status)
    }

    @Test
    fun `lost less than time elapsed is behind`() {
        val p = progress(current = 80.0, today = monday.plusDays(35))
        assertTrue(p.weightFraction < p.timeFraction)
        assertEquals(PaceStatus.BEHIND, p.status)
    }

    @Test
    fun `reaching the goal caps the fraction at one and reports achieved`() {
        val p = progress(current = 74.0)
        assertEquals(1f, p.weightFraction, 0.0001f)
        assertEquals(0.0, p.remainingKg!!, 0.0001)
        assertEquals(PaceStatus.ACHIEVED, p.status)
    }

    @Test
    fun `gaining weight never shows a negative fraction`() {
        val p = progress(current = 85.0)
        assertEquals(0f, p.weightFraction, 0.0001f)
        assertTrue(p.lostKg!! < 0)
        assertEquals(PaceStatus.BEHIND, p.status)
    }

    @Test
    fun `start equal to goal does not divide by zero`() {
        val p = progress(start = 80.0, goal = 80.0, current = 80.0)
        assertFalse(p.isValid)
        assertEquals(0f, p.weightFraction, 0.0001f)
        assertEquals(PaceStatus.UNKNOWN, p.status)
    }

    @Test
    fun `goal heavier than start is rejected`() {
        val p = progress(start = 75.0, goal = 82.0)
        assertFalse(p.isValid)
        assertEquals(PaceStatus.UNKNOWN, p.status)
    }

    @Test
    fun `no weight recorded yet yields unknown status and zero fraction`() {
        val p = progress(current = null)
        assertNull(p.lostKg)
        assertNull(p.remainingKg)
        assertEquals(0f, p.weightFraction, 0.0001f)
        assertEquals(PaceStatus.UNKNOWN, p.status)
    }

    @Test
    fun `time fraction clamps before the start date`() {
        val p = progress(today = monday.minusDays(10))
        assertEquals(0f, p.timeFraction, 0.0001f)
    }

    @Test
    fun `time fraction clamps after the target date and marks behind`() {
        val p = progress(current = 79.0, today = monday.plusDays(120))
        assertEquals(1f, p.timeFraction, 0.0001f)
        assertEquals(0, p.remainingDays)
        assertEquals(PaceStatus.BEHIND, p.status)
    }

    @Test
    fun `zero length goal period is handled`() {
        val p = progress(startDate = monday, targetDate = monday, today = monday)
        assertEquals(1f, p.timeFraction, 0.0001f)
    }

    @Test
    fun `remaining days counts down`() {
        val p = progress(today = monday.plusDays(60))
        assertEquals(10, p.remainingDays)
    }
}
