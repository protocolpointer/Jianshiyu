package com.fatloss.diary.domain.model

import java.time.LocalDate

/**
 * 一天的记录。日期是主键，一天只有一条，重复保存即覆盖。
 */
data class DiaryDay(
    val date: LocalDate,
    val weightKg: Double? = null,
    val breakfast: String = "",
    val lunch: String = "",
    val dinner: String = "",
    val snack: String = "",
    val summary: String = "",
    val updatedAt: Long = 0L,
) {
    /** 是否写过任何内容；全空的行不进入历史列表。 */
    val hasContent: Boolean
        get() = weightKg != null ||
            breakfast.isNotBlank() ||
            lunch.isNotBlank() ||
            dinner.isNotBlank() ||
            snack.isNotBlank() ||
            summary.isNotBlank()

    /** 历史列表里的一行摘要：优先总结，否则拼三餐首行。 */
    val preview: String
        get() = when {
            summary.isNotBlank() -> summary.lineSequence().first()
            else -> listOf(breakfast, lunch, dinner, snack)
                .filter { it.isNotBlank() }
                .joinToString(" · ") { it.lineSequence().first() }
        }

    companion object {
        fun empty(date: LocalDate) = DiaryDay(date = date)
    }
}
