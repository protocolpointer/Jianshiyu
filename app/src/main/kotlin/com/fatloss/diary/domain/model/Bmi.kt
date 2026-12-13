package com.fatloss.diary.domain.model

import kotlin.math.roundToInt

enum class BmiCategory(val label: String) {
    UNDERWEIGHT("偏瘦"),
    NORMAL("正常"),
    OVERWEIGHT("超重"),
    OBESE("肥胖"),
}

/**
 * BMI 采用中国成人标准：
 * < 18.5 偏瘦 · 18.5–23.9 正常 · 24–27.9 超重 · ≥ 28 肥胖
 */
data class BmiResult(val value: Double, val category: BmiCategory) {
    val text: String
        get() = "%.1f".format(value)
}

object Bmi {

    const val MIN_HEIGHT_CM = 100.0
    const val MAX_HEIGHT_CM = 250.0

    fun isValidHeight(heightCm: Double?): Boolean =
        heightCm != null && heightCm in MIN_HEIGHT_CM..MAX_HEIGHT_CM

    /** 身高或体重缺失时返回 null，界面据此隐藏 BMI 卡。 */
    fun of(weightKg: Double?, heightCm: Double?): BmiResult? {
        if (!isValidHeight(heightCm)) return null
        if (weightKg == null || weightKg <= 0.0) return null
        val meters = heightCm!! / 100.0
        val value = weightKg / (meters * meters)
        return BmiResult(value = value, category = categoryOf(value))
    }

    fun categoryOf(value: Double): BmiCategory = when {
        value < 18.5 -> BmiCategory.UNDERWEIGHT
        value < 24.0 -> BmiCategory.NORMAL
        value < 28.0 -> BmiCategory.OVERWEIGHT
        else -> BmiCategory.OBESE
    }

    /** 落在 0..1 的位置，用于进度条打点；30 封顶。 */
    fun scalePosition(value: Double): Float =
        ((value - 14.0) / (30.0 - 14.0)).coerceIn(0.0, 1.0).toFloat()

    fun percent(value: Double): Int = (value * 100).roundToInt()
}
