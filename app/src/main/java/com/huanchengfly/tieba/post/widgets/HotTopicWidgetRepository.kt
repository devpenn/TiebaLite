package com.huanchengfly.tieba.post.widgets

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.dataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * 小组件缓存层。首帧永远只走 [load]；网络只在 [fetch] 中发生，
 * 拉取成功后一次原子写入条目与时间戳。
 */
internal class HotTopicWidgetRepository(
    private val dataStore: DataStore<Preferences>,
    private val now: () -> Long = System::currentTimeMillis,
) {

    suspend fun load(): HotTopicWidgetCache? = runCatching {
        val preferences = dataStore.data.first()
        decodeHotTopicWidgetCache(preferences[CacheKeys.topics])
    }.getOrNull()

    /**
     * 时间过期需要刷新；旧版本缓存不足 30 条也要补拉，
     * 否则已放置实例升级后会因数据池不足而在高组件里留白。
     */
    suspend fun refreshNeeded(maxCount: Int, intervalMillis: Long): Boolean {
        val cache = load() ?: return true
        return cache.topics.size < maxCount || now() - cache.updatedAt >= intervalMillis
    }

    /**
     * 只保留原接口的 [maxCount] 条，避免缓存池无意义膨胀。
     * 空结果视为失败，不覆盖旧缓存（陈旧数据好过空白）。
     */
    suspend fun fetch(maxCount: Int): HotTopicWidgetCache? {
        val fresh = runCatching { fetchWidgetTopics(maxCount) }.getOrNull().orEmpty()
        if (fresh.isEmpty()) return null
        val cache = fresh.toCache(now())
        save(cache)
        return cache
    }

    suspend fun save(cache: HotTopicWidgetCache) {
        val json = cache.encode()
        dataStore.edit { preferences ->
            preferences[CacheKeys.topics] = json
            preferences[CacheKeys.updatedAt] = cache.updatedAt
        }
    }

    private object CacheKeys {
        val topics = stringPreferencesKey("widget_hot_topic_cache")
        val updatedAt = longPreferencesKey("widget_hot_topic_updated_at")
    }
}

internal fun appHotTopicWidgetRepository(context: Context) =
    HotTopicWidgetRepository(context.applicationContext.dataStore)

internal suspend fun fetchWidgetTopics(maxCount: Int): List<HotTopicWidgetTopic> {
    val data = TiebaApi.getInstance().topicListFlow().first().data_
    val fromBang = data?.topic_bang?.topic_list.orEmpty().map {
        HotTopicWidgetTopic(it.topic_name, it.discuss_num, it.topic_tid, it.topic_id)
    }
    val fromList = data?.topic_list.orEmpty().map {
        // topicList 响应的 NewTopicList 只带 topic_id；主榜条目回落话题详情。
        HotTopicWidgetTopic(it.topic_name, it.discuss_num, 0L, it.topic_id)
    }
    // topic_bang 保留 topic_tid；有 tid 直跳帖子详情，无 tid 回落话题详情。
    val merged = fromList + fromBang
    return merged.distinctBy { it.topicId.takeIf { id -> id != 0L } ?: it.name }
        .filter { it.name.isNotBlank() }
        .take(maxCount)
}
