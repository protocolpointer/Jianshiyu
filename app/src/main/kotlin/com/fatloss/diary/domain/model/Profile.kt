package com.fatloss.diary.domain.model

/** 个人身体数据与偏好。身高用于 BMI，单位只影响展示。 */
data class Profile(
    val heightCm: Double? = null,
    val unit: WeightUnit = WeightUnit.KG,
)
