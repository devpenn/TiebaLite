package com.huanchengfly.tieba.post.ui.widgets.compose

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.huanchengfly.tieba.post.api.models.ThreadBean
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.PostInfoList
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardContainer
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardFromPostInfoList
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardFromThreadBean
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardFromThreadInfo
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardPlaceholderSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedForumInfoChip
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedOriginThreadCard
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadAgreeBtn
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadContent
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadReplyBtn
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadShareBtn
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedUserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedVideoPlayer
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
@Composable
fun UserHeader(
    nameProvider: () -> String,
    nameShowProvider: () -> String,
    portraitProvider: () -> String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    timeProvider: (() -> Int)? = null,
    content: @Composable RowScope.() -> Unit = {},
) = FeedUserHeader(
    nameProvider = nameProvider,
    nameShowProvider = nameShowProvider,
    portraitProvider = portraitProvider,
    onClick = onClick,
    modifier = modifier,
    timeProvider = timeProvider,
    content = content,
)

@Composable
fun Card(
    modifier: Modifier = Modifier,
    header: @Composable ColumnScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit = {},
    action: @Composable (ColumnScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp),
) = FeedCardContainer(
    modifier = modifier,
    header = header,
    content = content,
    action = action,
    onClick = onClick,
    contentPadding = contentPadding,
)

@Composable
fun Badge(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(100),
    backgroundColor: Color = Color.Black.copy(0.5f),
    contentColor: Color = Color.White,
) = FeedBadge(
    icon = icon,
    text = text,
    modifier = modifier,
    shape = shape,
    backgroundColor = backgroundColor,
    contentColor = contentColor,
)

@Composable
fun ThreadContent(
    modifier: Modifier = Modifier,
    title: String = "",
    abstractText: String = "",
    tabName: String = "",
    showTitle: Boolean = true,
    showAbstract: Boolean = true,
    isGood: Boolean = false,
    maxLines: Int = 5,
    highlightKeywords: ImmutableList<String> = persistentListOf(),
) = FeedThreadContent(
    modifier = modifier,
    title = title,
    abstractText = abstractText,
    tabName = tabName,
    showTitle = showTitle,
    showAbstract = showAbstract,
    isGood = isGood,
    maxLines = maxLines,
    highlightKeywords = highlightKeywords,
)

@Composable
fun ForumInfoChip(
    imageUriProvider: () -> String?,
    nameProvider: () -> String,
    onClick: () -> Unit,
) = FeedForumInfoChip(
    imageUriProvider = imageUriProvider,
    nameProvider = nameProvider,
    onClick = onClick,
)


@Composable
fun OriginThreadCard(
    originThreadInfo: ImmutableHolder<OriginThreadInfo>,
    modifier: Modifier = Modifier,
) = FeedOriginThreadCard(
    originThreadInfo = originThreadInfo,
    modifier = modifier,
)

@Composable
fun ThreadReplyBtn(
    replyNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = FeedThreadReplyBtn(
    replyNum = replyNum,
    onClick = onClick,
    modifier = modifier,
)

@Composable
fun ThreadAgreeBtn(
    hasAgree: Boolean,
    agreeNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = FeedThreadAgreeBtn(
    hasAgree = hasAgree,
    agreeNum = agreeNum,
    onClick = onClick,
    modifier = modifier,
)

@Composable
fun ThreadShareBtn(
    shareNum: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) = FeedThreadShareBtn(
    shareNum = shareNum,
    onClick = onClick,
    modifier = modifier,
)

@Composable
fun FeedCardPlaceholder() = FeedCardPlaceholderSkeleton()

@Composable
@JvmName("FeedCardForThreadInfo")
fun FeedCard(
    item: ImmutableHolder<ThreadInfo>,
    onClick: (ThreadInfo) -> Unit,
    onAgree: (ThreadInfo) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (ThreadInfo) -> Unit = {},
    onClickUser: (User) -> Unit = {},
    onClickForum: (SimpleForum) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
    dislikeAction: @Composable () -> Unit = {},
) = FeedCardFromThreadInfo(
    item = item,
    onClick = onClick,
    onAgree = onAgree,
    modifier = modifier,
    onClickReply = onClickReply,
    onClickUser = onClickUser,
    onClickForum = onClickForum,
    onClickOriginThread = onClickOriginThread,
    dislikeAction = dislikeAction,
)

@Composable
@JvmName("FeedCardForThreadBean")
fun FeedCard(
    item: ImmutableHolder<ThreadBean>,
    onClick: (ThreadBean) -> Unit,
    onAgree: (ThreadBean) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (ThreadBean) -> Unit = {},
    onClickUser: (id: Long) -> Unit = {},
    onClickForum: (name: String) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
) = FeedCardFromThreadBean(
    item = item,
    onClick = onClick,
    onAgree = onAgree,
    modifier = modifier,
    onClickReply = onClickReply,
    onClickUser = onClickUser,
    onClickForum = onClickForum,
    onClickOriginThread = onClickOriginThread,
)

@Composable
fun FeedCard(
    item: ImmutableHolder<PostInfoList>,
    onClick: (PostInfoList) -> Unit,
    onAgree: (PostInfoList) -> Unit,
    modifier: Modifier = Modifier,
    onClickReply: (PostInfoList) -> Unit = {},
    onClickUser: (id: Long) -> Unit = {},
    onClickForum: (name: String) -> Unit = {},
    onClickOriginThread: (OriginThreadInfo) -> Unit = {},
) = FeedCardFromPostInfoList(
    item = item,
    onClick = onClick,
    onAgree = onAgree,
    modifier = modifier,
    onClickReply = onClickReply,
    onClickUser = onClickUser,
    onClickForum = onClickForum,
    onClickOriginThread = onClickOriginThread,
)

@Composable
fun VideoPlayer(
    videoUrl: String,
    thumbnailUrl: String,
    modifier: Modifier = Modifier,
    title: String = "",
) = FeedVideoPlayer(
    videoUrl = videoUrl,
    thumbnailUrl = thumbnailUrl,
    modifier = modifier,
    title = title,
)
