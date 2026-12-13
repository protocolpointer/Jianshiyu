package com.fatloss.diary.domain.model

enum class Sex(val label: String) {
    MALE("男"),
    FEMALE("女"),
}

/**
 * 基础代谢（BMR）参考值，Mifflin-St Jeor 公式：
 *   男：10×kg + 6.25×cm − 5×年龄 + 5
 *   女：10×kg + 6.25×cm − 5×年龄 − 161
 *
 * 这是「躺着不动一天要烧多少」，不含活动。
 * 误差本身有 ±10% 左右，所以只作为参考值展示，不做任何自动判断。
 */
object Bmr {

    const val MIN_AGE = 10
    const val MAX_AGE = 100

    fun of(
        weightKg: Double?,
        heightCm: Double?,
        ageYears: Int?,
        sex: Sex?,
    ): Int? {
        if (weightKg == null || weightKg <= 0) return null
        if (heightCm == null || !Bmi.isValidHeight(heightCm)) return null
        if (ageYears == null || ageYears !in MIN_AGE..MAX_AGE) return null
        if (sex == null) return null

        val base = 10.0 * weightKg + 6.25 * heightCm - 5.0 * ageYears
        val kcal = when (sex) {
            Sex.MALE -> base + 5.0
            Sex.FEMALE -> base - 161.0
        }
        return Math.round(kcal).toInt()
    }

    fun isValidAge(age: Int?): Boolean = age != null && age in MIN_AGE..MAX_AGE
}
