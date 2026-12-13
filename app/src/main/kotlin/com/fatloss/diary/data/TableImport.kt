package com.fatloss.diary.data

import com.fatloss.diary.domain.model.DiaryDay
import com.fatloss.diary.domain.model.WeightUnit
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException

data class TableImportResult(
    val days: List<DiaryDay>,
    val skippedRows: Int,
    /** 给用户看的一句话，说明识别到了什么。 */
    val note: String,
)

/**
 * 把 Excel / CSV 读出来的二维表变成日记记录。
 *
 * 优先按表头关键字识别列（日期、体重、早餐…），
 * 认不出表头时退回位置约定：第 1 列日期、第 2 列体重、其后依次三餐/总结。
 */
object TableImport {

    private val DATE_KEYS_STRONG = listOf("日期", "date")
    private val DATE_KEYS_WEAK = listOf("时间", "日")
    private val WEIGHT_KEYS = listOf("体重", "weight", "重量", "净重")
    private val BREAKFAST_KEYS = listOf("早餐", "早饭", "breakfast")
    private val LUNCH_KEYS = listOf("午餐", "午饭", "lunch")
    private val DINNER_KEYS = listOf("晚餐", "晚饭", "dinner")
    private val SNACK_KEYS = listOf("加餐", "零食", "宵夜", "夜宵", "snack")
    private val SUMMARY_KEYS = listOf("总结", "备注", "心得", "感受", "summary", "note", "记录")

    private val DATE_FORMATS = listOf(
        DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("yyyy/M/d"),
        DateTimeFormatter.ofPattern("yyyy.M.d"),
        DateTimeFormatter.ofPattern("yyyy年M月d日"),
        DateTimeFormatter.ofPattern("M/d/yyyy"),
        DateTimeFormatter.ofPattern("d/M/yyyy"),
    )

    fun fromRows(
        rows: List<List<String>>,
        fallbackUnit: WeightUnit,
        yearHint: Int? = null,
    ): TableImportResult {
        if (rows.isEmpty()) return TableImportResult(emptyList(), 0, "表格是空的")

        val headerIndex = findHeaderRow(rows)
        val columns = if (headerIndex != null) mapColumns(rows[headerIndex]) else null

        val dataStart = if (headerIndex != null) headerIndex + 1 else 0
        val unit = columns?.weightUnit ?: fallbackUnit

        val days = ArrayList<DiaryDay>()
        var skipped = 0

        for (i in dataStart until rows.size) {
            val row = rows[i]
            if (row.all { it.isBlank() }) continue

            val date = pick(row, columnIndex(columns, Pick.DATE))?.let { parseDate(it, yearHint) }
            if (date == null) {
                skipped++
                continue
            }

            val weightRaw = pick(row, columnIndex(columns, Pick.WEIGHT))
            val weight = weightRaw?.let { parseWeight(it, unit) }

            val day = DiaryDay(
                date = date,
                weightKg = weight,
                breakfast = pick(row, columnIndex(columns, Pick.BREAKFAST)).orEmpty(),
                lunch = pick(row, columnIndex(columns, Pick.LUNCH)).orEmpty(),
                dinner = pick(row, columnIndex(columns, Pick.DINNER)).orEmpty(),
                snack = pick(row, columnIndex(columns, Pick.SNACK)).orEmpty(),
                summary = pick(row, columnIndex(columns, Pick.SUMMARY)).orEmpty(),
            )
            // 只填了日期、其余全空的行没有意义，不落库
            if (day.hasContent) days += day else skipped++
        }

        val note = when {
            columns != null && columns.matched.isNotEmpty() ->
                "按表头识别到 ${columns.matched.size} 列（${columns.matched.joinToString("、")}）"
            else -> "没认出表头，按「日期、体重、早、午、晚」的顺序解析"
        }
        return TableImportResult(days = days, skippedRows = skipped, note = note)
    }

    private fun findHeaderRow(rows: List<List<String>>): Int? {
        val limit = minOf(rows.size, 5)
        for (i in 0 until limit) {
            val cells = rows[i].map { normalize(it) }
            if (cells.any { cell -> DATE_KEYS_STRONG.any { cell.contains(it) } }) return i
            if (cells.any { cell -> DATE_KEYS_WEAK.any { cell.contains(it) } }) return i
        }
        return null
    }

    private class Columns(
        val date: Int,
        val weight: Int,
        val breakfast: Int,
        val lunch: Int,
        val dinner: Int,
        val snack: Int,
        val summary: Int,
        val weightUnit: WeightUnit?,
        val matched: List<String>,
    )

