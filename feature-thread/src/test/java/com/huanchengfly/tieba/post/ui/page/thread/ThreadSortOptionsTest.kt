package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.pbFloor.PbFloorRequestData
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponseData
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbSortType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadSortOptionsTest {

    private fun data(sortType: Int, vararg options: Int) = PbPageResponseData(
        sort_type = sortType,
        pb_sort_info = options.map { PbSortType(sort_type = it, sort_name = "") },
    )

    @Test
    fun `applied sort follows server value`() {
        assertEquals(
            ThreadSortType.SORT_TYPE_ASC,
            data(sortType = ThreadSortType.SORT_TYPE_ASC).appliedSortType(
                requested = ThreadSortType.SORT_TYPE_HOT
            )
        )
        assertEquals(
            ThreadSortType.SORT_TYPE_HOT,
            data(sortType = ThreadSortType.SORT_TYPE_HOT).appliedSortType(
                requested = ThreadSortType.SORT_TYPE_HOT
            )
        )
    }

    @Test
    fun `unknown server sort falls back to requested`() {
        assertEquals(
            ThreadSortType.SORT_TYPE_HOT,
            data(sortType = 7).appliedSortType(requested = ThreadSortType.SORT_TYPE_HOT)
        )
    }

    @Test
    fun `sub post preview is hidden only in hot sort`() {
        assertFalse(showSubPostPreview(ThreadSortType.SORT_TYPE_HOT))
        assertTrue(showSubPostPreview(ThreadSortType.SORT_TYPE_ASC))
        assertTrue(showSubPostPreview(ThreadSortType.SORT_TYPE_DESC))
    }

    @Test
    fun `sort options follow server order and drop unknown values`() {
        assertEquals(
            listOf(
                ThreadSortType.SORT_TYPE_HOT,
                ThreadSortType.SORT_TYPE_ASC,
                ThreadSortType.SORT_TYPE_DESC
            ),
            data(ThreadSortType.SORT_TYPE_ASC, 2, 0, 1).sortOptionsOrNull()
        )
        assertEquals(
            listOf(ThreadSortType.SORT_TYPE_ASC, ThreadSortType.SORT_TYPE_DESC),
            data(ThreadSortType.SORT_TYPE_ASC, 0, 7, 1).sortOptionsOrNull()
        )
        assertNull(data(ThreadSortType.SORT_TYPE_ASC).sortOptionsOrNull())
    }

    @Test
    fun `floor sort is encoded as protobuf field 19`() {
        val hot = PbFloorRequestData(kz = 1L, pid = 2L, pn = 1, sort = 2).encode().toHex()
        // tag(19, varint) = 98 01，取值 02：与线上实测被服务端接受的请求一致
        assertTrue(hot, hot.endsWith("980102"))

        val asc = PbFloorRequestData(kz = 1L, pid = 2L, pn = 1, sort = 0).encode().toHex()
        assertFalse(asc, asc.contains("9801"))

        val desc = PbFloorRequestData(kz = 1L, pid = 2L, pn = 1, sort = 1).encode().toHex()
        assertTrue(desc, desc.endsWith("980101"))
    }

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
