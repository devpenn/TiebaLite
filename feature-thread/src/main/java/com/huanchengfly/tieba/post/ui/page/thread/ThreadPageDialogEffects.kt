package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import android.util.Log
import android.content.Context
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.ButtonDefaults
import androidx.compose.material.CircularProgressIndicator
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.ModalBottomSheetLayout
import androidx.compose.material.ModalBottomSheetValue
import androidx.compose.material.ProvideTextStyle
import androidx.compose.material.ScaffoldState
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarResult
import androidx.compose.material.Surface
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ChromeReaderMode
import androidx.compose.material.icons.automirrored.rounded.ChromeReaderMode
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.AlignVerticalTop
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Face6
import androidx.compose.material.icons.rounded.FaceRetouchingOff
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Report
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material.rememberModalBottomSheetState
import androidx.compose.material.rememberScaffoldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.booleanToString
import com.huanchengfly.tieba.post.api.models.protos.PollInfo
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.bawuType
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.GlobalEvent
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toJson
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.ui.common.PbContentText
import com.huanchengfly.tieba.post.ui.common.PicWaterfallContentRender
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.utils.ColorUtils
import com.huanchengfly.tieba.post.ui.common.theme.compose.invertChipBackground
import com.huanchengfly.tieba.post.ui.common.theme.compose.invertChipContent
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicator
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.common.theme.compose.threadBottomBar
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.feature.thread.R as FeatureThreadR
import com.huanchengfly.tieba.post.ui.page.thread.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.FeatureRoutes
import com.huanchengfly.tieba.post.ui.widgets.compose.ReplyRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.PostCard
import com.huanchengfly.tieba.post.ui.widgets.compose.UserNameText
import com.huanchengfly.tieba.post.ui.widgets.compose.RouteRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.routeDirection
import com.huanchengfly.tieba.post.ui.widgets.compose.SubPostsRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BackNavigationIcon
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Button
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.Chip
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Container
import com.huanchengfly.tieba.post.ui.widgets.compose.ErrorScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.HorizontalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.ListMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.OriginThreadCard
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TextWithMinWidth
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalGrid
import com.huanchengfly.tieba.post.ui.widgets.compose.buildChipInlineContent
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.DateTimeUtils.getRelativeTimeString
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TranslationUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlin.concurrent.thread
import kotlin.math.max


@Composable
internal fun ThreadCollectBackDialog(
    isCollected: Boolean,
    bottomSheetVisible: Boolean,
    lastVisibilityPost: ImmutableHolder<Post>?,
    threadId: Long,
    context: Context,
    coroutineScope: CoroutineScope,
    navigator: DestinationsNavigator,
) {
    val dialogState = rememberDialogState()
    var collectPromptHandled by remember { mutableStateOf(false) }
    var readFloorBeforeBack by remember {
        mutableIntStateOf(1)
    }
    ConfirmDialog(
        dialogState = dialogState,
        onConfirm = {
            collectPromptHandled = true
            coroutineScope.launch {
                navigator.navigateUp()
                val lastVisibilityPostId = lastVisibilityPost?.get { id } ?: 0L
                if (lastVisibilityPostId != 0L) {
                    TiebaApi.getInstance()
                        .addStoreFlow(threadId, lastVisibilityPostId)
                        .catch {
                            context.toastShort(
                                FeatureThreadR.string.message_update_collect_mark_failed,
                                it.getErrorMessage()
                            )
                        }
                        .collect {
                            context.toastShort(FeatureThreadR.string.message_update_collect_mark_success)
                        }
                }
            }
        },
        onCancel = {
            collectPromptHandled = true
            coroutineScope.launch {
                navigator.navigateUp()
            }
        },
        onDismiss = {
            if (!collectPromptHandled) {
                collectPromptHandled = true
                coroutineScope.launch {
                    navigator.navigateUp()
                }
            }
        }
    ) {
        Text(text = stringResource(FeatureThreadR.string.message_update_collect_mark, readFloorBeforeBack))
    }
    MyBackHandler(
        enabled = isCollected && !bottomSheetVisible && !dialogState.show,
        currentScreen = ThreadPageDestination
    ) {
        readFloorBeforeBack = lastVisibilityPost?.get { floor } ?: 0
        if (readFloorBeforeBack != 0) {
            dialogState.show()
        } else {
            coroutineScope.launch {
                navigator.navigateUp()
            }
        }
    }
}

