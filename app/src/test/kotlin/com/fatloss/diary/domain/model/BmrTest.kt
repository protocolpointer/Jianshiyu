package com.fatloss.diary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BmrTest {

    @Test
    fun `male bmr follows mifflin st jeor`() {
        // 10*80 + 6.25*175 - 5*30 + 5 = 800 + 1093.75 - 150 + 5 = 1748.75
        assertEquals(1749, Bmr.of(80.0, 175.0, 30, Sex.MALE))
    }

    @Test
    fun `female bmr subtracts 161`() {
        // 800 + 1093.75 - 150 - 161 = 1582.75
        assertEquals(1583, Bmr.of(80.0, 175.0, 30, Sex.FEMALE))
    }

    @Test
    fun `male and female differ by 166`() {
        val male = Bmr.of(80.0, 175.0, 30, Sex.MALE)!!
        val female = Bmr.of(80.0, 175.0, 30, Sex.FEMALE)!!
        assertEquals(166, male - female)
    }

    @Test
    fun `missing inputs yield null`() {
        assertNull(Bmr.of(null, 175.0, 30, Sex.MALE))
        assertNull(Bmr.of(80.0, null, 30, Sex.MALE))
        assertNull(Bmr.of(80.0, 175.0, null, Sex.MALE))
        assertNull(Bmr.of(80.0, 175.0, 30, null))
    }

    @Test
    fun `absurd values are rejected`() {
        assertNull(Bmr.of(0.0, 175.0, 30, Sex.MALE))
        assertNull(Bmr.of(80.0, 0.0, 30, Sex.MALE))
        assertNull(Bmr.of(80.0, 175.0, 5, Sex.MALE))
        assertNull(Bmr.of(80.0, 175.0, 200, Sex.MALE))
    }

    @Test
    fun `age boundary is inclusive`() {
        assertEquals(true, Bmr.isValidAge(10))
        assertEquals(true, Bmr.isValidAge(100))
        assertEquals(false, Bmr.isValidAge(9))
        assertEquals(false, Bmr.isValidAge(101))
        assertEquals(false, Bmr.isValidAge(null))
    }

    @Test
    fun `heavier or taller means higher bmr`() {
        val base = Bmr.of(80.0, 175.0, 30, Sex.MALE)!!
        val heavier = Bmr.of(90.0, 175.0, 30, Sex.MALE)!!
        val taller = Bmr.of(80.0, 185.0, 30, Sex.MALE)!!
        assertEquals(100, heavier - base)
        assertEquals(62, taller - base)
    }
}
