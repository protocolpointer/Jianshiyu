package com.fatloss.diary.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.fatloss.diary.domain.model.WeightUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * 在真机上验证 xlsx 解析。
 *
 * JVM 单测用的是桌面 JDK 的 DOM 实现，Android 上是另一套（harmony/Expat），
 * 某些 XML 特性支持与否并不一致，所以必须在设备上再跑一遍。
 */
@RunWith(AndroidJUnit4::class)
class XlsxOnDeviceTest {

    private fun rows(): List<List<String>> {
        val context = InstrumentationRegistry.getInstrumentation().context
        return context.assets.open("realistic.xlsx").use { XlsxReader.readFirstSheet(it) }
    }

    @Test
    fun android_parses_xlsx_into_rows() {
        val rows = rows()
        assertTrue("在设备上一行都没解析出来", rows.size >= 4)
        assertEquals("日期", rows[0][0])
        assertEquals("时间", rows[0][1])
        assertTrue(rows[0][2].contains("体重"))
    }

    @Test
    fun maps_chinese_dates_and_jin_on_device() {
        val result = TableImport.fromRows(rows(), WeightUnit.JIN, yearHint = 2026)
        // 5 行数据里 1 行只有日期，应被跳过
        assertEquals(4, result.days.size)

        val may10 = result.days.first { it.date == LocalDate.of(2026, 5, 10) }
        // 表头「体重/斤」：193.6 斤 -> 96.8 kg
        assertEquals(96.8, may10.weightKg!!, 0.001)
        assertEquals("走了4公里", may10.summary)

        val may11 = result.days.first { it.date == LocalDate.of(2026, 5, 11) }
        assertEquals(95.7, may11.weightKg!!, 0.001)
    }

    @Test
    fun resolves_excel_serials_on_device() {
        val result = TableImport.fromRows(rows(), WeightUnit.JIN, yearHint = 2026)
        // 46174 是 2026-06-01
        val serial = result.days.firstOrNull { it.date == LocalDate.of(2026, 6, 1) }
        assertTrue("Excel 序列号在设备上没转换成功", serial != null)
        assertEquals(91.6, serial!!.weightKg!!, 0.001)
        assertTrue(serial.summary.contains("\n"))
    }
}
