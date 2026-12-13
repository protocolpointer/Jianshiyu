package com.fatloss.diary.data

import com.fatloss.diary.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class XlsxAndTableImportTest {

    private fun sampleRows(): List<List<String>> {
        val stream = javaClass.getResourceAsStream("/sample.xlsx")
        assertNotNull("测试样本 sample.xlsx 缺失", stream)
        return XlsxReader.readFirstSheet(stream!!)
    }

    // ---------- xlsx 读取 ----------

    @Test
    fun `reads the first sheet only`() {
        val rows = sampleRows()
        assertTrue(rows.size >= 5)
        assertEquals("日期", rows[0][0])
        // 第二张表里的 2020-01-01 不该出现
        assertTrue(rows.none { it.any { cell -> cell == "2020-01-01" } })
    }

    @Test
    fun `reads shared strings and dates into text`() {
        val rows = sampleRows()
        assertEquals("两个鸡蛋", rows[1][2])
        assertEquals("鸡胸肉饭", rows[1][3])
        // 真 Excel 日期会被读成序列号，由 TableImport 负责转换
        assertTrue(rows[2][0].toDoubleOrNull() != null)
    }

    @Test
    fun `column reference parsing`() {
        assertEquals(0, XlsxReader.columnIndex("A1"))
        assertEquals(1, XlsxReader.columnIndex("B12"))
        assertEquals(25, XlsxReader.columnIndex("Z1"))
        assertEquals(26, XlsxReader.columnIndex("AA5"))
        assertEquals(-1, XlsxReader.columnIndex(""))
        assertEquals(-1, XlsxReader.columnIndex("12"))
    }

    // ---------- 表映射 ----------

    @Test
    fun `maps columns by chinese header and converts jin`() {
        val result = TableImport.fromRows(sampleRows(), WeightUnit.KG)
        assertTrue(result.note.contains("表头"))
        assertEquals(3, result.days.size)

        val first = result.days.first { it.date == LocalDate.parse("2026-12-01") }
        // 表头写的是「体重(斤)」：163 斤 -> 81.5 kg
        assertEquals(81.5, first.weightKg!!, 0.001)
        assertEquals("两个鸡蛋", first.breakfast)
        assertEquals("开始减脂", first.summary)
    }

    @Test
    fun `converts excel date serial numbers`() {
        val result = TableImport.fromRows(sampleRows(), WeightUnit.KG)
        val second = result.days.firstOrNull { it.date == LocalDate.parse("2026-12-02") }
        assertNotNull("Excel 日期序列号没转换成功", second)
        assertEquals(81.2, second!!.weightKg!!, 0.001)
    }

    @Test
    fun `keeps commas and newlines inside cells`() {
        val result = TableImport.fromRows(sampleRows(), WeightUnit.KG)
        val second = result.days.first { it.date == LocalDate.parse("2026-12-02") }
        assertEquals("燕麦, 牛奶", second.breakfast)
        assertTrue(second.summary.contains("\n"))
    }

    @Test
    fun `skips rows without a valid date`() {
        val result = TableImport.fromRows(sampleRows(), WeightUnit.KG)
        assertEquals(1, result.skippedRows)
        assertTrue(result.days.none { it.breakfast == "x" })
    }

    @Test
    fun `falls back to positional layout when header is unrecognised`() {
        val rows = listOf(
            listOf("2026-11-01", "80.0", "a", "b", "c"),
            listOf("2026-11-02", "", "d", "e", "f"),
        )
        val result = TableImport.fromRows(rows, WeightUnit.KG)
        assertTrue(result.note.contains("顺序"))
        assertEquals(2, result.days.size)
        assertEquals(80.0, result.days[0].weightKg!!, 0.001)
        assertNull(result.days[1].weightKg)
        assertEquals("c", result.days[0].dinner)
    }

    // ---------- 字段解析 ----------

    @Test
    fun `parses the common date formats`() {
        assertEquals(LocalDate.parse("2026-12-13"), TableImport.parseDate("2026-12-13"))
        assertEquals(LocalDate.parse("2026-12-13"), TableImport.parseDate("2026/12/13"))
        assertEquals(LocalDate.parse("2026-12-13"), TableImport.parseDate("2026年12月13日"))
        assertEquals(LocalDate.parse("2026-12-13"), TableImport.parseDate("46369"))
        assertNull(TableImport.parseDate("今天"))
        assertNull(TableImport.parseDate(""))
    }

    @Test
    fun `parses weight with or without unit`() {
        assertEquals(78.3, TableImport.parseWeight("78.3", WeightUnit.KG)!!, 0.001)
        assertEquals(0.0 + 78.3, TableImport.parseWeight("78.3kg", WeightUnit.JIN)!!, 0.001)
        assertEquals(81.5, TableImport.parseWeight("163斤", WeightUnit.KG)!!, 0.001)
        assertEquals(81.5, TableImport.parseWeight("163", WeightUnit.JIN)!!, 0.001)
        assertNull(TableImport.parseWeight("", WeightUnit.KG))
        assertNull(TableImport.parseWeight("没称", WeightUnit.KG))
        // 超出合理范围（20-300kg）判为无效
        assertNull(TableImport.parseWeight("9999", WeightUnit.KG))
    }
}
