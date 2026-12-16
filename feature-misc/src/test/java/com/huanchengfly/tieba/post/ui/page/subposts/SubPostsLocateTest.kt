package com.huanchengfly.tieba.post.ui.page.subposts

import androidx.compose.ui.text.AnnotatedString
import com.huanchengfly.tieba.post.api.models.protos.Anti
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import org.junit.Assert.assertEquals
import org.junit.Test

class SubPostsLocateTest {

    private fun subPost(id: Long) = SubPostItemData(
        subPost = SubPostList(id = id).wrapImmutable(),
        subPostContent = AnnotatedString(""),
        blocked = false,
    )

    private fun success(vararg ids: Long, sortType: Int = FloorSortType.SORT_TYPE_ASC, locate: Long = 0L) =
        SubPostsPartialChange.Load.Success(
            anti = Anti().wrapImmutable(),
            forum = SimpleForum().wrapImmutable(),
            thread = ThreadInfo().wrapImmutable(),
            post = Post().wrapImmutable(),
            postContentRenders = persistentListOf(),
            subPosts = ids.map(::subPost).toImmutableList(),
            hasMore = false,
            currentPage = 1,
            totalPage = 1,
            totalCount = ids.size,
            sortType = sortType,
            locateSubPostId = locate,
        )

    @Test
    fun `entering from a reply locates it in the list`() {
        val state = success(11L, 12L, 13L, locate = 12L).reduce(SubPostsUiState())

        assertEquals(12L, state.locateSubPostId)
        assertEquals(2 + 1, scrollTargetIndex(state.subPosts, state.locateSubPostId))
    }

    @Test
    fun `switching sort does not jump back to the previously located reply`() {
        val located = success(11L, 12L, 13L, locate = 12L).reduce(SubPostsUiState())
        // 热门重排后，之前定位的那条回复仍在列表里
        val switched = success(13L, 12L, 11L, sortType = FloorSortType.SORT_TYPE_HOT).reduce(located)

        assertEquals(0L, switched.locateSubPostId)
        assertEquals(1, scrollTargetIndex(switched.subPosts, switched.locateSubPostId))
    }

    @Test
    fun `missing locate target does not scroll`() {
        assertEquals(-1, scrollTargetIndex(listOf(subPost(1L)), locateSubPostId = 9L))
    }

    @Test
    fun `loading more keeps the locate target`() {
        val located = success(11L, locate = 11L).reduce(SubPostsUiState())

        val more = SubPostsPartialChange.LoadMore.Success(
            persistentListOf(subPost(12L)),
            hasMore = false,
            currentPage = 2,
            totalPage = 2,
            totalCount = 2,
        ).reduce(located)

        assertEquals(11L, more.locateSubPostId)
    }
}
