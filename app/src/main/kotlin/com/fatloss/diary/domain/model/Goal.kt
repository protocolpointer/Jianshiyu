package com.fatloss.diary.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** 用户设定的减脂目标。 */
data class Goal(
    val startWeightKg: Double,
    val goalWeightKg: Double,
    val startDate: LocalDate,
    val targetDate: LocalDate,
) {
    val isValid: Boolean
        get() = goalWeightKg < startWeightKg && !targetDate.isBefore(startDate)

    val totalToLoseKg: Double
        get() = (startWeightKg - goalWeightKg).coerceAtLeast(0.0)
}

enum class PaceStatus {
    /** 目标未设定，或还没有体重记录，无法判断。 */
    UNKNOWN,
    ACHIEVED,
    AHEAD,
    ON_TRACK,
    BEHIND,
}

/**
 * 目标进度。纯算术，不预测、不拟合——只回答两个问题：
 * 减了多少（除以该减的总数）、时间过了多少（除以总天数）。
 *
 * 两条进度条并排比较，用户自己就能看出快慢。
 */
data class GoalProgress(
    val startWeightKg: Double,
    val goalWeightKg: Double,
    val currentWeightKg: Double?,
    val startDate: LocalDate,
    val targetDate: LocalDate,
    val today: LocalDate,
) {
    constructor(goal: Goal, currentWeightKg: Double?, today: LocalDate) : this(
        startWeightKg = goal.startWeightKg,
        goalWeightKg = goal.goalWeightKg,
        currentWeightKg = currentWeightKg,
        startDate = goal.startDate,
        targetDate = goal.targetDate,
        today = today,
    )

    val isValid: Boolean
        get() = goalWeightKg < startWeightKg && !targetDate.isBefore(startDate)

    val totalToLoseKg: Double
        get() = (startWeightKg - goalWeightKg).coerceAtLeast(0.0)

    /** 可能为负——那说明长胖了，界面要按「已增」来说。 */
    val lostKg: Double?
        get() = currentWeightKg?.let { startWeightKg - it }

    /** 低于 0.05kg 的波动视为持平，避免浮点误差把「已减 0」说成「重了 0」。 */
    val hasGained: Boolean
        get() = (lostKg ?: 0.0) < -0.05

    val remainingKg: Double?
        get() = currentWeightKg?.let { (it - goalWeightKg).coerceAtLeast(0.0) }

    val remainingDays: Int
        get() = maxOf(0L, ChronoUnit.DAYS.between(today, targetDate)).toInt()

    val isAchieved: Boolean
        get() = currentWeightKg != null && currentWeightKg <= goalWeightKg

    /** 减重进度，0f..1f。目标非法或缺体重时为 0。 */
    val weightFraction: Float
        get() {
            if (!isValid) return 0f
            val lost = lostKg ?: return 0f
            val total = totalToLoseKg
            if (total <= 0.0) return 0f
            return (lost / total).coerceIn(0.0, 1.0).toFloat()
        }

    /** 时间进度，0f..1f。目标日期早于起始日期时按已过期处理。 */
    val timeFraction: Float
        get() {
            val totalDays = ChronoUnit.DAYS.between(startDate, targetDate)
            if (totalDays <= 0L) return if (!today.isBefore(targetDate)) 1f else 0f
            val doneDays = ChronoUnit.DAYS.between(startDate, today)
            return (doneDays.toDouble() / totalDays.toDouble()).coerceIn(0.0, 1.0).toFloat()
        }

    val status: PaceStatus
        get() = when {
            !isValid -> PaceStatus.UNKNOWN
            currentWeightKg == null -> PaceStatus.UNKNOWN
            isAchieved -> PaceStatus.ACHIEVED
            today.isAfter(targetDate) -> PaceStatus.BEHIND
            else -> {
                val diff = weightFraction - timeFraction
                when {
                    diff > 0.05f -> PaceStatus.AHEAD
                    diff < -0.05f -> PaceStatus.BEHIND
                    else -> PaceStatus.ON_TRACK
                }
            }
        }
}
