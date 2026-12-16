package com.huanchengfly.tieba.post.ui.page.subposts

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.AgreeBean
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.protos.Anti
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.contentRenders
import com.huanchengfly.tieba.post.api.models.protos.getContentText
import com.huanchengfly.tieba.post.api.models.protos.pbFloor.PbFloorResponse
import com.huanchengfly.tieba.post.api.models.protos.renders
import com.huanchengfly.tieba.post.api.models.protos.updateAgreeStatus
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorCode
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.PartialChange
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.UiIntent
import com.huanchengfly.tieba.post.arch.UiState
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.utils.BlockManager.shouldBlock
import com.huanchengfly.tieba.post.feature.misc.R as FeatureMiscR
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

@Stable
@HiltViewModel
class SubPostsViewModel @Inject constructor() :
    BaseViewModel<SubPostsUiIntent, SubPostsPartialChange, SubPostsUiState, SubPostsUiEvent>() {
    override fun createInitialState() = SubPostsUiState()

    override fun createPartialChangeProducer() = SubPostsPartialChangeProducer

    override fun dispatchEvent(partialChange: SubPostsPartialChange): UiEvent? =
        when (partialChange) {
            // 服务端未按倒序返回时按实际顺序展示，并提示用户
            is SubPostsPartialChange.Load.Success -> if (partialChange.sortRejected) {
                CommonUiEvent.Toast(
                    HostDisplayRuntime.context().getString(FeatureMiscR.string.tip_sort_desc_unavailable)
                )
            } else SubPostsUiEvent.ScrollToSubPosts
            else -> null
        }

    object SubPostsPartialChangeProducer :
        PartialChangeProducer<SubPostsUiIntent, SubPostsPartialChange, SubPostsUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<SubPostsUiIntent>): Flow<SubPostsPartialChange> =
            merge(
                intentFlow.filterIsInstance<SubPostsUiIntent.Load>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<SubPostsUiIntent.LoadMore>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<SubPostsUiIntent.Agree>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<SubPostsUiIntent.DeletePost>()
                    .flatMapConcat { it.producePartialChange() },
            )

        private fun SubPostsUiIntent.Load.producePartialChange(): Flow<SubPostsPartialChange.Load> {
            // 「查看全部」入口默认热门（官方默认排序），点单条定位入口保持正序便于定位
            val targetSortType = sortType
                ?: if (subPostId == 0L) FloorSortType.SORT_TYPE_HOT else FloorSortType.SORT_TYPE_ASC
            return TiebaApi.getInstance()
                .pbFloorFlow(threadId, postId, forumId, page, subPostId, targetSortType)
                .map<PbFloorResponse, SubPostsPartialChange.Load> { response ->
                    val post = checkNotNull(response.data_?.post)
                    val page = checkNotNull(response.data_?.page)
                    val forum = checkNotNull(response.data_?.forum)
                    val thread = checkNotNull(response.data_?.thread)
                    val anti = checkNotNull(response.data_?.anti)
                    val threadAuthorId = thread.author?.id
                    val subPosts = response.data_?.subpost_list.orEmpty().map {
                        SubPostItemData(
                            it.wrapImmutable(),
                            it.getContentText(threadAuthorId),
                        )
                    }.toImmutableList()
                    // pb/floor 响应不带排序字段，倒序是否生效只能从返回顺序判断
                    val sortRejected = targetSortType == FloorSortType.SORT_TYPE_DESC &&
                            !isDescendingByTime(subPosts.map { it.subPost.get { time } })
                    SubPostsPartialChange.Load.Success(
                        anti.wrapImmutable(),
                        forum.wrapImmutable(),
                        thread.wrapImmutable(),
                        post.wrapImmutable(),
                        post.contentRenders,
                        subPosts,
                        page.current_page < page.total_page,
                        page.current_page,
                        page.total_page,
                        page.total_count,
                        sortType = if (sortRejected) FloorSortType.SORT_TYPE_ASC else targetSortType,
                        sortRejected = sortRejected,
                        locateSubPostId = subPostId
                    )
                }
                .onStart { emit(SubPostsPartialChange.Load.Start) }
                .catch { emit(SubPostsPartialChange.Load.Failure(it)) }
        }

        private fun SubPostsUiIntent.LoadMore.producePartialChange(): Flow<SubPostsPartialChange.LoadMore> =
            TiebaApi.getInstance()
                .pbFloorFlow(threadId, postId, forumId, page, subPostId, sortType)
                .map<PbFloorResponse, SubPostsPartialChange.LoadMore> { response ->
                    val page = checkNotNull(response.data_?.page)
                    val thread = checkNotNull(response.data_?.thread)
                    val threadAuthorId = thread.author?.id
                    val subPosts = response.data_?.subpost_list.orEmpty().map {
                        SubPostItemData(
                            it.wrapImmutable(),
                            it.getContentText(threadAuthorId),
                        )
                    }.toImmutableList()
                    SubPostsPartialChange.LoadMore.Success(
                        subPosts,
                        page.current_page < page.total_page,
                        page.current_page,
                        page.total_page,
                        page.total_count,
                    )
                }
                .onStart { emit(SubPostsPartialChange.LoadMore.Start) }
                .catch { emit(SubPostsPartialChange.LoadMore.Failure(it)) }

        private fun SubPostsUiIntent.Agree.producePartialChange(): Flow<SubPostsPartialChange.Agree> =
            TiebaApi.getInstance()
                .opAgreeFlow(
                    threadId.toString(),
                    (subPostId ?: postId).toString(),
                    if (agree) 0 else 1,
                    objType = if (subPostId == null) 1 else 2
                )
                .map<AgreeBean, SubPostsPartialChange.Agree> {
                    SubPostsPartialChange.Agree.Success(subPostId, agree)
                }
                .onStart { emit(SubPostsPartialChange.Agree.Start(subPostId, agree)) }
                .catch { emit(SubPostsPartialChange.Agree.Failure(subPostId, !agree, it)) }

        fun SubPostsUiIntent.DeletePost.producePartialChange(): Flow<SubPostsPartialChange.DeletePost> =
            TiebaApi.getInstance()
                .delPostFlow(
                    forumId,
                    forumName,
                    threadId,
                    subPostId ?: postId,
                    tbs,
                    false,
                    deleteMyPost
                )
                .map<CommonResponse, SubPostsPartialChange.DeletePost> {
                    SubPostsPartialChange.DeletePost.Success(postId, subPostId)
                }
                .catch {
                    emit(
                        SubPostsPartialChange.DeletePost.Failure(
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }
    }

}

