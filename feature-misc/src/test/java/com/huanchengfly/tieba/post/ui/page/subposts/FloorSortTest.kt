package com.huanchengfly.tieba.post.ui.page.subposts

import com.huanchengfly.tieba.post.api.models.protos.Anti
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.arch.wrapImmutable
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloorSortTest {

    @Test
    fun `desc sort is offered only when logged in`() {
        assertEquals(
            listOf(FloorSortType.SORT_TYPE_HOT, FloorSortType.SORT_TYPE_ASC),
            floorSortOptions(loggedIn = false)
        )
        assertEquals(
            listOf(
                FloorSortType.SORT_TYPE_HOT,
                FloorSortType.SORT_TYPE_ASC,
                FloorSortType.SORT_TYPE_DESC
            ),
            floorSortOptions(loggedIn = true)
        )
    }

    @Test
    fun `descending order is detected from server times`() {
        assertTrue(isDescendingByTime(listOf(9, 7, 7, 3)))
        assertTrue(isDescendingByTime(listOf(5, 5, 5)))
        assertTrue(isDescendingByTime(listOf(5)))
        assertTrue(isDescendingByTime(emptyList()))
    }

    @Test
    fun `ascending or mixed order is not descending`() {
        assertFalse(isDescendingByTime(listOf(1, 2, 3)))
        assertFalse(isDescendingByTime(listOf(5, 6, 2)))
    }

    @Test
    fun `rejected desc load reports asc as current sort`() {
        val state = SubPostsPartialChange.Load.Success(
            anti = Anti().wrapImmutable(),
            forum = SimpleForum().wrapImmutable(),
            thread = ThreadInfo().wrapImmutable(),
            post = Post().wrapImmutable(),
            postContentRenders = persistentListOf(),
            subPosts = persistentListOf(),
            hasMore = false,
            currentPage = 1,
            totalPage = 1,
            totalCount = 0,
            sortType = FloorSortType.SORT_TYPE_ASC,
            sortRejected = true,
        ).reduce(SubPostsUiState(sortType = FloorSortType.SORT_TYPE_DESC))

        assertEquals(FloorSortType.SORT_TYPE_ASC, state.sortType)
    }
}
