package com.huanchengfly.tieba.post.ui.page.subposts

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.requiredHeightIn
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.DropdownMenuItem
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.Icon
import androidx.compose.material.IconButton
import androidx.compose.material.MaterialTheme
import androidx.compose.material.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastForEach
import com.huanchengfly.tieba.post.feature.misc.R as FeatureMiscR
import com.huanchengfly.tieba.post.api.models.protos.SubPostList
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.models.protos.bawuType
import com.huanchengfly.tieba.post.api.models.protos.plainText
import com.huanchengfly.tieba.post.api.models.protos.renders
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.threadBottomBar
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
import com.huanchengfly.tieba.post.feature.misc.destinations.CopyTextDialogPageDestination
import com.huanchengfly.tieba.post.ui.page.reply.ReplyArgs
import com.huanchengfly.tieba.post.ui.page.reply.ReplyDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.routeDirection
import com.huanchengfly.tieba.post.ui.widgets.compose.FeatureRoutes
import com.huanchengfly.tieba.post.ui.widgets.compose.PostCard
import com.huanchengfly.tieba.post.ui.widgets.compose.RouteRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.SubPostRoleChips
import com.huanchengfly.tieba.post.ui.widgets.compose.ThreadRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.Avatar
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockTip
import com.huanchengfly.tieba.post.ui.widgets.compose.BlockableContent
import com.huanchengfly.tieba.post.ui.widgets.compose.Card
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil.LocalAccount
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import com.ramcosta.composedestinations.spec.DestinationStyleBottomSheet
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Destination
@Composable
fun SubPostsPage(
    navigator: DestinationsNavigator,
    threadId: Long,
    forumId: Long = 0L,
    postId: Long = 0L,
    subPostId: Long = 0L,
    loadFromSubPost: Boolean = false,
    viewModel: SubPostsViewModel = pageViewModel()
) {
    ProvideNavigator(navigator) {
        SubPostsContent(
            viewModel = viewModel,
            forumId = forumId,
            threadId = threadId,
            postId = postId,
            subPostId = subPostId,
            loadFromSubPost = loadFromSubPost,
            onNavigateUp = { navigator.navigateUp() }
        )
    }
}