    private fun mapColumns(row: List<String>): Columns {
        var date = -1
        var weight = -1
        var breakfast = -1
        var lunch = -1
        var dinner = -1
        var snack = -1
        var summary = -1
        var unit: WeightUnit? = null
        val matched = ArrayList<String>()

        row.forEachIndexed { index, raw ->
            val cell = normalize(raw)
            if (cell.isBlank()) return@forEachIndexed
            when {
                date < 0 && DATE_KEYS_STRONG.any { cell.contains(it) } -> {
                    date = index; matched += "日期"
                }
                date < 0 && DATE_KEYS_WEAK.any { cell.contains(it) } -> {
                    date = index; matched += "日期"
                }
                weight < 0 && WEIGHT_KEYS.any { cell.contains(it) } -> {
                    weight = index; matched += "体重"
                    unit = when {
                        cell.contains("斤") -> WeightUnit.JIN
                        cell.contains("kg") || cell.contains("公斤") -> WeightUnit.KG
                        else -> null
                    }
                }
                breakfast < 0 && BREAKFAST_KEYS.any { cell.contains(it) } -> {
                    breakfast = index; matched += "早餐"
                }
                lunch < 0 && LUNCH_KEYS.any { cell.contains(it) } -> {
                    lunch = index; matched += "午餐"
                }
                dinner < 0 && DINNER_KEYS.any { cell.contains(it) } -> {
                    dinner = index; matched += "晚餐"
                }
                snack < 0 && SNACK_KEYS.any { cell.contains(it) } -> {
                    snack = index; matched += "加餐"
                }
                summary < 0 && SUMMARY_KEYS.any { cell.contains(it) } -> {
                    summary = index; matched += "总结"
                }
            }
        }

        // 注意：认出了表头就不能再按位置兜底。
        // 否则表格里没有三餐列时，第 2/3 列（体重、备注）会被当成早餐和午餐。
        return Columns(date, weight, breakfast, lunch, dinner, snack, summary, unit, matched)
    }

    private enum class Pick { DATE, WEIGHT, BREAKFAST, LUNCH, DINNER, SNACK, SUMMARY }

    /**
     * 认出表头时只用表头给的列（缺失即 -1，写空）；
     * 没认出表头时才按位置约定兜底。
     */
    private fun columnIndex(columns: Columns?, pick: Pick): Int {
        if (columns != null) {
            return when (pick) {
                Pick.DATE -> columns.date
                Pick.WEIGHT -> columns.weight
                Pick.BREAKFAST -> columns.breakfast
                Pick.LUNCH -> columns.lunch
                Pick.DINNER -> columns.dinner
                Pick.SNACK -> columns.snack
                Pick.SUMMARY -> columns.summary
            }
        }
        return when (pick) {
            Pick.DATE -> 0
            Pick.WEIGHT -> 1
            Pick.BREAKFAST -> 2
            Pick.LUNCH -> 3
            Pick.DINNER -> 4
            Pick.SNACK -> -1
            Pick.SUMMARY -> -1
        }
    }

    private fun normalize(value: String): String =
        value.trim().lowercase().replace(" ", "")

    private fun pick(row: List<String>, index: Int): String? {
        if (index < 0 || index >= row.size) return null
        return row[index].trim().ifBlank { null }
    }

    /**
     * 支持 2026-12-13 / 2026/12/13 / 2026年12月13日 / "5月10号"（无年份，用 yearHint 补）/ Excel 序列号。
     */
    internal fun parseDate(raw: String, yearHint: Int? = null): LocalDate? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        DATE_FORMATS.forEach { format ->
            try {
                return LocalDate.parse(text, format)
            } catch (_: DateTimeParseException) {
                // 试下一个
            }
        }

        // "5月10号" / "5月10日"：老表格常这么写，不带年份，用文件名里的年份补
        val chinese = Regex("(\\d{1,2})\\s*月\\s*(\\d{1,2})\\s*[日号]").find(text)
        if (chinese != null) {
            val month = chinese.groupValues[1].toIntOrNull()
            val day = chinese.groupValues[2].toIntOrNull()
            if (month != null && day != null) {
                val year = yearHint ?: LocalDate.now().year
                return runCatching { LocalDate.of(year, month, day) }.getOrNull()
            }
        }

        val serial = text.toDoubleOrNull()
        if (serial != null && serial > 1.0) {
            // Excel 1900 日期系统：序列号 1 = 1900-01-01，起点按 1899-12-30 算
            return LocalDate.of(1899, 12, 30).plusDays(serial.toLong())
        }
        return null
    }

    /** 支持 "78.3"、"78.3kg"、"156.6斤"、"1,234"；按表头或应用当前单位换算。 */
    internal fun parseWeight(raw: String, unit: WeightUnit): Double? {
        val text = raw.trim()
        if (text.isEmpty()) return null

        val cleaned = text.replace(",", "").replace("，", "")
        val number = Regex("[-+]?\\d+(\\.\\d+)?").find(cleaned)?.value?.toDoubleOrNull() ?: return null
        if (number <= 0.0) return null

        val declaredJin = cleaned.contains("斤")
        val declaredKg = cleaned.contains("kg") || cleaned.contains("KG") ||
            cleaned.contains("公斤")

        val kg = when {
            declaredJin -> number / 2.0
            declaredKg -> number
            unit == WeightUnit.JIN -> number / 2.0
            else -> number
        }
        // 按单位精度取整：斤用户 0.1 斤 = 0.05 kg，不能按 0.1 kg 取整
        val effectiveUnit = if (declaredJin) WeightUnit.JIN else if (declaredKg) WeightUnit.KG else unit
        return if (kg in 20.0..300.0) effectiveUnit.roundForStorage(kg) else null
    }
}
