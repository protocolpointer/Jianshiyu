package com.fatloss.diary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EnergyTest {

    @Test
    fun `tdee multiplies bmr by the activity factor`() {
        assertEquals(2116, Energy.tdee(1763, ActivityLevel.SEDENTARY))   // 1763*1.2 = 2115.6
        assertEquals(2733, Energy.tdee(1763, ActivityLevel.MODERATE))    // *1.55 = 2732.65
        assertEquals(3350, Energy.tdee(1763, ActivityLevel.EXTREME))     // *1.9 = 3349.7
    }

    @Test
    fun `missing bmr or level yields null`() {
        assertNull(Energy.tdee(null, ActivityLevel.MODERATE))
        assertNull(Energy.tdee(1763, null))
    }

    @Test
    fun `burned adds exercise on top of activity tdee`() {
        assertEquals(2733, Energy.burned(2733, null))
        assertEquals(2733, Energy.burned(2733, 0))
        assertEquals(3033, Energy.burned(2733, 300))
    }

    @Test
    fun `burned is null without tdee`() {
        assertNull(Energy.burned(null, 300))
    }

    @Test
    fun `cut target accounts for exercise burn`() {
        val burned = Energy.burned(2733, 300)!!
        assertEquals(2533, Energy.cutTarget(burned))
    }

    @Test
    fun `cut target subtracts the default deficit`() {
        assertEquals(2233, Energy.cutTarget(2733))
    }

    @Test
    fun `cut target never drops below 1000 kcal`() {
        assertEquals(1000, Energy.cutTarget(1200))
        assertEquals(1000, Energy.cutTarget(500))
    }

    @Test
    fun `cut target is null without tdee`() {
        assertNull(Energy.cutTarget(null))
    }

    @Test
    fun `factors are ordered and all present`() {
        assertEquals(5, ActivityLevel.entries.size)
        val factors = ActivityLevel.entries.map { it.factor }
        assertEquals(factors.sorted(), factors)
    }
}
