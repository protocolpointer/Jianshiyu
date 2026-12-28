package com.fatloss.diary.ui.history

import com.fatloss.diary.domain.model.WeightUnit
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.math.abs
import kotlin.math.roundToInt

/** 一周（周一至周日）的汇总。 */
data class WeeklySummary(
    val weekStart: LocalDate,
    val recordedDays: Int = 0,
    val weighedDays: Int = 0,
    /** 当周第一次称重与最后一次称重之差（kg）；不足两次称重时为 null。 */
    val weightChangeKg: Double? = null,
    /** 只统计当天记了热量的日子。 */
    val averageIntakeKcal: Int? = null,
    val intakeDays: Int = 0,
    /** 记了热量但低于 800 大卡的天数，周平均可能因此失真。 */
    val lowIntakeDays: Int = 0,
    /** 只统计当天既有热量记录、又能算出消耗的日子。 */
    val averageDeficitKcal: Int? = null,
    val deficitDays: Int = 0,
    val exerciseBurnKcal: Int = 0,
    val exerciseDays: Int = 0,
)

/** 一天只记了不到这个数，基本可以断定是漏记，而不是真吃这么点。 */
internal const val LOW_INTAKE_KCAL = 800

fun weekStartOf(date: LocalDate): LocalDate =
    date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

fun summarizeWeek(items: List<HistoryItem>, weekStart: LocalDate): WeeklySummary {
    val weekEnd = weekStart.plusDays(6)
    val days = items
        .filter { !it.day.date.isBefore(weekStart) && !it.day.date.isAfter(weekEnd) }
        .sortedBy { it.day.date }

    val weighed = days.filter { it.day.weightKg != null }
    val weightChangeKg = if (weighed.size >= 2) {
        weighed.last().day.weightKg!! - weighed.first().day.weightKg!!
    } else {
        null
    }

    val intakes = days.map { it.day.totalKcal }.filter { it > 0 }
    val deficits = days.mapNotNull { it.deficitKcal }

    return WeeklySummary(
        weekStart = weekStart,
        recordedDays = days.size,
        weighedDays = weighed.size,
        weightChangeKg = weightChangeKg,
        averageIntakeKcal = intakes.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
        intakeDays = intakes.size,
        lowIntakeDays = intakes.count { it < LOW_INTAKE_KCAL },
        averageDeficitKcal = deficits.takeIf { it.isNotEmpty() }?.average()?.roundToInt(),
        deficitDays = deficits.size,
        exerciseBurnKcal = days.sumOf { it.day.exerciseBurn },
        exerciseDays = days.count { it.day.exerciseBurn > 0 },
    )
}

/** 「-0.2 kg」/「+0.4 斤」；不足两次称重显示「—」。 */
internal fun formatWeightChange(changeKg: Double?, unit: WeightUnit): String {
    if (changeKg == null) return "—"
    val rounded = if (abs(changeKg) < 0.0001) 0.0 else changeKg
    val sign = when {
        rounded > 0.0 -> "+"
        rounded < 0.0 -> "-"
        else -> ""
    }
    return "$sign${unit.format(abs(rounded))} ${unit.label}"
}

/** 例如「12月7日–12月13日」；跨年或非今年时带上年份。 */
internal fun weekRangeLabel(weekStart: LocalDate, today: LocalDate): String {
    val end = weekStart.plusDays(6)
    return when {
        weekStart.year == today.year && end.year == today.year ->
            "${weekStart.monthValue}月${weekStart.dayOfMonth}日–${end.monthValue}月${end.dayOfMonth}日"
        weekStart.year == end.year ->
            "${weekStart.year}年${weekStart.monthValue}月${weekStart.dayOfMonth}日–${end.monthValue}月${end.dayOfMonth}日"
        else ->
            "${weekStart.year}年${weekStart.monthValue}月${weekStart.dayOfMonth}日–" +
                "${end.year}年${end.monthValue}月${end.dayOfMonth}日"
    }
}
