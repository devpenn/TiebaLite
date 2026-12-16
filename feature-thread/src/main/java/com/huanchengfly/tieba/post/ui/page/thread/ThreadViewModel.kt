package com.huanchengfly.tieba.post.ui.page.thread

import android.util.Log
import androidx.compose.runtime.Stable
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.feature.thread.R as FeatureThreadR
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.AgreeBean
import com.huanchengfly.tieba.post.api.models.CommonResponse
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.addPollPost.AddPollPostReponse
import com.huanchengfly.tieba.post.api.models.protos.contentRenders
import com.huanchengfly.tieba.post.api.models.protos.pbPage.PbPageResponse
import com.huanchengfly.tieba.post.api.models.protos.renders
import com.huanchengfly.tieba.post.api.retrofit.exception.TiebaUnknownException
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorCode
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.BaseViewModel
import com.huanchengfly.tieba.post.arch.CommonUiEvent
import com.huanchengfly.tieba.post.arch.PartialChangeProducer
import com.huanchengfly.tieba.post.arch.UiEvent
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.repository.EmptyDataException
import com.huanchengfly.tieba.post.repository.PbPageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapConcat
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject

@Stable
@HiltViewModel
class ThreadViewModel @Inject constructor() :
    BaseViewModel<ThreadUiIntent, ThreadPartialChange, ThreadUiState, ThreadUiEvent>() {
    override fun createInitialState(): ThreadUiState = ThreadUiState()
    override fun createPartialChangeProducer(): PartialChangeProducer<ThreadUiIntent, ThreadPartialChange, ThreadUiState> =
        ThreadPartialChangeProducer
    override fun dispatchEvent(partialChange: ThreadPartialChange): UiEvent? {
        return when (partialChange) {
            is Init.Success -> if (partialChange.postId != 0L) ThreadUiEvent.ScrollToFirstReply else null
            LoadPrevious.Start -> ThreadUiEvent.ScrollToFirstReply
            is AddFavorite.Success -> ThreadUiEvent.AddFavoriteSuccess(
                partialChange.floor
            )

            RemoveFavorite.Success -> ThreadUiEvent.RemoveFavoriteSuccess
            is Load.Success -> ThreadUiEvent.LoadSuccess(partialChange.currentPage)

            is LoadMyLatestReply.Success -> ThreadUiEvent.ScrollToLatestReply.takeIf {
                partialChange.hasNewPost
            }

            // 服务端未按请求的排序返回（如帖子没有热门数据时回落正序），提示用户
            is LoadFirstPage.Success -> if (partialChange.sortType != partialChange.appliedSortType) {
                CommonUiEvent.Toast(
                    HostDisplayRuntime.context().getString(FeatureThreadR.string.tip_sort_not_applied)
                )
            } else null

            is DeletePost.Success -> CommonUiEvent.Toast(
                HostDisplayRuntime.context().getString(CoreUiR.string.toast_delete_success)
            )

            is DeletePost.Failure -> CommonUiEvent.Toast(
                HostDisplayRuntime.context().getString(FeatureThreadR.string.toast_delete_failure, partialChange.errorMessage)
            )

            is DeleteThread.Success -> CommonUiEvent.NavigateUp
            is DeleteThread.Failure -> CommonUiEvent.Toast(
                HostDisplayRuntime.context().getString(FeatureThreadR.string.toast_delete_failure, partialChange.errorMessage)
            )

            else -> null
        }
    }

    private object ThreadPartialChangeProducer :
        PartialChangeProducer<ThreadUiIntent, ThreadPartialChange, ThreadUiState> {
        @OptIn(ExperimentalCoroutinesApi::class)
        override fun toPartialChangeFlow(intentFlow: Flow<ThreadUiIntent>): Flow<ThreadPartialChange> =
            merge(
                intentFlow.filterIsInstance<ThreadUiIntent.Init>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.Load>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.LoadMore>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.LoadFirstPage>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.LoadPrevious>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.LoadLatestPosts>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.LoadMyLatestReply>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.ToggleImmersiveMode>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.AddFavorite>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.RemoveFavorite>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.AgreeThread>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.PollThread>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.AgreePost>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.DeletePost>()
                    .flatMapConcat { it.producePartialChange() },
                intentFlow.filterIsInstance<ThreadUiIntent.DeleteThread>()
                    .flatMapConcat { it.producePartialChange() },
            )

        fun ThreadUiIntent.Init.producePartialChange(): Flow<Init> =
            flowOf<Init>(
                Init.Success(
                    threadInfo?.title.orEmpty(),
                    threadInfo?.author,
                    threadInfo,
                    threadInfo?.firstPostContent?.renders ?: emptyList(),
                    postId,
                    seeLz,
                    sortType,
                )
            ).catch { emit(Init.Failure(it)) }

        fun ThreadUiIntent.Load.producePartialChange(): Flow<Load> =
            PbPageRepository
                .pbPage(
                    threadId, firstPageForSort(sortType, page), postId, forumId, seeLz, sortType,
                    from = from.takeIf { it == ThreadPageFrom.FROM_STORE }.orEmpty()
                )
                .map<PbPageResponse, Load> { response ->
                    val data = response.data_
                    val thread = data?.thread
                    val author = thread?.author
                    val page = data?.page
                    val forum = data?.forum
                    val anti = data?.anti
                    if (data == null || page == null || author == null || forum == null || anti == null) {
                        throw TiebaUnknownException
                    }
                    val postList = data.post_list
                    val firstPost = data.first_floor_post
                    val notFirstPosts = postList.filterNot { it.floor == 1 }
                    Log.i(
                        "ThreadViewModel",
                        "pbPage load success: threadId=$threadId, page=$page, rawPosts=${postList.size}, replies=${notFirstPosts.size}, firstFloor=${firstPost != null}"
                    )
                    Load.Success(
                        thread.title,
                        author,
                        data.user ?: User(),
                        firstPost,
                        notFirstPosts.map { PostItemData(it.wrapImmutable()) },
                        thread,
                        forum,
                        anti,
                        page.current_page,
                        page.new_total_page,
                        page.has_more != 0,
                        thread.getNextPagePostId(
                            postList.map { it.id },
                            sortType
                        ),
                        page.has_prev != 0,
                        firstPost?.contentRenders,
                        postId,
                        seeLz,
                        sortType,
                        appliedSortType = data.appliedSortType(sortType),
                        sortOptions = data.sortOptionsOrNull(),
                    )
                }
                .onStart { emit(Load.Start) }
                .catch {
                    Log.e("ThreadViewModel", "pbPage load failed: threadId=$threadId, page=$page, postId=$postId", it)
                    emit(Load.Failure(it))
                }

        fun ThreadUiIntent.LoadFirstPage.producePartialChange(): Flow<LoadFirstPage> =
            PbPageRepository
                .pbPage(threadId, firstPageForSort(sortType, 0), 0, forumId, seeLz, sortType)
                .map<PbPageResponse, LoadFirstPage> { response ->
                    val data = response.data_
                    val thread = data?.thread
                    val author = thread?.author
                    val page = data?.page
                    val forum = data?.forum
                    val anti = data?.anti
                    if (data == null || page == null || author == null || forum == null || anti == null) {
                        throw TiebaUnknownException
                    }
                    val postList = data.post_list
                    val firstPost = data.first_floor_post
                    val notFirstPosts = postList.filterNot { it.floor == 1 }
                    LoadFirstPage.Success(
                        thread.title,
                        author,
                        notFirstPosts.map { PostItemData(it.wrapImmutable()) },
                        thread,
                        page.current_page,
                        page.new_total_page,
                        page.has_more != 0,
                        thread.getNextPagePostId(
                            postList.map { it.id },
                            sortType
                        ),
                        page.has_prev != 0,
                        firstPost?.contentRenders ?: emptyList(),
                        postId = 0,
                        seeLz,
                        sortType,
                        appliedSortType = data.appliedSortType(sortType),
                        sortOptions = data.sortOptionsOrNull(),
                    )
                }
                .onStart { emit(LoadFirstPage.Start) }
                .catch { emit(LoadFirstPage.Failure(it)) }

        fun ThreadUiIntent.LoadMore.producePartialChange(): Flow<LoadMore> =
            PbPageRepository
                .pbPage(threadId, page, postIdForSort(sortType, postId), forumId, seeLz, sortType)
                .map<PbPageResponse, LoadMore> { response ->
                    val data = response.data_
                    val thread = data?.thread
                    val author = thread?.author
                    val page = data?.page
                    val forum = data?.forum
                    val anti = data?.anti
                    if (data == null || page == null || author == null || forum == null || anti == null) {
                        throw TiebaUnknownException
                    }
                    val postList = data.post_list
                    val posts = postList.filterNot { it.floor == 1 || postIds.contains(it.id) }
                    LoadMore.Success(
                        author,
                        posts.map { PostItemData(it.wrapImmutable()) },
                        thread,
                        page.current_page,
                        page.new_total_page,
                        page.has_more != 0,
                        thread.getNextPagePostId(
                            postIds + posts.map { it.id },
                            sortType
                        ),
                    )
                }
                .onStart { emit(LoadMore.Start) }
                .catch {
                    emit(
                        LoadMore.Failure(
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        fun ThreadUiIntent.LoadPrevious.producePartialChange(): Flow<LoadPrevious> =
            PbPageRepository
                .pbPage(threadId, page, postIdForSort(sortType, postId), forumId, seeLz, sortType, back = true)
                .map<PbPageResponse, LoadPrevious> { response ->
                    val data = response.data_
                    val thread = data?.thread
                    val author = thread?.author
                    val page = data?.page
                    val forum = data?.forum
                    val anti = data?.anti
                    if (data == null || page == null || author == null || forum == null || anti == null) {
                        throw TiebaUnknownException
                    }
                    val postList = data.post_list
                    val posts = postList.filterNot { it.floor == 1 || postIds.contains(it.id) }
                    LoadPrevious.Success(
                        author,
                        posts.map { PostItemData(it.wrapImmutable()) },
                        thread,
                        page.current_page,
                        page.new_total_page,
                        page.has_prev != 0,
                    )
                }
                .onStart { emit(LoadPrevious.Start) }
                .catch {
                    emit(
                        LoadPrevious.Failure(
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        fun ThreadUiIntent.LoadLatestPosts.producePartialChange(): Flow<LoadLatestPosts> =
            PbPageRepository
                .pbPage(
                    threadId = threadId,
                    page = 0,
                    postId = curLatestPostId,
                    forumId = forumId,
                    seeLz = seeLz,
                    sortType = sortType,
                    lastPostId = curLatestPostId
                )
                .map { response ->
                    val data = requireNotNull(response.data_)
                    val thread = requireNotNull(data.thread)
                    val author = requireNotNull(thread.author)
                    val page = requireNotNull(data.page)
                    val postList = data.post_list.filterNot { it.floor == 1 }
                    if (postList.isEmpty()) {
                        LoadLatestPosts.SuccessWithNoNewPost
                    } else {
                        LoadLatestPosts.Success(
                            author = author,
                            data = postList.map { PostItemData(it.wrapImmutable()) },
                            threadInfo = thread,
                            currentPage = page.current_page,
                            totalPage = page.new_total_page,
                            hasMore = page.has_more != 0,
                            nextPagePostId = thread.getNextPagePostId(
                                postList.map { it.id },
                                sortType
                            ),
                        )
                    }
                }
                .onStart { emit(LoadLatestPosts.Start) }
                .catch {
                    if (it is EmptyDataException) {
                        emit(LoadLatestPosts.SuccessWithNoNewPost)
                    } else {
                        emit(LoadLatestPosts.Failure(it))
                    }
                }

        fun ThreadUiIntent.LoadMyLatestReply.producePartialChange(): Flow<LoadMyLatestReply> =
            PbPageRepository
                .pbPage(threadId, page = 0, postId = postId, forumId = forumId)
                .map<PbPageResponse, LoadMyLatestReply> { response ->
                    val data = response.data_
                    val thread = data?.thread
                    val author = thread?.author
                    val page = data?.page
                    val forum = data?.forum
                    val anti = data?.anti
                    if (data == null || page == null || author == null || forum == null || anti == null) {
                        throw TiebaUnknownException
                    }
                    val firstLatestPost = data.post_list.first()
                    LoadMyLatestReply.Success(
                        anti = anti,
                        posts = data.post_list.map { PostItemData(it.wrapImmutable()) },
                        page = page.current_page,
                        isContinuous = firstLatestPost.floor == curLatestPostFloor + 1,
                        isDesc = isDesc,
                        hasNewPost = data.post_list.any { !curPostIds.contains(it.id) },
                    )
                }
                .onStart { emit(LoadMyLatestReply.Start) }
                .catch { emit(LoadMyLatestReply.Failure(it)) }

        fun ThreadUiIntent.ToggleImmersiveMode.producePartialChange(): Flow<ToggleImmersiveMode> =
            flowOf(ToggleImmersiveMode.Success(isImmersiveMode))

        fun ThreadUiIntent.AddFavorite.producePartialChange(): Flow<AddFavorite> =
            TiebaApi.getInstance()
                .addStoreFlow(threadId, postId)
                .map { response ->
                    if (response.errorCode == 0) {
                        AddFavorite.Success(
                            postId, floor
                        )
                    } else AddFavorite.Failure(
                        response.errorCode,
                        response.errorMsg
                    )
                }
                .onStart { emit(AddFavorite.Start) }
                .catch {
                    emit(
                        AddFavorite.Failure(
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        fun ThreadUiIntent.RemoveFavorite.producePartialChange(): Flow<RemoveFavorite> =
            TiebaApi.getInstance()
                .removeStoreFlow(threadId, forumId, tbs)
                .map { response ->
                    if (response.errorCode == 0) {
                        RemoveFavorite.Success
                    } else RemoveFavorite.Failure(
                        response.errorCode,
                        response.errorMsg
                    )
                }
                .onStart { emit(RemoveFavorite.Start) }
                .catch {
                    emit(
                        RemoveFavorite.Failure(
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        fun ThreadUiIntent.AgreeThread.producePartialChange(): Flow<AgreeThread> =
            TiebaApi.getInstance()
                .opAgreeFlow(
                    threadId.toString(),
                    postId.toString(),
                    opType = if (agree) 0 else 1,
                    objType = 3
                )
                .map<AgreeBean, AgreeThread> {
                    AgreeThread.Success(
                        agree
                    )
                }
                .onStart { emit(AgreeThread.Start(agree)) }
                .catch {
                    emit(
                        AgreeThread.Failure(
                            !agree,
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        fun ThreadUiIntent.PollThread.producePartialChange(): Flow<PollThread> =
            TiebaApi.getInstance()
                .addPollPostProtobuf(
                    forumId,
                    threadId,
                    options
                )
                .map<AddPollPostReponse, PollThread> {
                    PollThread.Success(
                        true
                    )
                }
                .catch {
                    emit(
                        PollThread.Failure(
                            false,
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        fun ThreadUiIntent.AgreePost.producePartialChange(): Flow<AgreePost> =
            TiebaApi.getInstance()
                .opAgreeFlow(
                    threadId.toString(),
                    postId.toString(),
                    if (agree) 0 else 1,
                    objType = 1
                )
                .map<AgreeBean, AgreePost> {
                    AgreePost.Success(
                        postId,
                        agree
                    )
                }
                .onStart { emit(AgreePost.Start(postId, agree)) }
                .catch {
                    emit(
                        AgreePost.Failure(
                            postId,
                            !agree,
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        fun ThreadUiIntent.DeletePost.producePartialChange(): Flow<DeletePost> =
            TiebaApi.getInstance()
                .delPostFlow(forumId, forumName, threadId, postId, tbs, false, deleteMyPost)
                .map<CommonResponse, DeletePost> {
                    DeletePost.Success(postId)
                }
                .catch {
                    emit(
                        DeletePost.Failure(
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }

        fun ThreadUiIntent.DeleteThread.producePartialChange(): Flow<DeleteThread> =
            TiebaApi.getInstance()
                .delThreadFlow(forumId, forumName, threadId, tbs, deleteMyThread, false)
                .map<CommonResponse, DeleteThread> {
                    DeleteThread.Success
                }
                .catch {
                    emit(
                        DeleteThread.Failure(
                            it.getErrorCode(),
                            it.getErrorMessage()
                        )
                    )
                }
    }
}
