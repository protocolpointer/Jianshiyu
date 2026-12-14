package com.fatloss.diary.data

import com.fatloss.diary.domain.model.DiaryDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DiaryCsvTest {

    private fun day(
        date: String = "2026-12-13",
        weight: Double? = 78.3,
        breakfast: String = "两个鸡蛋",
        summary: String = "还行",
    ) = DiaryDay(
        date = LocalDate.parse(date),
        weightKg = weight,
        breakfast = breakfast,
        summary = summary,
    )

    @Test
    fun `export writes header and one row per day`() {
        val csv = DiaryCsv.export(listOf(day()))
        val lines = csv.trim().split("\r\n")
        assertEquals(2, lines.size)
        assertEquals(
            "date,weight_kg,breakfast,lunch,dinner,snack,summary," +
                "breakfast_kcal,lunch_kcal,dinner_kcal,snack_kcal," +
                "exercise,exercise_kcal",
            lines[0],
        )
        assertTrue(lines[1].startsWith("2026-12-13,78.3,"))
    }

    @Test
    fun `fields containing commas are quoted`() {
        val csv = DiaryCsv.export(listOf(day(breakfast = "鸡蛋, 豆浆")))
        assertTrue(csv.contains("\"鸡蛋, 豆浆\""))
    }

    @Test
    fun `embedded quotes are doubled`() {
        val csv = DiaryCsv.export(listOf(day(breakfast = "他说\"少吃点\"")))
        assertTrue(csv.contains("\"他说\"\"少吃点\"\"\""))
    }

    @Test
    fun `embedded newlines survive a round trip`() {
        val original = day(breakfast = "早上: 鸡蛋\n中午: 米饭", summary = "第一行\n第二行")
        val restored = DiaryCsv.import(DiaryCsv.export(listOf(original)))
        assertEquals(1, restored.size)
        assertEquals(original.breakfast, restored[0].breakfast)
        assertEquals(original.summary, restored[0].summary)
    }

    @Test
    fun `round trip preserves all fields`() {
        val original = listOf(
            day(date = "2026-12-13", weight = 78.3, breakfast = "a,b", summary = "多行\n总结"),
            day(date = "2026-12-12", weight = null, breakfast = "", summary = "无体重"),
        )
        val restored = DiaryCsv.import(DiaryCsv.export(original)).associateBy { it.date }
        assertEquals(2, restored.size)
        val thirteenth = restored[LocalDate.parse("2026-12-13")]!!
        assertEquals("a,b", thirteenth.breakfast)
        assertEquals("多行\n总结", thirteenth.summary)
        assertEquals(78.3, thirteenth.weightKg!!, 0.001)
        val twelfth = restored[LocalDate.parse("2026-12-12")]!!
        assertEquals(null, twelfth.weightKg)
        assertEquals("无体重", twelfth.summary)
    }

    @Test
    fun `import tolerates a BOM and crlf line endings`() {
        val text = "\uFEFFdate,weight_kg,breakfast,lunch,dinner,snack,summary\r\n" +
            "2026-12-01,80.0,x,,,,\r\n"
        val days = DiaryCsv.import(text)
        assertEquals(1, days.size)
        assertEquals(LocalDate.parse("2026-12-01"), days[0].date)
        assertEquals(80.0, days[0].weightKg!!, 0.001)
    }

    @Test
    fun `rows with unparsable dates are skipped instead of failing the import`() {
        val text = "date,weight_kg,breakfast,lunch,dinner,snack,summary\n" +
            "not-a-date,80,a,,,,\n" +
            "2026-12-02,79,b,,,,\n"
        val days = DiaryCsv.import(text)
        assertEquals(1, days.size)
        assertEquals("b", days[0].breakfast)
    }

    @Test
    fun `header row is optional`() {
        val days = DiaryCsv.import("2026-12-05,77.0,x,,,,\n")
        assertEquals(1, days.size)
        assertEquals(LocalDate.parse("2026-12-05"), days[0].date)
    }

    @Test
    fun `empty input yields empty list`() {
        assertTrue(DiaryCsv.import("").isEmpty())
        assertTrue(DiaryCsv.import("\n\n").isEmpty())
    }

    @Test
    fun `quoted empty and blank cells behave`() {
        val text = "date,weight_kg,breakfast,lunch,dinner,snack,summary\n" +
            "2026-12-06,,,,\"\",,\n"
        val days = DiaryCsv.import(text)
        assertEquals(1, days.size)
        assertEquals(null, days[0].weightKg)
        assertEquals("", days[0].breakfast)
    }
}
