package com.huanchengfly.tieba.post.ui.page.thread

import kotlinx.collections.immutable.ImmutableList
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import androidx.compose.runtime.MutableState
import androidx.compose.foundation.lazy.LazyListScope
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.ModalBottomSheetLayout
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.api.booleanToString
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.feature.thread.R as FeatureThreadR
import com.huanchengfly.tieba.post.ui.page.thread.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.FeatureRoutes
import com.huanchengfly.tieba.post.ui.widgets.compose.ReplyRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.RouteRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.routeDirection
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.launch
import kotlin.concurrent.thread

internal fun LazyListScope.threadLazyListItems(
    firstPost: ImmutableHolder<Post>?,
    firstPostContentRenders: ImmutableList<PbContentRender>,
    user: ImmutableHolder<User>,
    isImmersiveMode: Boolean,
    thread: ImmutableHolder<ThreadInfo>?,
    curForumId: Long?,
    forum: ImmutableHolder<SimpleForum>?,
    threadId: Long,
    context: Context,
    viewModel: ThreadViewModel,
    navigator: DestinationsNavigator,
    deletePostState: MutableState<ImmutableHolder<Post>?>,
    confirmDeleteDialogState: DialogState,
    renderPostCard: @Composable (PostItemData) -> Unit,
    latestPosts: ImmutableList<PostItemData>,
    isRefreshing: Boolean,
    isSeeLz: Boolean,
    curSortType: Int,
    sortOptions: List<Int>,
    canReload: Boolean,
    onReload: () -> Unit,
    forumId: Long?,
    hasPrevious: Boolean,
    currentPageMax: Int,
    data: ImmutableList<PostItemData>,
) {
threadFirstPostItem(
                                    firstPost = firstPost,
                                    firstPostContentRenders = firstPostContentRenders,
                                    user = user,
                                    isImmersiveMode = isImmersiveMode,
                                    thread = thread,
                                    curForumId = curForumId,
                                    forum = forum,
                                    threadId = threadId,
                                    context = context,
                                    viewModel = viewModel,
                                    navigator = navigator,
                                    onDeletePost = {
                                        deletePostState.value = null
                                        confirmDeleteDialogState.show()
                                    },
                                )
                                threadHeaderItem(
                                    thread = thread,
                                    isSeeLz = isSeeLz,
                                    curSortType = curSortType,
                                    sortOptions = sortOptions,
                                    forumId = forumId,
                                    threadId = threadId,
                                    viewModel = viewModel,
                                )
                                threadLoadPreviousItem(
                                    hasPrevious = hasPrevious,
                                    threadId = threadId,
                                    currentPageMax = currentPageMax,
                                    forumId = forumId,
                                    data = data,
                                    isSeeLz = isSeeLz,
                                    sortType = curSortType,
                                    viewModel = viewModel,
                                )
                                if (curSortType == ThreadSortType.SORT_TYPE_DESC) {
                                    threadLatestPosts(
                                        desc = true,
                                        latestPosts = latestPosts,
                                        postCard = renderPostCard,
                                    )
                                }
                                if (!isRefreshing && data.isEmpty()) {
                                    if (isSeeLz) {
                                        // 只看楼主模式下楼主无其他回复时，引导一键查看全部回复。
                                        threadSeeLzEmptyTipItem(
                                            onSeeAllReplies = {
                                                viewModel.send(
                                                    ThreadUiIntent.LoadFirstPage(
                                                        threadId = threadId,
                                                        forumId = forumId,
                                                        seeLz = false,
                                                        sortType = curSortType
                                                    )
                                                )
                                            }
                                        )
                                    } else {
                                        threadEmptyTipItem(
                                            canReload = canReload,
                                            onReload = onReload,
                                        )
                                    }
                                } else {
                                    items(
                                        items = data,
                                        key = { (item) -> "Post_${item.get { id }}" }
                                    ) { (item, blocked, renders, subPosts) ->
                                        Container {
                                            renderPostCard(
                                                PostItemData(
                                                    post = item,
                                                    blocked = blocked,
                                                    contentRenders = renders,
                                                    subPosts = subPosts,
                                                )
                                            )
                                        }
                                    }
                                }
                                if (curSortType != ThreadSortType.SORT_TYPE_DESC) {
                                    threadLatestPosts(
                                        desc = false,
                                        latestPosts = latestPosts,
                                        postCard = renderPostCard,
                                    )
                                }
}
