package com.fatloss.diary.domain.model

import org.junit.Assert.assertEquals
import org.junit.Test

class WeightUnitTest {

    @Test
    fun `kg passes through untouched`() {
        assertEquals(78.3, WeightUnit.KG.fromKg(78.3), 0.0001)
        assertEquals(78.3, WeightUnit.KG.toKg(78.3), 0.0001)
    }

    @Test
    fun `jin is exactly twice the kilograms`() {
        assertEquals(156.6, WeightUnit.JIN.fromKg(78.3), 0.0001)
        assertEquals(150.0, WeightUnit.JIN.fromKg(75.0), 0.0001)
    }

    @Test
    fun `jin converts back to the same kilograms`() {
        assertEquals(78.3, WeightUnit.JIN.toKg(156.6), 0.0001)
        assertEquals(75.0, WeightUnit.JIN.toKg(150.0), 0.0001)
    }

    @Test
    fun `round trip keeps one decimal of kilograms`() {
        listOf(50.0, 62.5, 78.3, 99.9, 120.4).forEach { kg ->
            val back = WeightUnit.JIN.toKg(WeightUnit.JIN.fromKg(kg))
            assertEquals(kg, back, 0.0001)
        }
    }

    @Test
    fun `formatting keeps one decimal and adapts the label`() {
        assertEquals("78.3", WeightUnit.KG.format(78.3))
        assertEquals("156.6", WeightUnit.JIN.format(78.3))
        assertEquals("78.3 kg", WeightUnit.KG.formatWithUnit(78.3))
        assertEquals("156.6 斤", WeightUnit.JIN.formatWithUnit(78.3))
    }

    @Test
    fun `null weight formats as a dash`() {
        assertEquals("—", WeightUnit.KG.format(null))
        assertEquals("—", WeightUnit.JIN.formatWithUnit(null))
    }

    @Test
    fun `jin keeps the exact tenth of a jin through storage`() {
        // 158.7 斤 -> 79.35 kg。按 0.1 kg 取整会变 79.4，显示回去就成了 158.8。
        val kg = WeightUnit.JIN.toKg(158.7)
        assertEquals(79.35, kg, 0.0001)
        val stored = WeightUnit.JIN.roundForStorage(kg)
        assertEquals(158.7, WeightUnit.JIN.fromKg(stored), 0.0001)
    }

    @Test
    fun `kg still rounds to one decimal`() {
        assertEquals(78.6, WeightUnit.KG.roundForStorage(78.62), 0.0001)
        assertEquals(78.3, WeightUnit.KG.roundForStorage(78.3), 0.0001)
    }

    @Test
    fun `unknown or null names fall back to kg`() {
        assertEquals(WeightUnit.KG, WeightUnit.fromName(null))
        assertEquals(WeightUnit.KG, WeightUnit.fromName("POUND"))
        assertEquals(WeightUnit.JIN, WeightUnit.fromName("JIN"))
    }
}