@Destination(
    style = DestinationStyleBottomSheet::class
)
@Composable
fun SubPostsSheetPage(
    navigator: DestinationsNavigator,
    threadId: Long,
    forumId: Long = 0L,
    postId: Long = 0L,
    subPostId: Long = 0L,
    loadFromSubPost: Boolean = false,
    viewModel: SubPostsViewModel = pageViewModel()
) {
    ProvideNavigator(navigator) {
        SubPostsContent(
            viewModel = viewModel,
            forumId = forumId,
            threadId = threadId,
            postId = postId,
            subPostId = subPostId,
            loadFromSubPost = loadFromSubPost,
            isSheet = true,
            onNavigateUp = { navigator.navigateUp() }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterialApi::class)
@Composable
internal fun SubPostsContent(
    viewModel: SubPostsViewModel,
    forumId: Long,
    threadId: Long,
    postId: Long,
    subPostId: Long = 0L,
    loadFromSubPost: Boolean = false,
    isSheet: Boolean = false,
    onNavigateUp: () -> Unit = {},
) {
    val navigator = LocalNavigator.current
    val account = LocalAccount.current

    LazyLoad(key = viewModel, loaded = viewModel.initialized) {
        viewModel.send(
            SubPostsUiIntent.Load(
                forumId,
                threadId,
                postId,
                subPostId.takeIf { loadFromSubPost } ?: 0L
            )
        )
    }

    val isRefreshing by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::isRefreshing,
        initial = false
    )
    val isLoading by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::isLoading,
        initial = false
    )
    val anti by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::anti,
        initial = null
    )
    val forum by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::forum,
        initial = null
    )
    val thread by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::thread,
        initial = null
    )
    val post by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::post,
        initial = null
    )
    val postContentRenders by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::postContentRenders,
        initial = persistentListOf()
    )
    val subPosts by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::subPosts,
        initial = persistentListOf()
    )
    val currentPage by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::currentPage,
        initial = 1
    )
    val totalCount by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::totalCount,
        initial = 0
    )
    val hasMore by viewModel.uiState.collectPartialAsState(
        prop1 = SubPostsUiState::hasMore,
        initial = true
    )

    val lazyListState = rememberLazyListState()

    viewModel.onEvent<SubPostsUiEvent.ScrollToSubPosts> {
        // 仅“点单条楼中楼进入”时定位到该条；查看全部时保持列表顶部。
        if (loadFromSubPost && subPostId != 0L) {
            delay(20)
            // 官方“楼层消息”效果：楼层主体保持在顶部可见，目标回复定位到视口中部并高亮。
            // 无统计头时楼层主体后紧跟第一条回复，索引少 1；scrollOffset 负值让目标条上方仍露出上一条内容。
            lazyListState.scrollToItem(
                index = 1 + subPosts.indexOfFirst { it.id == subPostId },
                scrollOffset = -600,
            )
        }
    }

    val confirmDeleteDialogState = rememberDialogState()
    var deleteSubPost by remember { mutableStateOf<ImmutableHolder<SubPostList>?>(null) }
    ConfirmDialog(
        dialogState = confirmDeleteDialogState,
        onConfirm = {
            if (deleteSubPost == null) {
                val isSelfPost =
                    if (post?.get { author_id } == 0L) post?.get { author?.id } == account?.uid?.toLongOrNull() else post?.get { author_id } == account?.uid?.toLongOrNull()
                viewModel.send(
                    SubPostsUiIntent.DeletePost(
                        forumId = forum?.get { id } ?: forumId,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId,
                        postId = post?.get { id } ?: postId,
                        deleteMyPost = isSelfPost,
                        tbs = anti?.get { tbs } ?: account?.tbs,
                    )
                )
            } else {
                val isSelfSubPost =
                    if (deleteSubPost!!.get { author_id } == 0L) deleteSubPost!!.get { author?.id } == account?.uid?.toLongOrNull() else
                        deleteSubPost!!.get { author_id } == account?.uid?.toLongOrNull()
                viewModel.send(
                    SubPostsUiIntent.DeletePost(
                        forumId = forum?.get { id } ?: forumId,
                        forumName = forum?.get { name }.orEmpty(),
                        threadId = threadId,
                        postId = post?.get { id } ?: postId,
                        subPostId = deleteSubPost!!.get { id },
                        deleteMyPost = isSelfSubPost,
                        tbs = anti?.get { tbs } ?: account?.tbs,
                    )
                )
            }
        }
    ) {
        Text(
            text = stringResource(
                id = FeatureMiscR.string.message_confirm_delete,
                if (deleteSubPost == null && post != null) stringResource(
                    id = FeatureMiscR.string.tip_post_floor,
                    post!!.get { floor })
                else stringResource(id = FeatureMiscR.string.this_reply)
            )
        )
    }

    val replyDialogState = rememberDialogState()
    var currentReplyArgs by remember { mutableStateOf<ReplyArgs?>(null) }
    if (currentReplyArgs != null) {
        ReplyDialog(args = currentReplyArgs!!, state = replyDialogState)
    }

