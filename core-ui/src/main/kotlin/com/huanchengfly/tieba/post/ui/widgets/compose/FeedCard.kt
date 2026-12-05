package com.huanchengfly.tieba.post.ui.widgets.compose

import android.content.pm.ActivityInfo
import android.util.Log
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.LocalContentColor
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PhotoSizeSelectActual
import androidx.compose.material.icons.rounded.SwapCalls
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.movableContentOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import androidx.compose.ui.util.fastForEachIndexed
import com.eygraber.compose.placeholder.PlaceholderHighlight
import com.eygraber.compose.placeholder.material.fade
import com.eygraber.compose.placeholder.material.placeholder
import com.stoyanvuchev.systemuibarstweaker.rememberSystemUIBarsTweaker
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.utils.DataRuntime
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.api.models.ThreadBean
import com.huanchengfly.tieba.post.api.models.protos.Media
import com.huanchengfly.tieba.post.api.models.protos.OriginThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.PostInfoList
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.VideoInfo
import com.huanchengfly.tieba.post.api.models.protos.abstractText
import com.huanchengfly.tieba.post.api.models.protos.renders
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.LocalWindowSizeClass
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.findActivity
import com.huanchengfly.tieba.post.goToActivity
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.windowsizeclass.WindowWidthSizeClass
import com.huanchengfly.tieba.post.ui.utils.getPhotoViewData
import com.huanchengfly.tieba.post.ui.widgets.compose.video.DefaultVideoPlayerController
import com.huanchengfly.tieba.post.ui.widgets.compose.video.OnFullScreenModeChangedListener
import com.huanchengfly.tieba.post.ui.widgets.compose.video.VideoPlayerSource
import com.huanchengfly.tieba.post.ui.widgets.compose.video.rememberVideoPlayerController
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.utils.EmoticonUtil.emoticonString
import com.huanchengfly.tieba.post.ui.widgets.compose.ImageRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedBadge
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardContainer
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedOriginThreadCard
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadForumInfo
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadMedia
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardFromPostInfoList
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardFromThreadBean
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardFromThreadInfo
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedCardPlaceholderSkeleton
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadAgreeBtn
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadReplyBtn
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadShareBtn
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedForumInfoChip
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedThreadContent
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.FeedUserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.feed.ThreadUserHeader
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.appPreferences
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlin.math.max
import kotlin.math.min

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
) {
    val context = LocalContext.current
    val systemUIBarsTweaker = rememberSystemUIBarsTweaker()
    val videoPlayerController = rememberVideoPlayerController(
        source = VideoPlayerSource.Network(videoUrl),
        thumbnailUrl = thumbnailUrl,
        fullScreenModeChangedListener = object : OnFullScreenModeChangedListener {
            override fun onFullScreenModeChanged(isFullScreen: Boolean) {
                Log.i("VideoPlayer", "onFullScreenModeChanged $isFullScreen")
                systemUIBarsTweaker.tweakStatusBarVisibility(!isFullScreen)
                systemUIBarsTweaker.tweakNavigationBarVisibility(!isFullScreen)
                if (isFullScreen) {
                    context.findActivity()?.requestedOrientation =
                        ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                } else {
                    context.findActivity()?.requestedOrientation =
                        ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                }
            }
        }
    )
    val fullScreen by (videoPlayerController as DefaultVideoPlayerController).collect { isFullScreen }
    val videoPlayerContent =
        movableContentOf { isFullScreen: Boolean, playerModifier: Modifier ->
            com.huanchengfly.tieba.post.ui.widgets.compose.video.VideoPlayer(
                videoPlayerController = videoPlayerController,
                modifier = playerModifier,
                backgroundColor = if (isFullScreen) Color.Black else Color.Transparent
            )
        }

    if (fullScreen) {
        Spacer(
            modifier = modifier
        )
        FullScreen {
            DisposableEffect(
                videoPlayerContent(
                    true,
                    Modifier.fillMaxSize()
                )
            ) {
                onDispose {
                    videoPlayerController.release()
                }
            }
        }
    } else {
        DisposableEffect(
            videoPlayerContent(
                false,
                modifier
            )
        ) {
            onDispose {
                videoPlayerController.release()
            }
        }
    }
}
