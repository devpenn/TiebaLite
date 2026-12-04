package com.huanchengfly.tieba.post.database

import com.huanchengfly.tieba.post.models.database.Account
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = android.app.Application::class, sdk = [34])
class AccountDaoTest : AppDatabaseFixture() {

    private val accountDao get() = database.accountDao()

    @Test
    fun insertQueriesByIdAndUid() = testBlocking {
        val account = Account(
            uid = "10000",
            name = "tieba-user",
            bduss = "BDUSS-10000",
            tbs = "TBS-1",
            portrait = "portrait-10000",
            sToken = "STOKEN-1",
            cookie = "cookie-10000",
            nameShow = "Displayed User",
            loadSuccess = true,
            uuid = "uuid-10000",
            zid = "zid-10000",
        )

        assertEquals(1L, accountDao.insert(account))

        val expected = account.copy(id = 1)
        assertEquals(expected, accountDao.getById(1))
        assertEquals(expected, accountDao.getByUid("10000"))
        assertEquals(listOf(expected), accountDao.getAll())
    }

    @Test
    fun upsertInsertsUpdatesAndDeletesByUid() = testBlocking {
        val first = Account(
            uid = "20000",
            name = "old-name",
            bduss = "BDUSS-20000",
            tbs = "old-tbs",
            portrait = "old-portrait",
            sToken = "old-stoken",
            cookie = "old-cookie",
            nameShow = "Old Display",
            intro = "old intro",
            loadSuccess = false,
            uuid = "old-uuid",
            zid = "old-zid",
        )

        assertEquals(1L, accountDao.upsertByUid(first.copy(id = 123)))
        assertEquals(first.copy(id = 1), accountDao.getByUid("20000"))

        val second = Account(uid = "20001", name = "second", bduss = "BDUSS-20001")
        assertEquals(2L, accountDao.upsertByUid(second.copy(id = 456)))

        val updated = first.copy(
            name = "new-name",
            bduss = "BDUSS-20000-refreshed",
            tbs = "new-tbs",
            portrait = "new-portrait",
            sToken = "new-stoken",
            cookie = "new-cookie",
            nameShow = "New Display",
            intro = "new intro",
            sex = "male",
            loadSuccess = true,
            uuid = "new-uuid",
            zid = "new-zid",
        )
        assertEquals(1L, accountDao.upsertByUid(updated.copy(id = 999)))

        val expectedFirst = updated.copy(id = 1)
        val expectedSecond = second.copy(id = 2)
        assertEquals(expectedFirst, accountDao.getById(1))
        assertEquals(expectedFirst, accountDao.getByUid("20000"))
        assertEquals(listOf(expectedFirst, expectedSecond), accountDao.getAll())

        accountDao.deleteByUid("20000")
        assertNull(accountDao.getById(1))
        assertNull(accountDao.getByUid("20000"))
        assertEquals(listOf(expectedSecond), accountDao.getAll())
    }
}
