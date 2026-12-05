package com.huanchengfly.tieba.post.widgets

import androidx.compose.ui.unit.DpSize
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

        assertEquals(true, stale.updatedBefore(interval))
        assertEquals(true, missing.updatedBefore(interval))
    }

    @Test
    fun `preview sample is stable and wide sample has more rows`() {
        val narrow = HotTopicWidgetPreview.narrowTopics()
        val wide = HotTopicWidgetPreview.wideTopics()

        assertEquals(3, narrow.size)
        assertEquals(8, wide.size)
        assertEquals(HotTopicWidgetPreview.narrowTopics(), narrow)
        assertEquals(HotTopicWidgetPreview.wideTopics(), wide)
        assertEquals(narrow, wide.take(3))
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
    fun `responsive sizes expose compact medium and expanded slots`() {
        val sizes = HotTopicWidgetBase.RESPONSIVE_SIZES

        assertEquals(
            setOf(DpSize(180.dp, 150.dp), DpSize(280.dp, 150.dp), DpSize(360.dp, 150.dp)),
            sizes,
        )
    }
}
