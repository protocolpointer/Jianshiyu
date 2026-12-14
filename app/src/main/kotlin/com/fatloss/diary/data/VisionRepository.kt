package com.fatloss.diary.data

import android.content.Context
import com.fatloss.diary.domain.model.FoodAnalysis
import com.fatloss.diary.domain.model.FoodAnalysisParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64

/**
 * 拍照识别热量：把图片发给火山方舟的豆包视觉模型，拿回结构化结果。
 *
 * 这是**唯一会联网**的功能，需要用户在「我的」里自己填 API Key 才会启用。
 * 没填 Key 时整条链路不会被触发，照片始终只留在本机。
 */
class VisionRepository(private val context: Context) {

    fun apiKey(): String = prefs().getString(KEY_API, "").orEmpty()

    fun isConfigured(): Boolean = apiKey().isNotBlank()

    fun saveApiKey(key: String) {
        prefs().edit().putString(KEY_API, key.trim()).apply()
    }

    /** 调用模型分析一张餐次照片。成功返回解析结果，失败返回可读的错误信息。 */
    suspend fun analyze(imageBytes: ByteArray): Result<FoodAnalysis> = withContext(Dispatchers.IO) {
        val key = apiKey()
        if (key.isBlank()) {
            return@withContext Result.failure(VisionException(MISSING_KEY_MESSAGE))
        }

        val body = JSONObject().apply {
            put("model", MODEL)
            put("thinking", JSONObject().put("type", "disabled"))
            put(
                "input",
                JSONArray().put(
                    JSONObject().apply {
                        put("role", "user")
                        put(
                            "content",
                            JSONArray()
                                .put(
                                    JSONObject().apply {
                                        put("type", "input_image")
                                        put("image_url", "data:image/jpeg;base64,${encode(imageBytes)}")
                                    },
                                )
                                .put(
                                    JSONObject().apply {
                                        put("type", "input_text")
                                        put("text", PROMPT)
                                    },
                                ),
                        )
                    },
                ),
            )
        }

        runCatching {
            val raw = post(key, body.toString())
            val text = extractText(raw)
            FoodAnalysisParser.parse(text)
                ?: throw VisionException("模型返回的格式看不懂，可以再试一次")
        }.recoverCatching { e ->
            throw VisionException(friendlyMessage(e), e)
        }
    }

    private fun post(key: String, payload: String): String {
        val connection = (URL(ENDPOINT).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 60_000
            doOutput = true
            setRequestProperty("Authorization", "Bearer $key")
            setRequestProperty("Content-Type", "application/json")
        }
        try {
            connection.outputStream.use { it.write(payload.toByteArray()) }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (code !in 200..299) {
                throw VisionException(describeHttpError(code, text))
            }
            return text
        } finally {
            connection.disconnect()
        }
    }

    /** 从 Responses API 的输出里把 assistant 的文本捞出来。 */
    private fun extractText(raw: String): String {
        val root = JSONObject(raw)
        val output = root.optJSONArray("output") ?: return ""
        val texts = StringBuilder()
        for (i in 0 until output.length()) {
            val item = output.optJSONObject(i) ?: continue
            if (item.optString("type") != "message") continue
            val content = item.optJSONArray("content") ?: continue
            for (j in 0 until content.length()) {
                val part = content.optJSONObject(j) ?: continue
                if (part.optString("type") == "output_text") {
                    texts.append(part.optString("text"))
                }
            }
        }
        return texts.toString()
    }

    private fun describeHttpError(code: Int, body: String): String {
        val detail = runCatching {
            JSONObject(body).optJSONObject("error")?.optString("message").orEmpty()
        }.getOrDefault("")
        val base = when (code) {
            401, 403 -> "API Key 无效或没有权限"
            429 -> "调用太频繁，等一会儿再试"
            in 500..599 -> "服务端出错了，稍后再试"
            else -> "请求失败（HTTP $code）"
        }
        return if (detail.isBlank()) base else "$base：${detail.take(80)}"
    }

    private fun friendlyMessage(error: Throwable): String = when (error) {
        is VisionException -> error.message ?: "识别失败"
        is java.net.SocketTimeoutException -> "网络超时，换张图或稍后再试"
        is java.net.UnknownHostException -> "连不上服务器，检查一下网络"
        else -> "识别失败：${error.message?.take(60) ?: error.javaClass.simpleName}"
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun prefs() = context.getSharedPreferences("vision", Context.MODE_PRIVATE)

    companion object {
        private const val ENDPOINT = "https://ark.cn-beijing.volces.com/api/v3/responses"
        private const val MODEL = "doubao-seed-2-1-pro-260915"
        private const val KEY_API = "api_key"

        /** 没配 Key 时的统一提示，界面据此显示申请指引。 */
        const val MISSING_KEY_MESSAGE = "还没有配置 API Key"

        private const val PROMPT = """你是饮食热量分析助手。看这张照片，识别里面的食物，并按下面的 JSON 返回，不要输出别的内容：
{"foods":[{"name":"食物名","portion":"数量（约多少g/ml）","kcal":数字}],"total_kcal":数字,"note":"一句话提醒"}
规则：
- portion 必须同时写数量和大约重量，如「1盘（约250g）」「1个（约50g）」「1碗（约250ml）」；只知道数量时也要给一个估算克数
- 只能填你能从图里看到的食物，看不清就把 portion 写成"看不清"，kcal 给保守估计
- 没有食物就返回 {"foods":[],"total_kcal":0,"note":"图中没有食物"}
- 中文回答，kcal 只写数字"""
    }
}

class VisionException(message: String, cause: Throwable? = null) : Exception(message, cause)
