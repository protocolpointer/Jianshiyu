package com.fatloss.diary.domain.model

/** 个人身体数据与偏好。身高/性别/年龄用于 BMI 与基础代谢，单位只影响展示。 */
data class Profile(
    val heightCm: Double? = null,
    val unit: WeightUnit = WeightUnit.KG,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 30,
    val sex: Sex? = null,
    val activityLevel: ActivityLevel? = null,
    val age: Int? = null,
) {
    val reminderText: String
        get() = "%02d:%02d".format(reminderHour, reminderMinute)
}
