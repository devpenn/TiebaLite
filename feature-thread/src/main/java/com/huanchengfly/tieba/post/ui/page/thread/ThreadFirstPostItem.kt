package com.huanchengfly.tieba.post.ui.page.thread

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.page.thread.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.ReplyRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.PostCard
import com.huanchengfly.tieba.post.ui.widgets.compose.RouteRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.OriginThreadCard
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlin.concurrent.thread

internal fun LazyListScope.threadFirstPostItem(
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
    onDeletePost: () -> Unit,
) {
    item(key = "FirstPost") {
        if (firstPost != null) {
            Container {
                Column {
                    PostCard(
                        postHolder = firstPost!!,
                        contentRenders = firstPostContentRenders,
                        canDelete = { it.author_id == user.get { id } },
                        immersiveMode = isImmersiveMode,
                        isCollected = {
                            it.id == thread?.get { collectMarkPid }
                                ?.toLongOrNull()
                        },
                        showSubPosts = false,
                        onUserClick = {
                            RouteRuntime.navigateUserProfile(it.id)
                        },
                        onReplyClick = {
                            RouteRuntime.navigateReply(
                                ReplyRouteRequest(
                                    forumId = curForumId ?: 0,
                                    forumName = forum?.get { name }
                                        .orEmpty(),
                                    threadId = threadId,
                                )
                            )
                        },
                        onMenuCopyClick = {
                            HostActionRuntime.copy(context, it)
                        },
                        onMenuFavoriteClick = {
                            viewModel.send(
                                ThreadUiIntent.AddFavorite(
                                    threadId,
                                    it.id,
                                    it.floor
                                )
                            )
                        },
                    ) {
                        onDeletePost()
                    }

                    thread?.getNullableImmutable { origin_thread_info }
                        .takeIf { thread?.get { is_share_thread } == 1 }
                        ?.let {
                            OriginThreadCard(
                                originThreadInfo = it,
                                modifier = Modifier
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = 16.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ExtendedTheme.colors.floorCard)
                                    .debounceClickable(onClick = {
                                        navigator.navigate(
                                            ThreadPageDestination(
                                                threadId = it.get { tid.toLong() },
                                                forumId = it.get { fid },
                                            )
                                        )
                                    })
                                    .padding(16.dp)
                            )
                        }

                    if (thread?.get { poll_info } != null) {
                        PollWidget(
                            thread?.get { poll_info }!!,
                            {selectedIds ->
                                viewModel.send(
                                    ThreadUiIntent.PollThread(
                                        curForumId,
                                        threadId,
                                        selectedIds.joinToString(separator = ",")
                                    )
                                )
                            }
                        )
                    }
                    VerticalDivider(
                        modifier = Modifier
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 8.dp),
                        thickness = 2.dp
                    )
                }
            }
        }
    }
}
