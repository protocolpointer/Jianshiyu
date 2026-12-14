package com.fatloss.diary.domain.model

import java.time.LocalDate

/**
 * 一天的记录。日期是主键，一天只有一条，重复保存即覆盖。
 * 每个餐次除了文字，还可以单独记一个热量（大卡）。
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
    val breakfastKcal: Int? = null,
    val lunchKcal: Int? = null,
    val dinnerKcal: Int? = null,
    val snackKcal: Int? = null,
    /** 当天的活动水平；null 表示那天没单独设置过。 */
    val activityLevel: ActivityLevel? = null,
    /** 称重时间，HH:mm（24 小时制）；null 表示没记。 */
    val weightTime: String? = null,
    /** 餐次照片文件名（存在应用私有目录），null 表示没拍。 */
    val breakfastPhoto: String? = null,
    val lunchPhoto: String? = null,
    val dinnerPhoto: String? = null,
    val snackPhoto: String? = null,
    /** 当天做了什么锻炼（自由文本）。 */
    val exercise: String = "",
    /** 锻炼消耗（大卡）；null 表示没填。 */
    val exerciseKcal: Int? = null,
) {
    /** 是否写过任何内容；全空的行不进入历史列表。 */
    val hasContent: Boolean
        get() = weightKg != null ||
            breakfast.isNotBlank() ||
            lunch.isNotBlank() ||
            dinner.isNotBlank() ||
            snack.isNotBlank() ||
            summary.isNotBlank() ||
            exercise.isNotBlank() ||
            (exerciseKcal ?: 0) > 0 ||
            totalKcal > 0 ||
            hasPhoto

    val hasPhoto: Boolean
        get() = breakfastPhoto != null || lunchPhoto != null ||
            dinnerPhoto != null || snackPhoto != null

    /** 当天总摄入；一个都没填时为 0。 */
    val totalKcal: Int
        get() = (breakfastKcal ?: 0) + (lunchKcal ?: 0) +
            (dinnerKcal ?: 0) + (snackKcal ?: 0)

    /** 锻炼消耗；没填按 0 算。 */
    val exerciseBurn: Int
        get() = exerciseKcal ?: 0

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
