package com.fatloss.diary.ui.common

import com.fatloss.diary.domain.model.WeightUnit
import kotlin.math.abs

/** 「-0.2 kg」/「+0.4 斤」；null 显示「—」。 */
fun formatWeightChange(changeKg: Double?, unit: WeightUnit): String {
    if (changeKg == null) return "—"
    val rounded = if (abs(changeKg) < 0.0001) 0.0 else changeKg
    val sign = when {
        rounded > 0.0 -> "+"
        rounded < 0.0 -> "-"
        else -> ""
    }
    return "$sign${unit.format(abs(rounded))} ${unit.label}"
}
