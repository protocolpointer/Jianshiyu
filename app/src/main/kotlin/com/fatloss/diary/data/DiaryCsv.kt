package com.fatloss.diary.data

import com.fatloss.diary.domain.model.DiaryDay
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * CSV 编解码。三餐和总结是自由文本，里面常有逗号和换行，
 * 所以必须走标准转义（RFC 4180）：含分隔符/引号/换行的字段整体加引号，内部引号翻倍。
 */
object DiaryCsv {

    private val HEADER = listOf(
        "date", "weight_kg", "breakfast", "lunch", "dinner", "snack", "summary",
        "breakfast_kcal", "lunch_kcal", "dinner_kcal", "snack_kcal",
        "exercise", "exercise_kcal",
    )

    fun export(days: List<DiaryDay>): String {
        val builder = StringBuilder()
        builder.append(HEADER.joinToString(",")).append("\r\n")
        days.sortedBy { it.date }.forEach { day ->
            val row = listOf(
                day.date.toString(),
                day.weightKg?.let { formatWeight(it) } ?: "",
                day.breakfast,
                day.lunch,
                day.dinner,
                day.snack,
                day.summary,
                day.breakfastKcal?.toString() ?: "",
                day.lunchKcal?.toString() ?: "",
                day.dinnerKcal?.toString() ?: "",
                day.snackKcal?.toString() ?: "",
                day.exercise,
                day.exerciseKcal?.toString() ?: "",
            )
            builder.append(row.joinToString(",") { escape(it) }).append("\r\n")
        }
        return builder.toString()
    }

    /** 解析结果里坏行会被跳过，不因为一行格式不对就整份导入失败。 */
    fun import(text: String): List<DiaryDay> {
        val rows = parse(text)
        if (rows.isEmpty()) return emptyList()

        val startIndex = if (rows.first().firstOrNull()?.trim()?.lowercase() == "date") 1 else 0
        val result = ArrayList<DiaryDay>()
        for (i in startIndex until rows.size) {
            val row = rows[i]
            if (row.isEmpty()) continue
            val date = row.getOrNull(0)?.trim()?.let { parseDate(it) } ?: continue
            result += DiaryDay(
                date = date,
                weightKg = row.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }?.toDoubleOrNull(),
                breakfast = row.getOrNull(2).orEmpty(),
                lunch = row.getOrNull(3).orEmpty(),
                dinner = row.getOrNull(4).orEmpty(),
                snack = row.getOrNull(5).orEmpty(),
                summary = row.getOrNull(6).orEmpty(),
                breakfastKcal = row.getOrNull(7)?.trim()?.toIntOrNull(),
                lunchKcal = row.getOrNull(8)?.trim()?.toIntOrNull(),
                dinnerKcal = row.getOrNull(9)?.trim()?.toIntOrNull(),
                snackKcal = row.getOrNull(10)?.trim()?.toIntOrNull(),
                exercise = row.getOrNull(11).orEmpty(),
                exerciseKcal = row.getOrNull(12)?.trim()?.toIntOrNull(),
            )
        }
        return result
    }

    private fun parseDate(raw: String): LocalDate? = try {
        LocalDate.parse(raw)
    } catch (e: DateTimeParseException) {
        null
    }

    private fun formatWeight(value: Double): String = "%.1f".format(value)

    private fun escape(value: String): String {
        val needsQuote = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        if (!needsQuote) return value
        return '"' + value.replace("\"", "\"\"") + '"'
    }

    private fun parse(text: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        // 去掉 UTF-8 BOM，否则首列名匹配不上；统一换行符，避免 CRLF 被吞掉
        val source = text.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')

        while (i < source.length) {
            val ch = source[i]
            when {
                inQuotes -> when {
                    ch == '"' && i + 1 < source.length && source[i + 1] == '"' -> {
                        field.append('"')
                        i++
                    }
                    ch == '"' -> inQuotes = false
                    else -> field.append(ch)
                }
                ch == '"' -> inQuotes = true
                ch == ',' -> {
                    row.add(field.toString())
                    field.clear()
                }
                ch == '\n' -> {
                    row.add(field.toString())
                    field.clear()
                    rows.add(row)
                    row = ArrayList()
                }
                else -> field.append(ch)
            }
            i++
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        return rows.filter { it.any { cell -> cell.isNotEmpty() } }
    }
}
