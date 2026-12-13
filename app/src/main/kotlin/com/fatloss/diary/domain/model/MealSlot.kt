package com.fatloss.diary.domain.model

/** 一天里的四个餐次槽位，照片与热量都按它区分。 */
enum class MealSlot(val label: String) {
    BREAKFAST("早餐"),
    LUNCH("午餐"),
    DINNER("晚餐"),
    SNACK("加餐"),
}