sealed interface SubPostsUiIntent : UiIntent {
    data class Load(
        val forumId: Long,
        val threadId: Long,
        val postId: Long,
        val subPostId: Long = 0L,
        val page: Int = 1,
        /** 服务端排序（FloorSortType），不传时按入口推导默认值 */
        val sortType: Int? = null,
    ) : SubPostsUiIntent

    data class LoadMore(
        val forumId: Long,
        val threadId: Long,
        val postId: Long,
        val subPostId: Long = 0L,
        val page: Int = 1,
        val sortType: Int = FloorSortType.SORT_TYPE_ASC,
    ) : SubPostsUiIntent

    data class Agree(
        val forumId: Long,
        val threadId: Long,
        val postId: Long,
        val subPostId: Long? = null,
        val agree: Boolean
    ) : SubPostsUiIntent

    data class DeletePost(
        val forumId: Long,
        val forumName: String,
        val threadId: Long,
        val postId: Long,
        val subPostId: Long? = null,
        val deleteMyPost: Boolean,
        val tbs: String? = null
    ) : SubPostsUiIntent
}

/**
 * 楼中楼服务端排序（pb/floor 的 sort 字段）。
 * 倒序入口仅登录后展示：游客态请求倒序时服务端实测仍返回正序。
 */
object FloorSortType {
    const val SORT_TYPE_ASC = 0
    const val SORT_TYPE_DESC = 1
    const val SORT_TYPE_HOT = 2
}

/** 楼中楼页展示的排序档位：倒序仅登录后提供。 */
internal fun floorSortOptions(loggedIn: Boolean): List<Int> =
    if (loggedIn) {
        listOf(FloorSortType.SORT_TYPE_HOT, FloorSortType.SORT_TYPE_ASC, FloorSortType.SORT_TYPE_DESC)
    } else {
        listOf(FloorSortType.SORT_TYPE_HOT, FloorSortType.SORT_TYPE_ASC)
    }

/** 时间是否非递增（服务端倒序返回的判据）；不足两条时视为成立。 */
internal fun isDescendingByTime(times: List<Int>): Boolean =
    times.zipWithNext { a, b -> a >= b }.all { it }

sealed interface SubPostsPartialChange : PartialChange<SubPostsUiState> {
    sealed class Load : SubPostsPartialChange {
        override fun reduce(oldState: SubPostsUiState): SubPostsUiState =
            when (this) {
                is Start -> oldState.copy(
                    isRefreshing = true
                )

                is Success -> oldState.copy(
                    isRefreshing = false,
                    hasMore = hasMore,
                    currentPage = currentPage,
                    totalPage = totalPage,
                    totalCount = totalCount,
                    forum = forum,
                    thread = thread,
                    post = post,
                    postContentRenders = postContentRenders,
                    sortType = sortType,
                    subPosts = subPosts,
                    locateSubPostId = locateSubPostId,
                )

                is Failure -> oldState.copy(
                    isRefreshing = false,
                )
            }

        data object Start : Load()

