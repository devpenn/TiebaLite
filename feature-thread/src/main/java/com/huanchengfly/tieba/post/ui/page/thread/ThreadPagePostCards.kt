package com.huanchengfly.tieba.post.ui.page.thread

import android.content.Context
import com.huanchengfly.tieba.post.api.models.protos.Anti
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.feature.thread.R as FeatureThreadR
import com.huanchengfly.tieba.post.ui.widgets.compose.ReplyRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.PostCard
import com.huanchengfly.tieba.post.ui.widgets.compose.RouteRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.SubPostsRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import kotlinx.collections.immutable.ImmutableList
import kotlin.concurrent.thread

@Composable
internal fun ThreadPagePostCard(
item: ImmutableHolder<Post>,
contentRenders: ImmutableList<PbContentRender>,
subPosts: ImmutableList<SubPostItemData>,
blocked: Boolean,
curForumId: Long?,
threadId: Long,
author: ImmutableHolder<User>?,
user: ImmutableHolder<User>,
thread: ImmutableHolder<ThreadInfo>?,
forum: ImmutableHolder<SimpleForum>?,
    anti: ImmutableHolder<Anti>?,
    isImmersiveMode: Boolean,
    showSubPosts: Boolean = true,
    viewModel: ThreadViewModel,
    context: Context,
    onDeletePost: (ImmutableHolder<Post>) -> Unit,
) {
    PostCard(
        postHolder = item,
        contentRenders = contentRenders,
        subPosts = subPosts,
        threadAuthorId = author?.get { id } ?: 0L,
        blocked = blocked,
        canDelete = { it.author_id == user.get { id } },
        immersiveMode = isImmersiveMode,
        showSubPosts = showSubPosts,
        isCollected = { it.id == thread?.get { collectMarkPid.toLongOrNull() } },
        onUserClick = {
            RouteRuntime.navigateUserProfile(it.id)
        },
        onAgree = {
            val postHasAgreed =
                item.get { agree?.hasAgree == 1 }
            viewModel.send(
                ThreadUiIntent.AgreePost(
                    threadId = threadId,
                    postId = item.get { id },
                    agree = !postHasAgreed
                )
            )
        },
        onReplyClick = {
            RouteRuntime.navigateReply(
                ReplyRouteRequest(
                    forumId = curForumId ?: 0,
                    forumName = forum?.get { name } ?: "",
                    threadId = threadId,
                    postId = it.id,
                    replyUserId = it.author?.id ?: it.author_id,
                    replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                        ?: it.author?.name,
                    replyUserPortrait = it.author?.portrait,
                )
            )
        },
        onSubPostReplyClick = { post, subPost ->
            RouteRuntime.navigateReply(
                ReplyRouteRequest(
                    forumId = curForumId ?: 0,
                    forumName = forum?.get { name } ?: "",
                    threadId = threadId,
                    postId = post.id,
                    subPostId = subPost.id,
                    replyUserId = subPost.author?.id ?: subPost.author_id,
                    replyUserName = subPost.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                        ?: subPost.author?.name,
                    replyUserPortrait = subPost.author?.portrait,
                )
            )
        },
        onOpenSubPosts = {
            if (curForumId != null) {
                RouteRuntime.navigateSubPosts(
                    SubPostsRouteRequest(
                        forumId = curForumId,
                        threadId = threadId,
                        postId = item.get { id },
                        subPostId = it,
                            // 点单条楼中楼时携带定位目标，弹层打开后滚动定位并高亮该条。
                            loadFromSubPost = it != 0L,
                            isSheet = true,
                    )
                )
            }
        },
        onMenuCopyClick = {
            HostActionRuntime.copy(context, it)
        },
        onMenuFavoriteClick = {
            val isPostCollected =
                it.id == thread?.get { collectMarkPid.toLongOrNull() }
                val fid = forum?.get { id } ?: curForumId
            val tbs = anti?.get { tbs }
            if (fid != null) {
                if (isPostCollected) {
                    viewModel.send(
                        ThreadUiIntent.RemoveFavorite(
                            threadId = threadId,
                            forumId = fid,
                            tbs = tbs
                        )
                    )
                } else {
                    viewModel.send(
                        ThreadUiIntent.AddFavorite(
                            threadId = threadId,
                            postId = it.id,
                            floor = it.floor
                        )
                    )
                }
            }
        },
        onMenuDeleteClick = {
                onDeletePost(it.wrapImmutable())
        },
    )
}

internal fun LazyListScope.threadLatestPosts(
desc: Boolean,
latestPosts: ImmutableList<PostItemData>,
postCard: @Composable (PostItemData) -> Unit,
) {
if (latestPosts.isNotEmpty()) {
        if (!desc) {
            item("LatestPostsTip") {
                Container {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VerticalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(id = FeatureThreadR.string.below_is_latest_post),
                            color = ExtendedTheme.colors.textSecondary,
                            style = MaterialTheme.typography.caption,
                        )
                        VerticalDivider(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
        items(
            items = latestPosts,
            key = { (item) -> "LatestPost_${item.get { id }}" }
        ) { (item, blocked, renders, subPosts) ->
            Container {
                postCard(
                    PostItemData(
                        post = item,
                        blocked = blocked,
                        contentRenders = renders,
                        subPosts = subPosts,
                    )
                )
            }
        }
        if (desc) {
            item("LatestPostsTip") {
                Container {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VerticalDivider(modifier = Modifier.weight(1f))
                        Text(
                            text = stringResource(id = FeatureThreadR.string.above_is_latest_post),
                            color = ExtendedTheme.colors.textSecondary,
                            style = MaterialTheme.typography.caption,
                        )
                        VerticalDivider(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
