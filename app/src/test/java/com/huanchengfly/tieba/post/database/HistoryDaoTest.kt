package com.huanchengfly.tieba.post.database

import com.huanchengfly.tieba.post.models.database.History
import kotlinx.coroutines.flow.first
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [34])
class HistoryDaoTest : AppDatabaseFixture() {

    private val historyDao get() = database.historyDao()

    @Test
    fun upsertQueriesFlowAndDeleteHistoryClosure() = testBlocking {
        val beforeFirstUpsert = System.currentTimeMillis()
        historyDao.upsert(
            History(
                title = "Thread A",
                data = "thread-a",
                type = 1,
                timestamp = 1L,
                count = 99,
                extras = """{"old":true}""",
                avatar = "avatar-a-old",
                username = "user-a",
            ),
        )
        val afterFirstUpsert = System.currentTimeMillis()

        val inserted = historyDao.getByData("thread-a")!!
        assertEquals(1L, inserted.id)
        assertEquals(1, inserted.count)
        assertEquals(true, inserted.timestamp in beforeFirstUpsert..afterFirstUpsert)
        assertEquals(
            History(
                id = 1L,
                title = "Thread A",
                data = "thread-a",
                type = 1,
                timestamp = inserted.timestamp,
                count = 1,
                extras = """{"old":true}""",
                avatar = "avatar-a-old",
                username = "user-a",
            ),
            inserted,
        )

        val beforeUpdatedUpsert = System.currentTimeMillis()
        historyDao.upsert(
            History(
                title = "Thread A refreshed",
                data = "thread-a",
                type = 1,
                timestamp = 2L,
                count = 42,
                extras = """{"updated":true}""",
                avatar = "avatar-a-new",
                username = "user-a-new",
            ),
        )
        val afterUpdatedUpsert = System.currentTimeMillis()

        val updated = historyDao.getByData("thread-a")!!
        assertEquals(1L, updated.id)
        assertEquals(2, updated.count)
        assertEquals(true, updated.timestamp in beforeUpdatedUpsert..afterUpdatedUpsert)
        assertEquals(
            History(
                id = 1L,
                title = "Thread A refreshed",
                data = "thread-a",
                type = 1,
                timestamp = updated.timestamp,
                count = 2,
                extras = """{"updated":true}""",
                avatar = "avatar-a-new",
                username = "user-a-new",
            ),
            updated,
        )

        val historyB = History(
            title = "Thread B",
            data = "thread-b",
            type = 1,
            timestamp = beforeFirstUpsert - 10L,
            count = 5,
        )
        val historyC = History(
            title = "Thread C",
            data = "thread-c",
            type = 1,
            timestamp = beforeFirstUpsert - 20L,
            count = 1,
        )
        val forumHistory = History(
            title = "Forum D",
            data = "forum-d",
            type = 2,
            timestamp = beforeFirstUpsert - 30L,
        )
        assertEquals(2L, historyDao.insert(historyB))
        assertEquals(3L, historyDao.insert(historyC))
        assertEquals(4L, historyDao.insert(forumHistory))

        val expectedHistoryB = historyB.copy(id = 2L)
        val expectedHistoryC = historyC.copy(id = 3L)
        val expectedForumHistory = forumHistory.copy(id = 4L)
        assertEquals(
            listOf(updated, expectedHistoryB, expectedHistoryC, expectedForumHistory),
            historyDao.getAll(),
        )
        assertEquals(
            listOf(updated, expectedHistoryB, expectedHistoryC),
            historyDao.getByType(type = 1),
        )
        assertEquals(
            listOf(updated, expectedHistoryB),
            historyDao.getFlowByType(type = 1, pageSize = 2).first(),
        )

        historyDao.deleteById(2L)
        assertNull(historyDao.getByData("thread-b"))
        assertEquals(
            listOf(updated, expectedHistoryC, expectedForumHistory),
            historyDao.getAll(),
        )

        historyDao.deleteAll()
        assertNull(historyDao.getByData("thread-a"))
        assertEquals(emptyList<History>(), historyDao.getAll())
    }
}
