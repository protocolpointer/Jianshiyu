package com.fatloss.diary.ui.trend

import com.fatloss.diary.domain.model.DiaryDay
import java.time.LocalDate

enum class TrendRange(val label: String, val days: Int?) {
    WEEK("7天", 7),
    MONTH("30天", 30),
    ALL("全部", null),
}

data class WeightTrendPoint(
    val date: LocalDate,
    val weightKg: Double,
)

data class WeightTrend(
    val range: TrendRange,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val points: List<WeightTrendPoint>,
) {
    /** 区间内第一次到最后一次称重之差，kg；不足两次称重为 null。 */
    val changeKg: Double?
        get() = if (points.size >= 2) {
            points.last().weightKg - points.first().weightKg
        } else {
            null
        }
}

/** 某个称重节点的详情：日期、体重、称重时间，以及上一次称重。 */
data class WeightPointDetail(
    val date: LocalDate,
    val weightKg: Double,
    val weightTime: String?,
    val previousDate: LocalDate?,
    val previousWeightKg: Double?,
) {
    /** 比上一次称重轻/重了多少 kg；首次称重为 null。 */
    val changeKg: Double?
        get() = previousWeightKg?.let { weightKg - it }
}

/**
 * 按实际称重日生成体重趋势点。没有称重的日子不补点，折线只连接真实记录。
 * 7 天 / 30 天以今天为终点；全部范围取最早到最晚一次称重。
 */
fun buildWeightTrend(
    days: List<DiaryDay>,
    range: TrendRange,
    today: LocalDate,
): WeightTrend {
    val weighIns = days
        .filter { it.weightKg != null && !it.date.isAfter(today) }
        .sortedBy { it.date }
        .map { WeightTrendPoint(it.date, it.weightKg!!) }

    val windowDays = range.days
    val startDate: LocalDate
    val endDate: LocalDate
    if (windowDays != null) {
        startDate = today.minusDays(windowDays.toLong() - 1)
        endDate = today
    } else if (weighIns.isNotEmpty()) {
        startDate = weighIns.first().date
        endDate = weighIns.last().date
    } else {
        startDate = today
        endDate = today
    }

    val points = weighIns.filter { !it.date.isBefore(startDate) && !it.date.isAfter(endDate) }
    return WeightTrend(
        range = range,
        startDate = startDate,
        endDate = endDate,
        points = points,
    )
}

/**
 * 节点详情用全部历史找「上一次称重」，不受当前折线图时间范围限制。
 * 没称重或未来日期的节点返回 null。
 */
fun buildPointDetail(
    days: List<DiaryDay>,
    date: LocalDate,
    today: LocalDate,
): WeightPointDetail? {
    if (date.isAfter(today)) return null
    val day = days.firstOrNull { it.date == date && it.weightKg != null } ?: return null
    val previous = days
        .filter { it.weightKg != null && it.date.isBefore(day.date) && !it.date.isAfter(today) }
        .maxByOrNull { it.date }
    return WeightPointDetail(
        date = day.date,
        weightKg = day.weightKg!!,
        weightTime = day.weightTime,
        previousDate = previous?.date,
        previousWeightKg = previous?.weightKg,
    )
}