@Composable
internal fun ThreadDeleteDialog(
    dialogState: DialogState,
    deletePost: ImmutableHolder<Post>?,
    author: ImmutableHolder<User>?,
    curForumId: Long?,
    curForumName: String?,
    threadId: Long,
    curTbs: String?,
    user: ImmutableHolder<User>,
    viewModel: ThreadViewModel,
) {
    ConfirmDialog(
        dialogState = dialogState,
        onConfirm = {
            curForumId ?: return@ConfirmDialog
            if (deletePost == null) {
                val isSelfThread = author?.get { id } == user.get { id }
                viewModel.send(
                    ThreadUiIntent.DeleteThread(
                        forumId = curForumId,
                        forumName = curForumName.orEmpty(),
                        threadId = threadId,
                        deleteMyThread = isSelfThread,
                        tbs = curTbs
                    )
                )
            } else {
                val isSelfPost = deletePost.get { author_id } == user.get { id }
                viewModel.send(
                    ThreadUiIntent.DeletePost(
                        forumId = curForumId,
                        forumName = curForumName.orEmpty(),
                        threadId = threadId,
                        postId = deletePost.get { id },
                        deleteMyPost = isSelfPost,
                        tbs = curTbs
                    )
                )
            }
        }
    ) {
        Text(
            text = stringResource(
                id = FeatureThreadR.string.message_confirm_delete,
                if (deletePost == null) stringResource(id = FeatureThreadR.string.this_thread)
                else stringResource(id = FeatureThreadR.string.tip_post_floor, deletePost.get { floor })
            )
        )
    }
}

@Composable
internal fun ThreadJumpPageDialog(
    dialogState: DialogState,
    forum: ImmutableHolder<SimpleForum>?,
    forumId: Long?,
    threadId: Long,
    isSeeLz: Boolean,
    curSortType: Int,
    currentPageMax: Int,
    totalPage: Int,
    viewModel: ThreadViewModel,
) {
    PromptDialog(
        onConfirm = {
            viewModel.send(
                ThreadUiIntent.Load(
                    threadId = threadId,
                    forumId = forum?.get { id } ?: forumId,
                    page = it.toInt(),
                    seeLz = isSeeLz,
                    sortType = curSortType
                )
            )
        },
        dialogState = dialogState,
        onValueChange = { newVal, _ -> "^[0-9]*$".toRegex().matches(newVal) },
        title = { Text(text = stringResource(id = FeatureThreadR.string.title_jump_page)) },
        content = {
            Text(
                text = stringResource(
                    id = FeatureThreadR.string.tip_jump_page,
                    currentPageMax,
                    totalPage
                )
            )
        }
    )
}

@Composable
internal fun ThreadStoreUpdateEffect(
    from: String,
    extra: ThreadPageExtra?,
    initialPostId: Long,
    scaffoldState: ScaffoldState,
    context: Context,
    threadId: Long,
    forumId: Long?,
    seeLz: Boolean,
    sortType: Int,
    viewModel: ThreadViewModel,
) {
    LaunchedEffect(Unit) {
        if (from == ThreadPageFrom.FROM_STORE && extra is ThreadPageFromStoreExtra && extra.maxPid != initialPostId) {
            val result = scaffoldState.snackbarHostState.showSnackbar(
                context.getString(FeatureThreadR.string.message_store_thread_update, extra.maxFloor),
                context.getString(FeatureThreadR.string.button_load_new),
                SnackbarDuration.Long
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.send(
                    ThreadUiIntent.Load(
                        threadId,
                        page = 0,
                        postId = extra.maxPid,
                        forumId = forumId,
                        seeLz = seeLz,
                        sortType = sortType
                    )
                )
            }
        }
    }
}

@Composable
internal fun ThreadHistoryEffect(
    threadId: Long,
    threadTitle: String,
    author: ImmutableHolder<User>?,
    isSeeLz: Boolean,
    forum: ImmutableHolder<SimpleForum>?,
    lastVisibilityPost: ImmutableHolder<Post>?,
    lastVisibilityPostId: Long,
    context: Context,
) {
    var savedHistory by remember { mutableStateOf(false) }
    LaunchedEffect(threadId, threadTitle, author, lastVisibilityPostId) {
        if ((!savedHistory || lastVisibilityPostId != 0L) && !context.appPreferences.incognitoMode) {
            runCatching {
                if (threadTitle.isNotBlank()) {
                    HistoryUtil.saveHistory(
                        History(
                            title = threadTitle,
                            data = threadId.toString(),
                            type = HistoryUtil.TYPE_THREAD,
                            extras = ThreadHistoryInfoBean(
                                isSeeLz = isSeeLz,
                                pid = lastVisibilityPostId.toString(),
                                forumName = forum?.get { name },
                                floor = lastVisibilityPost?.get { floor }?.toString()
                            ).toJson(),
                            avatar = StringUtil.getAvatarUrl(author?.get { portrait }),
                            username = author?.get { nameShow }
                        )
                    )
                    savedHistory = true
                    Log.i("ThreadPage", "saveHistory $lastVisibilityPostId")
                }
            }
        }
    }
}
