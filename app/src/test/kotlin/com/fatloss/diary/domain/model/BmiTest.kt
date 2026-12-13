package com.fatloss.diary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BmiTest {

    @Test
    fun `computes bmi from weight and height`() {
        val result = Bmi.of(weightKg = 78.3, heightCm = 175.0)!!
        assertEquals(25.57, result.value, 0.01)
        assertEquals(BmiCategory.OVERWEIGHT, result.category)
        assertEquals("25.6", result.text)
    }

    @Test
    fun `normal weight falls into normal category`() {
        val result = Bmi.of(weightKg = 70.0, heightCm = 175.0)!!
        assertEquals(22.86, result.value, 0.01)
        assertEquals(BmiCategory.NORMAL, result.category)
    }

    @Test
    fun `category boundaries follow the chinese adult standard`() {
        assertEquals(BmiCategory.UNDERWEIGHT, Bmi.categoryOf(18.49))
        assertEquals(BmiCategory.NORMAL, Bmi.categoryOf(18.5))
        assertEquals(BmiCategory.NORMAL, Bmi.categoryOf(23.9))
        assertEquals(BmiCategory.OVERWEIGHT, Bmi.categoryOf(24.0))
        assertEquals(BmiCategory.OVERWEIGHT, Bmi.categoryOf(27.9))
        assertEquals(BmiCategory.OBESE, Bmi.categoryOf(28.0))
    }

    @Test
    fun `missing height returns null`() {
        assertNull(Bmi.of(weightKg = 78.3, heightCm = null))
    }

    @Test
    fun `missing weight returns null`() {
        assertNull(Bmi.of(weightKg = null, heightCm = 175.0))
    }

    @Test
    fun `absurd height returns null instead of dividing by zero`() {
        assertNull(Bmi.of(weightKg = 78.3, heightCm = 0.0))
        assertNull(Bmi.of(weightKg = 78.3, heightCm = 42.0))
        assertNull(Bmi.of(weightKg = 78.3, heightCm = 300.0))
    }

    @Test
    fun `zero weight returns null`() {
        assertNull(Bmi.of(weightKg = 0.0, heightCm = 175.0))
    }

    @Test
    fun `height validation range`() {
        assertEquals(true, Bmi.isValidHeight(100.0))
        assertEquals(true, Bmi.isValidHeight(250.0))
        assertEquals(false, Bmi.isValidHeight(99.9))
        assertEquals(false, Bmi.isValidHeight(250.1))
        assertEquals(false, Bmi.isValidHeight(null))
    }
}
