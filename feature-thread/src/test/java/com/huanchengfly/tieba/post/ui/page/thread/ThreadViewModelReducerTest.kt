package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.Anti
import com.huanchengfly.tieba.post.api.models.protos.Agree
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.updateAgreeStatus
import com.huanchengfly.tieba.post.arch.wrapImmutable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThreadViewModelReducerTest {

    private fun postItem(id: Long, hasAgree: Int = 0): PostItemData {
        val post = Post(
            id = id,
            agree = Agree(hasAgree = hasAgree),
        )
        return PostItemData(post = post.wrapImmutable())
    }

    @Test
    fun `init success starts refreshing and seeds first post`() {
        val threadInfo = ThreadInfo(id = 10L, createTime = 123)
        val author = com.huanchengfly.tieba.post.api.models.protos.User(id = 20L)
        val state = Init.Success(
            title = "title",
            author = author,
            threadInfo = threadInfo,
            firstPostContentRenders = emptyList(),
            postId = 30L,
            seeLz = true,
            sortType = ThreadSortType.SORT_TYPE_DESC,
        ).reduce(ThreadUiState())

        assertTrue(state.isRefreshing)
        assertFalse(state.isError)
        assertNull(state.error)
        assertEquals("title", state.title)
        assertEquals(30L, state.postId)
        assertTrue(state.seeLz)
        assertEquals(ThreadSortType.SORT_TYPE_DESC, state.sortType)
        assertEquals(20L, state.author?.get { id })
        assertEquals(10L, state.threadInfo?.get { id })
        assertEquals(1, state.firstPost?.get { floor })
    }

    @Test
    fun `init failure marks error and preserves refreshing`() {
        val error = IllegalStateException("init failed")
        val state = Init.Failure(error).reduce(ThreadUiState(isRefreshing = true))

        assertTrue(state.isRefreshing)
        assertTrue(state.isError)
        assertEquals(error, state.error?.get())
    }

    @Test
    fun `load start marks refreshing only`() {
        val old = ThreadUiState(isRefreshing = false, error = IllegalStateException("old").wrapImmutable())
        val state = Load.Start.reduce(old)

        assertTrue(state.isRefreshing)
        assertFalse(state.isError)
        assertEquals(old.error, state.error)
        assertEquals(old.data, state.data)
    }

    @Test
    fun `load success consumes post list and clears refreshing`() {
        val old = ThreadUiState(isRefreshing = true, firstPost = Post(id = 99L).wrapImmutable())
        val state = Load.Success(
            title = "loaded",
            author = com.huanchengfly.tieba.post.api.models.protos.User(),
            user = com.huanchengfly.tieba.post.api.models.protos.User(),
            firstPost = null,
            data = listOf(postItem(1), postItem(2)),
            threadInfo = ThreadInfo(),
            forum = SimpleForum(),
            anti = Anti(),
            currentPage = 1,
            totalPage = 3,
            hasMore = true,
            nextPagePostId = 2L,
            hasPrevious = false,
            firstPostContentRenders = null,
            postId = 0L,
            seeLz = false,
            sortType = ThreadSortType.SORT_TYPE_DEFAULT,
        ).reduce(old)

        assertFalse(state.isRefreshing)
        assertFalse(state.isError)
        assertEquals(listOf(1L, 2L), state.data.map { it.post.get { id } })
        assertEquals(99L, state.firstPost?.get { id })
    }

    @Test
    fun `load failure marks error and clears refreshing`() {
        val error = IllegalStateException("load failed")
        val state = Load.Failure(error).reduce(ThreadUiState(isRefreshing = true))

        assertFalse(state.isRefreshing)
        assertTrue(state.isError)
        assertEquals(error, state.error?.get())
    }

    @Test
    fun `agree thread start updates thread agree flag`() {
        val threadInfo = ThreadInfo(id = 1L, agree = Agree(hasAgree = 0, diffAgreeNum = 5))
        val old = ThreadUiState(threadInfo = threadInfo.wrapImmutable())
        val state = AgreeThread.Start(hasAgree = true).reduce(old)

        assertEquals(1, state.threadInfo?.get { agree?.hasAgree })
        assertEquals(6L, state.threadInfo?.get { agree?.diffAgreeNum })
    }

    @Test
    fun `agree thread success preserves failure-independent result`() {
        val threadInfo = ThreadInfo(id = 1L, agree = Agree(hasAgree = 1, diffAgreeNum = 9))
        val old = ThreadUiState(threadInfo = threadInfo.wrapImmutable())
        val state = AgreeThread.Success(hasAgree = false).reduce(old)

        assertEquals(0, state.threadInfo?.get { agree?.hasAgree })
        assertEquals(8L, state.threadInfo?.get { agree?.diffAgreeNum })
    }

    @Test
    fun `agree post success updates only target post`() {
        val old = ThreadUiState(
            data = persistentListOf(postItem(1), postItem(2, hasAgree = 0)),
        )
        val state = AgreePost.Success(postId = 2L, hasAgree = true).reduce(old)

        assertEquals(0, state.data.first().post.get { agree?.hasAgree })
        assertEquals(1, state.data.last().post.get { agree?.hasAgree })
    }

    @Test
    fun `delete post success removes matched post only`() {
        val old = ThreadUiState(
            data = persistentListOf(postItem(1), postItem(2), postItem(3)),
        )
        val state = DeletePost.Success(postId = 2L).reduce(old)

        assertEquals(listOf(1L, 3L), state.data.map { it.post.get { id } })
    }

    @Test
    fun `delete thread failure keeps state unchanged`() {
        val old = ThreadUiState(data = persistentListOf(postItem(1)))
        val state = DeleteThread.Failure(errorCode = 7, errorMessage = "blocked").reduce(old)

        assertEquals(old, state)
    }

    private fun firstPageSuccess(sortType: Int, appliedSortType: Int, sortOptions: ImmutableList<Int>?) =
        LoadFirstPage.Success(
            title = "t",
            author = com.huanchengfly.tieba.post.api.models.protos.User(),
            data = emptyList(),
            threadInfo = ThreadInfo(),
            currentPage = 1,
            totalPage = 1,
            hasMore = false,
            nextPagePostId = 0L,
            hasPrevious = false,
            firstPostContentRenders = emptyList(),
            postId = 0L,
            seeLz = false,
            sortType = sortType,
            appliedSortType = appliedSortType,
            sortOptions = sortOptions,
        )

    @Test
    fun `hot sort first page is requested from page 1`() {
        assertEquals(1, firstPageForSort(ThreadSortType.SORT_TYPE_HOT, 0))
        assertEquals(3, firstPageForSort(ThreadSortType.SORT_TYPE_HOT, 3))
    }

    @Test
    fun `asc and desc keep page 0 as first page`() {
        assertEquals(0, firstPageForSort(ThreadSortType.SORT_TYPE_ASC, 0))
        assertEquals(0, firstPageForSort(ThreadSortType.SORT_TYPE_DESC, 0))
        assertEquals(2, firstPageForSort(ThreadSortType.SORT_TYPE_DESC, 2))
    }

    @Test
    fun `hot sort paging drops pid locator`() {
        assertEquals(0L, postIdForSort(ThreadSortType.SORT_TYPE_HOT, 123L))
        assertEquals(123L, postIdForSort(ThreadSortType.SORT_TYPE_ASC, 123L))
        assertEquals(123L, postIdForSort(ThreadSortType.SORT_TYPE_DESC, 123L))
    }

    @Test
    fun `server falling back from hot is reflected in state`() {
        val state = firstPageSuccess(
            sortType = ThreadSortType.SORT_TYPE_HOT,
            appliedSortType = ThreadSortType.SORT_TYPE_ASC,
            sortOptions = persistentListOf(
                ThreadSortType.SORT_TYPE_ASC, ThreadSortType.SORT_TYPE_DESC
            ),
        ).reduce(ThreadUiState(sortType = ThreadSortType.SORT_TYPE_HOT))

        assertEquals(ThreadSortType.SORT_TYPE_ASC, state.sortType)
        assertEquals(
            listOf(ThreadSortType.SORT_TYPE_ASC, ThreadSortType.SORT_TYPE_DESC),
            state.sortOptions
        )
    }

    @Test
    fun `applied hot sort keeps hot and server options`() {
        val options = persistentListOf(
            ThreadSortType.SORT_TYPE_HOT, ThreadSortType.SORT_TYPE_ASC, ThreadSortType.SORT_TYPE_DESC
        )
        val state = firstPageSuccess(
            sortType = ThreadSortType.SORT_TYPE_HOT,
            appliedSortType = ThreadSortType.SORT_TYPE_HOT,
            sortOptions = options,
        ).reduce(ThreadUiState())

        assertEquals(ThreadSortType.SORT_TYPE_HOT, state.sortType)
        assertEquals(options, state.sortOptions)
    }

    @Test
    fun `sort options keep previous value when server sends none`() {
        val options = persistentListOf(
            ThreadSortType.SORT_TYPE_HOT, ThreadSortType.SORT_TYPE_ASC, ThreadSortType.SORT_TYPE_DESC
        )
        val state = firstPageSuccess(
            sortType = ThreadSortType.SORT_TYPE_ASC,
            appliedSortType = ThreadSortType.SORT_TYPE_ASC,
            sortOptions = null,
        ).reduce(ThreadUiState(sortOptions = options))

        assertEquals(options, state.sortOptions)
    }
}
