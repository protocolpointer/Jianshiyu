package com.fatloss.diary.data

import com.fatloss.diary.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * 用真实的历史表格做回归：长这样
 *   日期 | 时间 | 体重/斤 | 备注
 *   46357 | 07:57 | 157.6 | ...
 *   5月10号 | 20:27 | 193.6 | 喝了4杯水
 *
 * 这批文件放在 src/test/resources/real 下，只在本机验证，不进版本库。
 */
class RealTableRegressionTest {

    private val expected = mapOf(
        "2026-05.xlsx" to 21,
        "2026-06.xlsx" to 30,
        "2026-07.xlsx" to 29,
        "2026-08.xlsx" to 28,
        "2026-09.xlsx" to 19,
        "2026-10.xlsx" to 4,
        "2026-11.xlsx" to 21,
        "2026-12.xlsx" to 10,
    )

    private fun parse(file: String) : TableImportResult {
        val stream = javaClass.getResourceAsStream("/real/$file")
        // 真实数据只在本机验证，不进版本库；缺失时跳过而不是失败
        org.junit.Assume.assumeTrue("没有本机的真实表格，跳过", stream != null)
        val rows = XlsxReader.readFirstSheet(stream!!)
        return TableImport.fromRows(rows, WeightUnit.JIN, yearHint = 2026)
    }

    @Test
    fun `parses every monthly sheet without throwing`() {
        expected.keys.sorted().forEach { file ->
            val result = parse(file)
            assertTrue("$file 一行都没解析出来", result.days.isNotEmpty())
        }
    }

    @Test
    fun `day counts match the source tables`() {
        expected.forEach { (file, count) ->
            val result = parse(file)
            assertEquals("$file 的有效天数对不上", count, result.days.size)
        }
    }

    @Test
    fun `chinese date without year uses the file year hint`() {
        val may = parse("2026-05.xlsx")
        val first = may.days.first()
        assertEquals(LocalDate.of(2026, 5, 10), first.date)
        // 表头「体重/斤」：193.6 斤 -> 96.8 kg
        assertEquals(96.8, first.weightKg!!, 0.001)
        assertEquals("走了4公里", first.summary)
    }

    @Test
    fun `excel serial dates resolve to the right day`() {
        val december = parse("2026-12.xlsx")
        val first = december.days.first()
        assertEquals(LocalDate.of(2026, 12, 1), first.date)
        assertEquals(78.8, first.weightKg!!, 0.001)
    }

    @Test
    fun `all dates land inside their own month`() {
        expected.keys.forEach { file ->
            val month = file.substringAfter('-').substringBefore(".xlsx").toInt()
            parse(file).days.forEach { day ->
                assertEquals("$file 里混进了别的月份：${day.date}", month, day.date.monthValue)
            }
        }
    }

    @Test
    fun `meal columns stay empty when the sheet has no meal columns`() {
        // 这批表只有 日期/时间/体重/备注。曾经因为位置兜底，
        // 体重被写进早餐、备注被写进午餐。这条防止再犯。
        expected.keys.forEach { file ->
            parse(file).days.forEach { day ->
                assertTrue("$file ${day.date} 早餐不该有值：${day.breakfast}", day.breakfast.isEmpty())
                assertTrue("$file ${day.date} 午餐不该有值：${day.lunch}", day.lunch.isEmpty())
                assertTrue("$file ${day.date} 晚餐不该有值：${day.dinner}", day.dinner.isEmpty())
            }
        }
    }

    @Test
    fun `rows with no weight and no note are skipped`() {
        val october = parse("2026-10.xlsx")
        // 10 月只有 4 天真的记了东西，其余只有日期
        assertEquals(4, october.days.size)
        october.days.forEach { assertTrue(it.hasContent) }
    }
}
