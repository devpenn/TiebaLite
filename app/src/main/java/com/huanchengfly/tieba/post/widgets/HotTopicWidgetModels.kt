package com.huanchengfly.tieba.post.widgets

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** 桌面话题榜的稳定展示模型，协议字段变化时缓存解析仍向前兼容。 */
@Serializable
internal data class HotTopicWidgetTopic(
    val name: String,
    val discussNum: Long,
    val threadId: Long,
    val topicId: Long,
)

/** 缓存聚合根：旧版本缓存缺失 updatedAt 时视为不可信数据。 */
@Serializable
internal data class HotTopicWidgetCache(
    @SerialName("topics") val topics: List<HotTopicWidgetTopic>,
    @SerialName("updated_at") val updatedAt: Long,
) {
    init {
        require(updatedAt >= 0) { "updatedAt must not be negative" }
    }

    fun displayLimit(count: Int): List<HotTopicWidgetTopic> = topics.take(count)
}

internal val HotTopicWidgetJson: Json = Json {
    ignoreUnknownKeys = true
    isLenient = true
}

internal fun List<HotTopicWidgetTopic>.toCache(fetchedAt: Long = System.currentTimeMillis()) =
    HotTopicWidgetCache(topics = this, updatedAt = fetchedAt)

internal fun HotTopicWidgetCache.encode(): String = HotTopicWidgetJson.encodeToString(this)

internal fun decodeHotTopicWidgetCache(json: String?): HotTopicWidgetCache? = runCatching {
    HotTopicWidgetJson.decodeFromString<HotTopicWidgetCache>(json.orEmpty())
}.getOrNull()
