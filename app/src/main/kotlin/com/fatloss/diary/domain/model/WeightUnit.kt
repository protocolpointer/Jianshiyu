package com.fatloss.diary.domain.model

/**
 * 体重显示单位。数据库一律存 kg，单位只在输入和展示时换算，
 * 避免同一份数据混着两种单位导致进度算错。
 */
enum class WeightUnit(val label: String) {
    KG("kg"),
    JIN("斤");

    /** 1 斤 = 0.5 kg */
    fun fromKg(kg: Double): Double = when (this) {
        KG -> kg
        JIN -> kg * 2.0
    }

    fun toKg(value: Double): Double = when (this) {
        KG -> value
        JIN -> value / 2.0
    }

    /** 输入框里每次 +/- 的步长（以本单位的数字计） */
    val step: Double
        get() = 0.1

    fun format(kg: Double?): String = kg?.let { "%.1f".format(fromKg(it)) } ?: "—"

    fun formatWithUnit(kg: Double?): String = kg?.let { "${format(it)} $label" } ?: "—"

    /** 换算差值（如「已减 kg」）用，避免经过格式化。 */
    fun diffFromKg(deltaKg: Double): Double = fromKg(deltaKg)

    companion object {
        fun fromName(name: String?): WeightUnit =
            entries.firstOrNull { it.name == name } ?: KG
    }
}
