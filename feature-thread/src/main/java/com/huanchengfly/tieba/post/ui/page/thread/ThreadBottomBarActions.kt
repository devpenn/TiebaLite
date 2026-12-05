package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.material.ModalBottomSheetState
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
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

@Composable
internal fun ThreadBottomBarActions(
    user: ImmutableHolder<User>,
    curForumId: Long?,
    forum: ImmutableHolder<SimpleForum>?,
    threadId: Long,
    thread: ImmutableHolder<ThreadInfo>?,
    firstPost: ImmutableHolder<Post>?,
    hasThreadAgreed: Boolean,
    threadAgreeNum: Long,
    bottomSheetState: ModalBottomSheetState,
    openBottomSheet: () -> Unit,
    closeBottomSheet: () -> Unit,
    viewModel: ThreadViewModel,
) {
BottomBar(
    user = user,
    onClickReply = {
                RouteRuntime.navigateReply(
                    ReplyRouteRequest(
                        forumId = curForumId ?: 0,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId,
                    )
        )
    },
    onAgree = {
        val firstPostId =
            thread?.get { firstPostId }.takeIf { it != 0L }
                ?: firstPost?.get { id }
                ?: 0L
        if (firstPostId != 0L) viewModel.send(
            ThreadUiIntent.AgreeThread(
                threadId,
                firstPostId,
                !hasThreadAgreed
            )
        )
    },
    onClickMore = {
        if (bottomSheetState.isVisible) {
            closeBottomSheet()
        } else {
            openBottomSheet()
        }
    },
    hasAgreed = hasThreadAgreed,
    agreeNum = threadAgreeNum,
    modifier = Modifier
        .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {}
        )
)}
