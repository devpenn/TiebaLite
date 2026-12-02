package com.huanchengfly.tieba.post.utils

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * 长按翻译：调用可配置的翻译端点。
 *
 * 默认端点为 Google 翻译免费接口（auto → zh-CN，响应形如
 * `[[["译文","原文",null,...],...]`），可在设置中替换为任意自建翻译服务，
 * 只要求「端点 URL + 文本参数（URL 追加）返回 JSON 二维数组」这一形态。
 */
object TranslationUtil {
    const val DEFAULT_ENDPOINT =
        "https://translate.googleapis.com/translate_a/single?client=gtx&sl=auto&tl=zh-CN&dt=t&q="

    private val okHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun translate(text: String, endpoint: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(text.isNotBlank()) { "empty text" }
                val request = Request.Builder()
                    .url(endpoint + URLEncoder.encode(text, "UTF-8"))
                    .build()
                okHttpClient.newCall(request).execute().use { response ->
                    require(response.isSuccessful) { "HTTP ${response.code}" }
                    val body = response.body?.string() ?: error("empty body")
                    val array = JSONArray(body)
                    val segments = array.getJSONArray(0)
                    buildString {
                        for (i in 0 until segments.length()) {
                            append(segments.getJSONArray(i).getString(0))
                        }
                    }
                }
            }
        }
}
