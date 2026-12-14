package com.fatloss.diary.domain.model

/**
 * 活动水平系数，用于把基础代谢换算成每日总消耗（TDEE = BMR × 系数）。
 *
 * 系数取自通行的 Harris-Benedict / Mifflin 活动分级，属于粗估：
 * 同一档位内部差异可能就有 ±10%，所以只用来说明「大概什么量级」。
 */
enum class ActivityLevel(
    val label: String,
    val factor: Double,
    val description: String,
) {
    SEDENTARY("久坐", 1.2, "几乎不动，大部分时间坐着、躺着，很少出门，无刻意运动"),
    LIGHT("轻度", 1.375, "日常上班 / 上学，少量走动，日常步数 4k–6k，当天不额外运动"),
    MODERATE("中度", 1.55, "日常走动较多（6k–10k 步），或有 30–60 分钟轻运动"),
    HIGH("高度", 1.725, "每日大量步行（10k 步以上），或 60 分钟以上中等强度运动"),
    EXTREME("高强度", 1.9, "长时间体力劳作、连续大强度运动、一天分两次训练"),
    ;

    companion object {
        fun fromName(name: String?): ActivityLevel? = entries.firstOrNull { it.name == name }
    }
}

/** 由基础代谢推算每日消耗与减脂建议摄入。 */
object Energy {

    /** 默认温和缺口，单位大卡。 */
    const val DEFAULT_DEFICIT = 500

    fun tdee(bmrKcal: Int?, level: ActivityLevel?): Int? {
        if (bmrKcal == null || level == null) return null
        return Math.round(bmrKcal * level.factor).toInt()
    }

    /**
     * 当天总消耗 = 活动消耗（BMR × 活动系数） + 锻炼消耗。
     * 活动系数已经包含了日常活动，锻炼是额外加的；没有锻炼时就是原来的 TDEE。
     */
    fun burned(tdeeKcal: Int?, exerciseKcal: Int?): Int? {
        if (tdeeKcal == null) return null
        return tdeeKcal + (exerciseKcal ?: 0).coerceAtLeast(0)
    }

    /** 减脂建议摄入；兜一个 1000 大卡的下限，避免算出离谱的低值。 */
    fun cutTarget(tdeeKcal: Int?, deficitKcal: Int = DEFAULT_DEFICIT): Int? {
        if (tdeeKcal == null) return null
        return (tdeeKcal - deficitKcal).coerceAtLeast(1000)
    }
}