//    onGlobalEvent<GlobalEvent.ReplySuccess>(
//        filter = { it.threadId == threadId && it.postId == postId }
//    ) { event ->
//        viewModel.send(
//            SubPostsUiIntent.Load(
//                forumId,
//                threadId,
//                postId,
//                subPostId.takeIf { loadFromSubPost } ?: 0L
//            )
//        )
//    }

    fun showReplyDialog(args: ReplyArgs) {
        currentReplyArgs = args
        replyDialogState.show()
    }

    StateScreen(
        // 底部弹层形态下限制高度，让上层保留蒙层与帖子内容，呈现真正的「底部弹层」。
        modifier = if (isSheet) {
            Modifier.fillMaxWidth().fillMaxHeight(0.8f)
        } else {
            Modifier.fillMaxSize()
        },
        isEmpty = subPosts.isEmpty(),
        isError = false,
        isLoading = isRefreshing
    ) {
        MyScaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TitleCentredToolbar(
                    // 弹层顶部不存在状态栏，去掉 toolbar 的 status bar inset，避免标题上留一段空白。
                    insets = !isSheet,
                    title = {
                        Text(text = post?.let {
                            stringResource(
                                id = FeatureMiscR.string.title_sub_posts,
                                it.get { floor })
                        } ?: stringResource(id = FeatureMiscR.string.title_sub_posts_default),
                            fontWeight = FontWeight.Bold, style = MaterialTheme.typography.h6)
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateUp) {
                            Icon(
                                imageVector = if (isSheet) Icons.Rounded.Close else Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(id = FeatureMiscR.string.btn_close)
                            )
                        }
                    },
                    actions = {
                        if (!isSheet) {
                            IconButton(onClick = {
                                RouteRuntime.navigateThread(
                                    ThreadRouteRequest(
                                        threadId = threadId,
                                        forumId = forum?.get { id } ?: forumId,
                                        postId = post?.get { id } ?: postId
                                    )
                                )
                            }) {
                                Icon(
                                    imageVector = Icons.Rounded.OpenInBrowser,
                                    contentDescription = stringResource(id = FeatureMiscR.string.btn_open_origin_thread)
                                )
                            }
                        }
                    }
                )
            },
            bottomBar = {
                if (account != null && !LocalContext.current.appPreferences.hideReply) {
                    Column(
                        modifier = Modifier.background(ExtendedTheme.colors.threadBottomBar)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Avatar(
                                data = StringUtil.getAvatarUrl(account.portrait),
                                size = Sizes.Tiny,
                                contentDescription = account.name,
                            )
                            Row(
                                modifier = Modifier
                                    .padding(vertical = 8.dp)
                                    .weight(1f)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(ExtendedTheme.colors.bottomBarSurface)
//                                    .clickable {
//                                        val fid = forum?.get { id } ?: forumId
//                                        val forumName = forum?.get { name }
//                                        if (fid != 0L) {
//                                            showReplyDialog(
//                                                ReplyArgs(
//                                                    forumId = fid,
//                                                    forumName = forumName.toString(),
//                                                    threadId = threadId,
//                                                    postId = postId,
//                                                )
//                                            )
//                                        }
//                                    }
                                    .debounceClickable(onClick = {
                                        val fid = forum?.get { id } ?: forumId
                                        val forumName = forum?.get { name }
                                        if (fid != 0L) {
                                            showReplyDialog(
                                                ReplyArgs(
                                                    forumId = fid,
                                                    forumName = forumName.toString(),
                                                    threadId = threadId,
                                                    postId = post?.get { id } ?: postId,
                                                )
                                            )
                                        }
                                    })
                                    .padding(8.dp),
                            ) {
                                Text(
                                    text = stringResource(id = FeatureMiscR.string.tip_reply_thread),
                                    style = MaterialTheme.typography.caption,
                                    color = ExtendedTheme.colors.onBottomBarSurface,
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .requiredHeightIn(min = if (LocalContext.current.appPreferences.liftUpBottomBar) 16.dp else 0.dp)
                        ) {
                            Spacer(
                                modifier = Modifier
                                    .windowInsetsBottomHeight(WindowInsets.navigationBars)
                            )
                        }
                    }
                }
            }
        ) { paddingValues ->
            LoadMoreLayout(
                modifier = Modifier.padding(paddingValues),
                isLoading = isLoading,
                onLoadMore = {
                    viewModel.send(
                        SubPostsUiIntent.LoadMore(
                            forumId,
                            threadId,
                            postId,
//                            subPostId,
                            page = currentPage + 1,
                        )
                    )
                },
                loadEnd = !hasMore,
                lazyListState = lazyListState,
                isEmpty = post == null && subPosts.isEmpty(),
            ) {
                MyLazyColumn(state = lazyListState) {
                    item(key = "Post$postId") {
                        post?.let {
                            if (isSheet) {
                                // 弹层形态：楼层主体按官方楼中楼页样式（名行+标签…点赞 / 完整正文 / 日期行）。
                                Column {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Avatar(
                                            data = StringUtil.getAvatarUrl(
                                                it.get { author?.portrait }
                                                    .takeIf { p -> !p.isNullOrEmpty() } ?: ""
                                            ),
                                            size = Sizes.Small,
                                            contentDescription = null,
                                            modifier = Modifier
                                                .align(Alignment.Top)
                                                .debounceClickable(
                                                    onClick = {
                                                        it.getNullableImmutable { author }?.let { user ->
                                                            RouteRuntime.navigateUserProfile(user.get { id })
                                                        }
                                                    }
                                                ),
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(
                                            text = StringUtil.getUsernameAnnotatedString(
                                                LocalContext.current,
                                                it.get { author?.name } ?: "",
                                                it.get { author?.nameShow }
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.body2
                                                .copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier
                                                .weight(1f, fill = false)
                                                .debounceClickable(
                                                    onClick = {
                                                        it.getNullableImmutable { author }?.let { user ->
                                                            RouteRuntime.navigateUserProfile(user.get { id })
                                                        }
                                                    }
                                                ),
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        SubPostRoleChips(
                                            isLz = thread?.get { author?.id } == it.get { author?.id },
                                            isFloorOwner = false,
                                            bawuType = it.get { author?.bawuType },
                                            floorLabel = null,
                                            userLevel = it.get { author?.level_id } ?: 0,
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        AgreeThumb(
                                            hasAgreed = it.get { agree?.hasAgree != 0 },
                                            agreeNum = it.get { agree?.diffAgreeNum ?: 0L },
                                            onClick = {
                                                val hasAgreed = it.get { agree?.hasAgree != 0 }
                                                viewModel.send(
                                                    SubPostsUiIntent.Agree(
                                                        forumId,
                                                        threadId,
                                                        post?.get { id } ?: postId,
                                                        agree = !hasAgreed
                                                    )
                                                )
                                            },
                                        )
                                    }
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier
                                            .padding(top = 4.dp)
                                            .fillMaxWidth(),
                                    ) {
                                        postContentRenders.fastForEach { render -> render.Render() }
                                    }
                                    Text(
                                        text = getDescText(
                                            it.get { time }.toLong(),
                                            it.get { author?.ip_address }
                                        ),
                                        style = MaterialTheme.typography.caption,
                                        color = ExtendedTheme.colors.textSecondary,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            } else {
                            Column {
                                PostCard(
                                    postHolder = it,
                                    contentRenders = postContentRenders,
                                    canDelete = { it.author_id == account?.uid?.toLongOrNull() || it.author?.id == account?.uid?.toLongOrNull() || thread?.get { author?.id } ==  account?.uid?.toLongOrNull() },
                                    onUserClick = {
                                        RouteRuntime.navigateUserProfile(it.id)
                                    },
                                    onAgree = {
                                        val hasAgreed = it.get { agree?.hasAgree != 0 }
                                        viewModel.send(
                                            SubPostsUiIntent.Agree(
                                                forumId,
                                                threadId,
                                                post?.get { id } ?: postId,
                                                agree = !hasAgreed
                                            )
                                        )
                                    },
                                    onReplyClick = {
                                        val fid = forum?.get { id } ?: forumId
                                        if (fid != 0L) {
                                            showReplyDialog(
                                                ReplyArgs(
                                                    forumId = fid,
                                                    forumName = forum?.get { name } ?: "",
                                                    threadId = threadId,
                                                    postId =  post?.get { id } ?: postId,
                                                    replyUserId = it.author?.id ?: it.author_id,
                                                    replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                                                        ?: it.author?.name,
                                                    replyUserPortrait = it.author?.portrait,
                                                )
                                            )
                                        }
                                    },
                                    onMenuCopyClick = {
                                        navigator.navigate(
                                            CopyTextDialogPageDestination(it)
                                        )
                                    },
                                ) {
                                    deleteSubPost = null
                                    confirmDeleteDialogState.show()
                                }
                                VerticalDivider(thickness = 2.dp)
                            }
                            }
                        }
                    }
                    // 点单条楼中楼进入（定位视图）不显示统计头，与官方“楼层消息”视图一致。
                    val showSubPostsHeader = !(isSheet && loadFromSubPost && subPostId != 0L)
                    val highlightSubPostId = if (showSubPostsHeader) 0L else subPostId
                    if (showSubPostsHeader) {
                        stickyHeader(key = "SubPostsHeader") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(ExtendedTheme.colors.background)
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    text = stringResource(
                                        id = FeatureMiscR.string.title_sub_posts_header,
                                        totalCount
                                    ),
                                    style = MaterialTheme.typography.subtitle1
                                )
                            }
                        }
                    }
                    itemsIndexed(
                        items = subPosts,
                        key = { _, subPost -> subPost.id }
                    ) { index, item ->
                        // 服务端未回填楼层号时，按已加载顺序推导（跨页累计）。
                        val floorLabel = item.subPost.get { floor }
                            .takeIf { it > 0 }
                            ?.let { "${it}楼" }
                            ?: "${index + 1}楼"
                        val postAuthorId = post?.get { author_id }
                            ?.takeIf { it != 0L }
                            ?: post?.get { author?.id }
                        SubPostItem(
                            item = item,
                            floorLabel = floorLabel,
                            highlight = highlightSubPostId != 0L && item.id == highlightSubPostId,
                            postAuthorId = postAuthorId,
                            canDelete = { it.author_id == account?.uid?.toLongOrNull() || it.author?.id == account?.uid?.toLongOrNull() || thread?.get { author?.id } ==  account?.uid?.toLongOrNull() },
                            threadAuthorId = thread?.get { author?.id },
                            onUserClick = {
                                RouteRuntime.navigateUserProfile(it.id)
                            },
                            onAgree = {
                                val hasAgreed = it.agree?.hasAgree != 0
                                viewModel.send(
                                    SubPostsUiIntent.Agree(
                                        forumId,
                                        threadId,
                                        post?.get { id } ?: postId,
                                        subPostId = it.id,
                                        agree = !hasAgreed
                                    )
                                )
                            },
                            onReplyClick = {
                                val fid = forum?.get { id } ?: forumId
                                if (fid != 0L) {
                                    showReplyDialog(
                                        ReplyArgs(
                                            forumId = fid,
                                            forumName = forum?.get { name } ?: "",
                                            threadId = threadId,
                                            postId = post?.get { id } ?: postId,
                                            subPostId = it.id,
                                            replyUserId = it.author?.id ?: it.author_id,
                                            replyUserName = it.author?.nameShow.takeIf { name -> !name.isNullOrEmpty() }
                                                ?: it.author?.name,
                                            replyUserPortrait = it.author?.portrait,
                                        )
                                    )
                                }
                            },
                            onMenuCopyClick = {
                                navigator.navigate(
                                    CopyTextDialogPageDestination(it)
                                )
//                                TiebaUtil.copyText(context, it)
                            },
                            onMenuDeleteClick = {
                                deleteSubPost = it.wrapImmutable()
                                confirmDeleteDialogState.show()
                            },
                        )
                    }
                }
            }
        }
    }
}

