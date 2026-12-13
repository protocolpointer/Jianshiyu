package com.fatloss.diary.data

import com.fatloss.diary.domain.model.WeightUnit
import org.junit.Assume
import org.junit.Test
import java.io.File

/**
 * 迁移小工具，不是常规单测。
 *
 * 直接用 App 里同一套 XlsxReader + TableImport 解析真实表格，输出 INSERT 语句，
 * 供设备上的数据库批量灌入（模拟器上的文件选择器自动化太不稳定，只能走这条）。
 * 解析逻辑与 App 完全一致，所以结果和手动一个个导入等价。
 */
class DumpRealTablesToSqlTest {

    @Test
    fun dump_sql_for_real_tables() {
        val dir = File("src/test/resources/real")
        Assume.assumeTrue("没有真实表格，跳过", dir.isDirectory)

        val files = dir.listFiles { f -> f.name.endsWith(".xlsx") }?.sortedBy { it.name } ?: emptyList()
        Assume.assumeTrue("没有真实表格，跳过", files.isNotEmpty())

        val sql = StringBuilder()
        sql.append("BEGIN;\n")

        files.forEach { file ->
            val rows = file.inputStream().use { XlsxReader.readFirstSheet(it) }
            val result = TableImport.fromRows(rows, WeightUnit.JIN, yearHint = 2026)
            println("${file.name}: ${result.days.size} days, skipped ${result.skippedRows}")
            result.days.forEach { day ->
                sql.append(
                    "INSERT OR REPLACE INTO daily_log" +
                        "(date, weight_kg, breakfast, lunch, dinner, snack, summary, updated_at) VALUES("
                )
                sql.append("'").append(day.date).append("',")
                sql.append(day.weightKg?.toString() ?: "NULL").append(",")
                sql.append(q(day.breakfast)).append(",")
                sql.append(q(day.lunch)).append(",")
                sql.append(q(day.dinner)).append(",")
                sql.append(q(day.snack)).append(",")
                sql.append(q(day.summary)).append(",")
                sql.append(System.currentTimeMillis()).append(");\n")
            }
        }
        sql.append("COMMIT;\n")

        val out = File("build/import.sql")
        out.parentFile.mkdirs()
        out.writeText(sql.toString(), Charsets.UTF_8)
        println("SQL written to ${out.absolutePath}")
    }

    private fun q(value: String): String = "'" + value.replace("'", "''") + "'"
}
