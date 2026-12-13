package com.fatloss.diary.domain.model

/** 模型识别出的一道菜。 */
data class FoodItem(
    val name: String,
    val portion: String,
    val kcal: Int,
)

/**
 * 一顿饭的整体估算。
 *
 * 模型输出的是 JSON 文本，可能带着 ```json 围栏、前后寒暄，
 * 甚至偶尔漏字段，所以解析要宽松，解析不了就返回 null 让界面报错，
 * 绝不能瞎填一个数字进用户的记录里。
 */
data class FoodAnalysis(
    val foods: List<FoodItem>,
    val totalKcal: Int,
    val note: String,
) {
    val isEmpty: Boolean get() = foods.isEmpty()
}

object FoodAnalysisParser {

    fun parse(raw: String?): FoodAnalysis? {
        if (raw.isNullOrBlank()) return null
        val start = raw.indexOf('{')
        val end = raw.lastIndexOf('}')
        if (start < 0 || end <= start) return null

        val json = runCatching { org.json.JSONObject(raw.substring(start, end + 1)) }
            .getOrNull() ?: return null

        val array = json.optJSONArray("foods") ?: org.json.JSONArray()
        val foods = ArrayList<FoodItem>(array.length())
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val name = item.optString("name").trim()
            if (name.isEmpty()) continue
            foods += FoodItem(
                name = name,
                portion = item.optString("portion").trim(),
                kcal = item.optInt("kcal", 0).coerceAtLeast(0),
            )
        }

        val declared = json.optInt("total_kcal", -1)
        val total = if (declared > 0) declared else foods.sumOf { it.kcal }

        return FoodAnalysis(
            foods = foods,
            totalKcal = total.coerceAtLeast(0),
            note = json.optString("note").trim(),
        )
    }
}
