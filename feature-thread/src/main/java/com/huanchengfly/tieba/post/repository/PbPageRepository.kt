package com.huanchengfly.tieba.post.repository

import android.util.Log
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponse
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaException
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaUnknownException
import com.huanchengfly.tieba.post.ui.page.thread.ThreadPageFrom
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

object EmptyDataException : TiebaException("data is empty!") {
    override val code: Int
        get() = -2
}

object PbPageRepository {
    const val ST_TYPE_MENTION = "mention"
    const val ST_TYPE_STORE_THREAD = "store_thread"
    private val ST_TYPES = persistentListOf(ST_TYPE_MENTION, ST_TYPE_STORE_THREAD)

    fun pbPage(
        threadId: Long,
        page: Int = 1,
        postId: Long = 0,
        forumId: Long? = null,
        seeLz: Boolean = false,
        sortType: Int = 0,
        back: Boolean = false,
        from: String = "",
        lastPostId: Long? = null,
    ): Flow<PbPageResponse> =
        TiebaApi.getInstance()
            .pbPageFlow(
                threadId,
                page,
                postId = postId,
                seeLz = seeLz,
                sortType = sortType,
                back = back,
                forumId = forumId,
                stType = from.takeIf { ST_TYPES.contains(it) }.orEmpty(),
                mark = if (from == ThreadPageFrom.FROM_STORE) 1 else 0,
                lastPostId = lastPostId
            )
                        .map { response ->
                val data = requireNotNull(response.data_) { throw TiebaUnknownException }
                if (data.post_list.isEmpty()) throw EmptyDataException
                val page = requireNotNull(data.page) { throw TiebaUnknownException }
                val thread = requireNotNull(data.thread) { throw TiebaUnknownException }
                val author = requireNotNull(thread.author) { throw TiebaUnknownException }
                val forum = requireNotNull(data.forum) { throw TiebaUnknownException }
                requireNotNull(data.anti) { throw TiebaUnknownException }
                val userList = data.user_list
                fun resolveUser(userId: Long, current: User?): User =
                    current
                        ?: userList.firstOrNull { user -> user.id == userId }
                        ?: User(id = userId)
                val postList = data.post_list.map {
                    if (it.author == null && userList.none { user -> user.id == it.author_id }) {
                        Log.w(
                            "PbPageRepository",
                            "pb page author missing from user_list: postId=${it.id}, authorId=${it.author_id}"
                        )
                    }
                    val postAuthor = resolveUser(it.author_id, it.author)
                    val subPostList = it.sub_post_list?.sub_post_list?.map { subPost ->
                        subPost.copy(author = resolveUser(subPost.author_id, subPost.author))
                    }
                    it.copy(
                        author_id = postAuthor.id,
                        author = postAuthor,
                        from_forum = forum,
                        tid = thread.id,
                        sub_post_list = subPostList?.let { list ->
                            (it.sub_post_list ?: error("sub_post_list")).copy(sub_post_list = list)
                        },
                        origin_thread_info = OriginThreadInfo(author = author)
                    )
                }
                val fallbackFirstPost = data.first_floor_post
                val firstPost = postList.firstOrNull { it.floor == 1 }
                    ?: fallbackFirstPost?.copy(
                        author_id = author.id,
                        author = author,
                        from_forum = forum,
                        tid = thread.id,
                        sub_post_list = fallbackFirstPost.sub_post_list?.let { fallbackSubPostList ->
                            fallbackSubPostList.copy(
                                sub_post_list = fallbackSubPostList.sub_post_list.map { subPost ->
                                subPost.copy(author = resolveUser(subPost.author_id, subPost.author))
                            }
                            )
                        }
                    )

                response.copy(
                    data_ = data.copy(
                        post_list = postList,
                        first_floor_post = firstPost,
                    )
                )
            }
}