private fun getDescText(
    time: Long?,
    ipAddress: String?
): String {
    // 官方风格：仅日期（MM-dd）+ IP 属地（无“来自”前缀）；秒级时间戳补齐到毫秒。
    val texts = listOfNotNull(
        time?.takeIf { it > 0 }?.let {
            var ts = it.toString()
            while (ts.length < 13) ts += "0"
            java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.getDefault())
                .format(java.util.Date(ts.toLong()))
        },
        ipAddress?.takeIf { it.isNotBlank() }
    )
    if (texts.isEmpty()) return ""
    return texts.joinToString(" ")
}

@Composable
private fun SubPostItem(
    item: SubPostItemData,
    floorLabel: String? = null,
    highlight: Boolean = false,
    postAuthorId: Long? = null,
    threadAuthorId: Long? = null,
    canDelete: (SubPostList) -> Boolean = { false },
    onUserClick: (User) -> Unit = {},
    onAgree: (SubPostList) -> Unit = {},
    onReplyClick: (SubPostList) -> Unit = {},
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuDeleteClick: ((SubPostList) -> Unit)? = null,
) {
    val subPost = item.subPost
    val blocked = item.blocked
    val contentRenders = remember(subPost) { subPost.get { content.renders } }
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val account = LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val authorHolder = remember(subPost) { subPost.getNullableImmutable { author } }
    val hasAgreed = remember(subPost) {
        subPost.get { agree?.hasAgree == 1 }
    }
    val agreeNum = remember(subPost) {
        subPost.get { agree?.diffAgreeNum ?: 0L }
    }
    val menuState = rememberMenuState()
    BlockableContent(
        blocked = blocked,
        blockedTip = { BlockTip(text = { Text(text = stringResource(id = FeatureMiscR.string.tip_blocked_sub_post)) }) },
        modifier = Modifier
            .fillMaxWidth()
            .then(
                // 官方“楼层消息”定位效果：被点进的楼中楼回复带浅色通栏高亮。
                if (highlight) {
                    Modifier.background(ExtendedTheme.colors.primary.copy(alpha = 0.12f))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        LongClickMenu(
            menuState = menuState,
            indication = null,
            menuContent = {
                if (onMenuCopyClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            onMenuCopyClick(subPost.get { content.plainText })
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = FeatureMiscR.string.menu_copy))
                    }
                }
                if (account != null) {
                    if (!context.appPreferences.hideReply) {
                        DropdownMenuItem(
                            onClick = {
                                onReplyClick(subPost.get())
                                menuState.expanded = false
                            }
                        ) {
                            Text(text = stringResource(id = FeatureMiscR.string.btn_reply))
                        }
                    }
                    DropdownMenuItem(
                        onClick = {
                            coroutineScope.launch {
                                HostActionRuntime.reportPost(context, subPost.get { id }.toString()) { }
                            }
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = FeatureMiscR.string.title_report))
                    }
                }
                if (canDelete(subPost.get()) && onMenuDeleteClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            onMenuDeleteClick(subPost.get())
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = FeatureMiscR.string.title_delete))
                    }
                }
            },
            onClick = { onReplyClick(subPost.get()) }.takeUnless { context.appPreferences.hideReply || account == null }
        ) {
            // 官方风格楼中楼列表项：头像 | 名字行(昵称+身份标签…右侧点赞) | 正文 | 日期行
            Row(modifier = Modifier.fillMaxWidth()) {
                Avatar(
                    data = StringUtil.getAvatarUrl(
                        subPost.getNullableImmutable { author }?.get { portrait }
                    ),
                    size = Sizes.Small,
                    contentDescription = null,
                    modifier = Modifier
                        .align(Alignment.Top)
                        .debounceClickable(
                            onClick = {
                                authorHolder?.let { onUserClick(it.get()) }
                            }
                        ),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = StringUtil.getUsernameAnnotatedString(
                                LocalContext.current,
                                subPost.get { author?.name } ?: "",
                                subPost.get { author?.nameShow }
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.body2.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .debounceClickable(
                                    onClick = {
                                        authorHolder?.let { onUserClick(it.get()) }
                                    }
                                ),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        SubPostRoleChips(
                            isLz = authorHolder?.get { id } == threadAuthorId,
                            isFloorOwner = postAuthorId != null && authorHolder?.get { id } == postAuthorId,
                            bawuType = authorHolder?.get { bawuType },
                            floorLabel = floorLabel,
                            userLevel = authorHolder?.get { level_id } ?: 0,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        AgreeThumb(
                            hasAgreed = hasAgreed,
                            agreeNum = agreeNum,
                            onClick = { onAgree(subPost.get()) },
                        )
                    }
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .padding(top = 4.dp)
                            .fillMaxWidth(),
                    ) {
                        contentRenders.fastForEach { it.Render() }
                    }
                    Text(
                        text = getDescText(
                            subPost.get { time }.toLong(),
                            subPost.get { author?.ip_address }
                        ),
                        style = MaterialTheme.typography.caption,
                        color = ExtendedTheme.colors.textSecondary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

/** 官方风格点赞：拇指图标 + 数量，置右。 */
@Composable
private fun AgreeThumb(
    hasAgreed: Boolean,
    agreeNum: Long,
    onClick: () -> Unit,
) {
    val tint = if (hasAgreed) {
        ExtendedTheme.colors.accent
    } else {
        ExtendedTheme.colors.textSecondary
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier.debounceClickable(onClick = onClick),
    ) {
        Icon(
            imageVector = if (hasAgreed) Icons.Rounded.ThumbUp else Icons.Outlined.ThumbUp,
            contentDescription = stringResource(id = FeatureMiscR.string.title_agree),
            tint = tint,
            modifier = Modifier.size(16.dp),
        )
        if (agreeNum > 0) {
            Text(
                text = agreeNum.getShortNumString(),
                style = MaterialTheme.typography.caption,
                color = tint,
            )
        }
    }
}
