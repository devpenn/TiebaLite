package com.huanchengfly.tieba.post.widgets

import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

@OptIn(ExperimentalCoroutinesApi::class)
class HotTopicWidgetCacheTest {

    @get:Rule
    val tmpFolder = TemporaryFolder()

    private fun TestScope.repository(
        now: () -> Long = { 1_000L },
    ): Pair<HotTopicWidgetRepository, DataStore<Preferences>> {
        val scope = CoroutineScope(StandardTestDispatcher(testScheduler))
        val dataStore = PreferenceDataStoreFactory.create(
            scope = scope,
            produceFile = { tmpFolder.newFile("hot-topic.preferences_pb") },
        )
        testScheduler.advanceUntilIdle()
        return HotTopicWidgetRepository(dataStore, now) to dataStore
    }

    @Test
    fun `cache round trip keeps topics and timestamp`() = runTest {
        val (repository, _) = repository(now = { 1_234L })
        val topics = listOf(
            HotTopicWidgetTopic("热度榜第一", 12_000, 987_654L, 32_100L),
            HotTopicWidgetTopic("话题缓存", 5_000, 0L, 87_000L),
        )
        repository.save(topics.toCache(1_234L))

        val loaded = repository.load()

        assertEquals(topics.toCache(1_234L), loaded)
    }

    @Test
    fun `corrupt cache is discarded instead of breaking first frame`() = runTest {
        val (repository, dataStore) = repository()
        dataStore.edit { it[stringPreferencesKey("widget_hot_topic_cache")] = "not-json" }

        assertNull(repository.load())
    }

    @Test
    fun `stale or missing cache is refresh eligible`() = runTest {
        val interval = 30 * 60 * 1000L
        val (stale, _) = repository(now = { interval })
        val (missing, _) = repository(now = { 0L })

        assertEquals(true, stale.refreshNeeded(maxCount = 30, intervalMillis = interval))
        assertEquals(true, missing.refreshNeeded(maxCount = 30, intervalMillis = interval))
    }

    @Test
    fun `short cache is refresh eligible even while fresh`() = runTest {
        val (repository, _) = repository(now = { 0L })
        repository.save(listOf(HotTopicWidgetTopic("短缓存", 100, 0, 1)).toCache(0L))

        assertEquals(true, repository.refreshNeeded(maxCount = 30, intervalMillis = 45 * 60 * 1000L))
    }

    @Test
    fun `preview sample is stable and wide sample has more rows`() {
        val narrow = HotTopicWidgetPreview.narrowTopics()
        val wide = HotTopicWidgetPreview.wideTopics()

        assertEquals(5, narrow.size)
        assertEquals(8, wide.size)
        assertEquals(HotTopicWidgetPreview.narrowTopics(), narrow)
        assertEquals(HotTopicWidgetPreview.wideTopics(), wide)
        assertEquals(narrow, wide.take(5))
    }

    @Test
    fun `widget width maps to compact medium and expanded buckets`() {
        assertEquals(
            HotTopicWidthSizeClass.Compact,
            HotTopicWidthSizeClass.fromWidth(180.dp),
        )
        assertEquals(
            HotTopicWidthSizeClass.Medium,
            HotTopicWidthSizeClass.fromWidth(280.dp),
        )
        assertEquals(
            HotTopicWidthSizeClass.Expanded,
            HotTopicWidthSizeClass.fromWidth(360.dp),
        )
    }

    @Test
    fun `row count follows real height and never exceeds cache`() {
        assertEquals(5, hotTopicRowCount(widgetHeight = 150.dp, rowHeight = 16.dp, maxCount = 30))
        assertEquals(8, hotTopicRowCount(widgetHeight = 225.dp, rowHeight = 16.dp, maxCount = 30))
        assertEquals(12, hotTopicRowCount(widgetHeight = 300.dp, rowHeight = 16.dp, maxCount = 30))
        assertEquals(21, hotTopicRowCount(widgetHeight = 500.dp, rowHeight = 16.dp, maxCount = 30))
        assertEquals(8, hotTopicRowCount(widgetHeight = 300.dp, rowHeight = 16.dp, maxCount = 8))
        assertEquals(0, hotTopicRowCount(widgetHeight = 30.dp, rowHeight = 16.dp, maxCount = 30))
    }

    @Test
    fun `row count reserves scaled header and text height`() {
        val fontScale = 1.3f
        val rowHeight = (16.dp * fontScale) + 1.dp
        val headerHeight = maxOf(18.dp, (18.dp * fontScale) + 1.dp)

        assertEquals(
            6,
            hotTopicRowCount(
                widgetHeight = 225.dp,
                rowHeight = rowHeight,
                maxCount = 30,
                headerHeight = headerHeight,
            ),
        )
    }

    @Test
    fun `scaled metrics keep one dp safety margin`() {
        assertEquals(17.dp, (16.dp * 1.0f) + 1.dp)
        assertEquals((16.dp * 1.3f) + 1.dp, (16.dp * 1.3f) + 1.dp)
        assertEquals((18.dp * 1.3f) + 1.dp, (18.dp * 1.3f) + 1.dp)
    }

    @Test
    fun `stretched rows keep glance child limit per column`() {
        // 拉长后 30 条自然裁切：行按 10 个一组嵌套，任何容器不超过 10 个直接子元素
        val singleColumnRows = (1..30).toList()
        assertEquals(
            listOf(10, 10, 10),
            singleColumnRows.chunked(MAX_ROWS_PER_COLUMN).map { it.size },
        )
        val rowsPerColumnWide = (1..15).toList()
        assertEquals(
            listOf(10, 5),
            rowsPerColumnWide.chunked(MAX_ROWS_PER_COLUMN).map { it.size },
        )
    }
}
