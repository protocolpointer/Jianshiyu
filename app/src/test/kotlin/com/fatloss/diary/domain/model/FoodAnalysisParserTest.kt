package com.fatloss.diary.domain.model

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FoodAnalysisParserTest {

    @Test
    fun `parses plain json`() {
        val raw = """{"foods":[{"name":"米饭","portion":"一碗","kcal":230},
            {"name":"鸡胸","portion":"150g","kcal":165}],"total_kcal":395,"note":"蛋白质够"}"""
        val result = FoodAnalysisParser.parse(raw)!!
        assertEquals(2, result.foods.size)
        assertEquals("米饭", result.foods[0].name)
        assertEquals(395, result.totalKcal)
        assertEquals("蛋白质够", result.note)
    }

    @Test
    fun `parses json wrapped in code fence`() {
        val raw = "```json\n{\"foods\":[{\"name\":\"鸡蛋\",\"portion\":\"两个\",\"kcal\":140}],\"total_kcal\":140,\"note\":\"\"}\n```"
        val result = FoodAnalysisParser.parse(raw)!!
        assertEquals(1, result.foods.size)
        assertEquals(140, result.totalKcal)
    }

    @Test
    fun `ignores chit chat around json`() {
        val raw = "好的，我看了一下：{\"foods\":[],\"total_kcal\":0,\"note\":\"图中没有食物\"} 希望有帮助！"
        val result = FoodAnalysisParser.parse(raw)!!
        assertTrue(result.isEmpty)
        assertEquals(0, result.totalKcal)
        assertEquals("图中没有食物", result.note)
    }

    @Test
    fun `missing total falls back to sum`() {
        val raw = """{"foods":[{"name":"苹果","portion":"一个","kcal":90},
            {"name":"酸奶","portion":"一杯","kcal":120}]}"""
        val result = FoodAnalysisParser.parse(raw)!!
        assertEquals(210, result.totalKcal)
    }

    @Test
    fun `skips items without name and clamps negative kcal`() {
        val raw = """{"foods":[{"portion":"一碗","kcal":100},
            {"name":"面条","portion":"一碗","kcal":-5}],"total_kcal":-1}"""
        val result = FoodAnalysisParser.parse(raw)!!
        assertEquals(1, result.foods.size)
        assertEquals(0, result.foods[0].kcal)
        assertEquals(0, result.totalKcal)
    }

    @Test
    fun `returns null on garbage`() {
        assertNull(FoodAnalysisParser.parse("抱歉，我看不清这张图"))
        assertNull(FoodAnalysisParser.parse(""))
        assertNull(FoodAnalysisParser.parse(null))
        assertNull(FoodAnalysisParser.parse("{不是合法 json}"))
    }

    @Test
    fun `tolerates string numbers`() {
        val raw = """{"foods":[{"name":"包子","portion":"一个","kcal":"230"}],"total_kcal":"230"}"""
        val result = FoodAnalysisParser.parse(raw)!!
        assertEquals(230, result.foods[0].kcal)
        assertEquals(230, result.totalKcal)
    }
}