        data class Success(
            val anti: ImmutableHolder<Anti>,
            val forum: ImmutableHolder<SimpleForum>,
            val thread: ImmutableHolder<ThreadInfo>,
            val post: ImmutableHolder<Post>,
            val postContentRenders: ImmutableList<PbContentRender>,
            val subPosts: ImmutableList<SubPostItemData>,
            val hasMore: Boolean,
            val currentPage: Int,
            val totalPage: Int,
            val totalCount: Int,
            val sortType: Int = FloorSortType.SORT_TYPE_ASC,
            /** 请求了倒序但服务端仍按正序返回 */
            val sortRejected: Boolean = false,
            /** 本次请求携带的定位目标（外部点进来的那条回复），0 表示不定位 */
            val locateSubPostId: Long = 0L,
        ) : Load()

        data class Failure(val throwable: Throwable) : Load()
    }

    sealed class LoadMore : SubPostsPartialChange {
        override fun reduce(oldState: SubPostsUiState): SubPostsUiState =
            when (this) {
                is Start -> oldState.copy(
                    isLoading = true
                )

                is Success -> {
                    val merged = (oldState.subPosts + subPosts).toImmutableList()
                    oldState.copy(
                        isLoading = false,
                        hasMore = hasMore,
                        currentPage = currentPage,
                        totalPage = totalPage,
                        totalCount = totalCount,
                        subPosts = merged,
                    )
                }

                is Failure -> oldState.copy(
                    isLoading = false,
                )
            }

        data object Start : LoadMore()

        data class Success(
            val subPosts: ImmutableList<SubPostItemData>,
            val hasMore: Boolean,
            val currentPage: Int,
            val totalPage: Int,
            val totalCount: Int,
        ) : LoadMore()

        data class Failure(val throwable: Throwable) : LoadMore()
    }

    sealed class Agree : SubPostsPartialChange {
        private fun List<SubPostItemData>.updateAgreeStatus(
            subPostId: Long,
            hasAgreed: Boolean,
        ): ImmutableList<SubPostItemData> =
            map {
                if (it.id == subPostId) {
                    it.updateAgreeStatus(if (hasAgreed) 1 else 0)
                } else {
                    it
                }
            }.toImmutableList()

        override fun reduce(oldState: SubPostsUiState): SubPostsUiState = when (this) {
            is Start -> reduceAgree(oldState, subPostId, hasAgreed)
            is Success -> reduceAgree(oldState, subPostId, hasAgreed)
            is Failure -> reduceAgree(oldState, subPostId, hasAgreed)
        }

        private fun reduceAgree(
            oldState: SubPostsUiState,
            subPostId: Long?,
            hasAgreed: Boolean,
        ): SubPostsUiState {
            val newPost = if (subPostId == null)
                oldState.post?.getImmutable { updateAgreeStatus(if (hasAgreed) 1 else 0) }
            else
                oldState.post
            if (subPostId == null) return oldState.copy(post = newPost)
            return oldState.copy(
                post = newPost,
                subPosts = oldState.subPosts.updateAgreeStatus(subPostId, hasAgreed),
            )
        }

        data class Start(
            val subPostId: Long?,
            val hasAgreed: Boolean
        ) : Agree()

        data class Success(
            val subPostId: Long?,
            val hasAgreed: Boolean
        ) : Agree()

        data class Failure(
            val subPostId: Long?,
            val hasAgreed: Boolean,
            val throwable: Throwable,
        ) : Agree()
    }

    sealed class DeletePost : SubPostsPartialChange {
        override fun reduce(oldState: SubPostsUiState): SubPostsUiState = when (this) {
            is Success -> {
                if (subPostId == null) {
                    oldState
                } else {
                    oldState.copy(
                        subPosts = oldState.subPosts.filter { it.id != subPostId }
                            .toImmutableList(),
                    )
                }
            }

            is Failure -> oldState
        }

        data class Success(
            val postId: Long,
            val subPostId: Long? = null,
        ) : DeletePost()

        data class Failure(
            val errorCode: Int,
            val errorMessage: String,
        ) : DeletePost()
    }
}

private fun SubPostItemData.updateAgreeStatus(hasAgreed: Int): SubPostItemData =
    copy(subPost = subPost.getImmutable { updateAgreeStatus(hasAgreed) })

data class SubPostsUiState(
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,

    val hasMore: Boolean = true,
    val currentPage: Int = 1,
    val totalPage: Int = 1,
    val totalCount: Int = 0,

    val anti: ImmutableHolder<Anti>? = null,
    val forum: ImmutableHolder<SimpleForum>? = null,
    val thread: ImmutableHolder<ThreadInfo>? = null,
    val post: ImmutableHolder<Post>? = null,
    val postContentRenders: ImmutableList<PbContentRender> = persistentListOf(),
    val subPosts: ImmutableList<SubPostItemData> = persistentListOf(),
    /** 当前服务端排序（FloorSortType） */
    val sortType: Int = FloorSortType.SORT_TYPE_ASC,
    /** 当前列表要定位并高亮的回复（仅外部点进来那次加载携带），0 表示无 */
    val locateSubPostId: Long = 0L,
) : UiState

sealed interface SubPostsUiEvent : UiEvent {
    data object ScrollToSubPosts : SubPostsUiEvent
}
