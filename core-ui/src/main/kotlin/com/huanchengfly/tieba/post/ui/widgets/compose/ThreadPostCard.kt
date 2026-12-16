package com.huanchengfly.tieba.post.ui.widgets.compose

import android.util.Log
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
import androidx.compose.material.LocalTextStyle
import androidx.compose.material.ProvideTextStyle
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
import com.huanchengfly.tieba.post.HostDisplayRuntime
import com.huanchengfly.tieba.post.api.TiebaApi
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
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.arch.collectPartialAsState
import com.huanchengfly.tieba.post.arch.onEvent
import com.huanchengfly.tieba.post.arch.onGlobalEvent
import com.huanchengfly.tieba.post.arch.pageViewModel
import com.huanchengfly.tieba.post.arch.wrapImmutable
import com.huanchengfly.tieba.post.core.ui.R as CoreUiR
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toJson
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.ui.common.PbContentRender
import com.huanchengfly.tieba.post.ui.common.PbContentText
import com.huanchengfly.tieba.post.ui.common.PicContentRender
import com.huanchengfly.tieba.post.ui.common.PicWaterfallContentRender
import com.huanchengfly.tieba.post.ui.common.theme.compose.ExtendedTheme
import com.huanchengfly.tieba.post.ui.common.theme.compose.invertChipBackground
import com.huanchengfly.tieba.post.ui.common.theme.compose.invertChipContent
import com.huanchengfly.tieba.post.ui.common.theme.compose.loadMoreIndicator
import com.huanchengfly.tieba.post.ui.common.theme.compose.pullRefreshIndicator
import com.huanchengfly.tieba.post.ui.common.theme.compose.threadBottomBar
import com.huanchengfly.tieba.post.ui.models.SubPostItemData
import com.huanchengfly.tieba.post.ui.page.LocalNavigator
import com.huanchengfly.tieba.post.ui.page.ProvideNavigator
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
import com.huanchengfly.tieba.post.ui.widgets.compose.FeatureRoutes
import com.huanchengfly.tieba.post.ui.widgets.compose.HorizontalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.HostActionRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.LazyLoad
import com.huanchengfly.tieba.post.ui.widgets.compose.ListMenuItem
import com.huanchengfly.tieba.post.ui.widgets.compose.LoadMoreLayout
import com.huanchengfly.tieba.post.ui.widgets.compose.LongClickMenu
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.MyLazyColumn
import com.huanchengfly.tieba.post.ui.widgets.compose.MyScaffold
import com.huanchengfly.tieba.post.ui.widgets.compose.OriginThreadCard
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.ReplyRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.RouteRuntime
import com.huanchengfly.tieba.post.ui.widgets.compose.Sizes
import com.huanchengfly.tieba.post.ui.widgets.compose.SubPostsRouteRequest
import com.huanchengfly.tieba.post.ui.widgets.compose.TextWithMinWidth
import com.huanchengfly.tieba.post.ui.widgets.compose.TipScreen
import com.huanchengfly.tieba.post.ui.widgets.compose.TitleCentredToolbar
import com.huanchengfly.tieba.post.ui.widgets.compose.UserHeader
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalDivider
import com.huanchengfly.tieba.post.ui.widgets.compose.VerticalGrid
import com.huanchengfly.tieba.post.ui.widgets.compose.buildChipInlineContent
import com.huanchengfly.tieba.post.ui.widgets.compose.debounceClickable
import com.huanchengfly.tieba.post.ui.widgets.compose.getIconColorByLevel
import com.huanchengfly.tieba.post.utils.DateTimeUtils
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberMenuState
import com.huanchengfly.tieba.post.ui.widgets.compose.routeDirection
import com.huanchengfly.tieba.post.ui.widgets.compose.states.StateScreen
import com.huanchengfly.tieba.post.utils.AccountUtil
import com.huanchengfly.tieba.post.utils.ColorUtils
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.StringUtil.getShortNumString
import com.huanchengfly.tieba.post.utils.TranslationUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlin.concurrent.thread
import kotlin.math.max
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

private fun getDescText(
    time: Long?,
    floor: Int,
    ipAddress: String?
): String {
    val texts = listOfNotNull(
        time?.let { DateTimeUtils.getRelativeTimeString(HostDisplayRuntime.context(), it) },
        if (floor > 1) HostDisplayRuntime.context().getString(CoreUiR.string.tip_post_floor, floor) else null,
        if (ipAddress.isNullOrEmpty()) null else HostDisplayRuntime.context().getString(
            CoreUiR.string.text_ip_location,
            ipAddress
        )
    )
    if (texts.isEmpty()) {
        return ""
    }
    return texts.joinToString(" · ")
}

private fun getIconColorByLevel(level: String): Int {
    var color = 0xFFB7BCB6.toInt()
    when (level) {
        "1", "2", "3" -> color = 0xFF2FBEAB.toInt()
        "4", "5", "6", "7", "8", "9" -> color = 0xFF3AA7E9.toInt()
        "10", "11", "12", "13", "14", "15" -> color = 0xFFFFA126.toInt()
        "16", "17", "18" -> color = 0xFFFF9C19.toInt()
    }
    return ColorUtils.greifyColor(color, 0.2f)
}

@Composable
fun PostAgreeBtn(
    hasAgreed: Boolean,
    agreeNum: Long,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    bare: Boolean = false,
) {
    val animatedColor by animateColorAsState(
        targetValue = if (hasAgreed) ExtendedTheme.colors.accent else ExtendedTheme.colors.textSecondary,
        label = "postAgreeBtnColor"
    )
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(4.dp),
        contentPadding = if (bare) {
            PaddingValues(horizontal = 4.dp, vertical = 4.dp)
        } else {
            PaddingValues(horizontal = 8.dp, vertical = 4.dp)
        },
        colors = ButtonDefaults.buttonColors(
            backgroundColor = if (bare) Color.Transparent else ExtendedTheme.colors.background,
            contentColor = animatedColor
        ),
        modifier = if (bare) {
            modifier.width(56.dp)
        } else {
            modifier
        }
    ) {
        Row(
            modifier = if (bare) Modifier.fillMaxWidth() else Modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = if (bare) {
                Arrangement.spacedBy(4.dp)
            } else {
                Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
            }
        ) {
            Icon(
                imageVector = if (hasAgreed) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                contentDescription = stringResource(id = CoreUiR.string.title_agree),
                tint = animatedColor,
                modifier = Modifier.size(16.dp)
            )
            // 楼中楼 bare 模式使用固定点赞槽：0 也要占位显示，保证所有心形/数字几何一致。
            if (bare || agreeNum > 0) {
                Text(
                    text = agreeNum.getShortNumString(),
                    color = animatedColor,
                    style = MaterialTheme.typography.caption,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}



@Composable
fun PostCard(
    postHolder: ImmutableHolder<Post>,
    contentRenders: ImmutableList<PbContentRender>,
    subPosts: ImmutableList<SubPostItemData> = persistentListOf(),
    threadAuthorId: Long = 0L,
    blocked: Boolean = false,
    canDelete: (Post) -> Boolean = { false },
    immersiveMode: Boolean = false,
    isCollected: (Post) -> Boolean = { false },
    showSubPosts: Boolean = true,
    onUserClick: (User) -> Unit = {},
    onAgree: () -> Unit = {},
    onReplyClick: (Post) -> Unit = {},
    onSubPostReplyClick: ((Post, SubPostList) -> Unit)? = null,
    onOpenSubPosts: (subPostId: Long) -> Unit = {},
    onMenuCopyClick: ((String) -> Unit)? = null,
    onMenuFavoriteClick: ((Post) -> Unit)? = null,
    onMenuDeleteClick: ((Post) -> Unit)? = null,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val account = AccountUtil.LocalAccount.current
    val coroutineScope = rememberCoroutineScope()
    val post = remember(postHolder) { postHolder.get() }
    val hasPadding = remember(key1 = postHolder, key2 = immersiveMode) {
        postHolder.get { floor > 1 } && !immersiveMode
    }
    val paddingModifier = Modifier.padding(start = if (hasPadding) Sizes.Small + 8.dp else 0.dp)
    val author = postHolder.get { author!! }
    val showTitle = remember(postHolder) {
        post.title.isNotBlank() && post.floor <= 1 && post.is_ntitle != 1
    }
    val hasAgreed = remember(postHolder) {
        post.agree?.hasAgree == 1
    }
    val agreeNum = remember(postHolder) {
        post.agree?.diffAgreeNum ?: 0L
    }
    val menuState = rememberMenuState()
    var translateResult by remember { mutableStateOf<String?>(null) }
    val translateDialogState = rememberDialogState()
    ConfirmDialog(
        dialogState = translateDialogState,
        onConfirm = {},
        title = {
            Text(text = stringResource(id = CoreUiR.string.title_translate_result))
        }
    ) {
        SelectionContainer {
            Text(text = translateResult.orEmpty())
        }
    }
    BlockableContent(
        blocked = blocked,
        blockedTip = {
            BlockTip {
                Text(
                    // 热门排序下的回复没有楼层号（floor=0），按"该回复"口径提示
                    text = stringResource(
                        id = if (postHolder.get { floor > 0 }) CoreUiR.string.tip_blocked_post else CoreUiR.string.tip_blocked_sub_post,
                        postHolder.get { floor },
                    ),
                )
            }
        },
        hideBlockedContent = context.appPreferences.hideBlockedContent || immersiveMode,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
    ) {
        LongClickMenu(
            menuState = menuState,
            indication = null,
            onClick = {
                onReplyClick(post)
            }.takeIf { !context.appPreferences.hideReply && account != null },
            menuContent = {
                if (onMenuCopyClick != null) {
                    DropdownMenuItem(
                        onClick = {
                            val copyText =
                                if (post.floor == 1) post.title + "\n" + post.content.plainText else post.content.plainText
                            onMenuCopyClick(copyText)
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = CoreUiR.string.menu_copy))
                    }
                }
                DropdownMenuItem(
                    onClick = {
                        menuState.expanded = false
                        val sourceText =
                            if (post.floor == 1) post.title + "\n" + post.content.plainText
                            else post.content.plainText
                        coroutineScope.launch {
                            TranslationUtil.translate(
                                sourceText,
                                context.appPreferences.translationEndpoint
                                    ?: TranslationUtil.DEFAULT_ENDPOINT
                            ).onSuccess {
                                translateResult = it
                                translateDialogState.show()
                            }.onFailure {
                                context.toastShort(CoreUiR.string.toast_translate_fail)
                            }
                        }
                    }
                ) {
                    Text(text = stringResource(id = CoreUiR.string.menu_translate))
                }
                if (account != null) {
                    if (!context.appPreferences.hideReply) {
                        DropdownMenuItem(
                            onClick = {
                                onReplyClick(post)
                                menuState.expanded = false
                            }
                        ) {
                            Text(text = stringResource(id = CoreUiR.string.btn_reply))
                        }
                    }
                    DropdownMenuItem(
                        onClick = {
                            coroutineScope.launch {
                                HostActionRuntime.reportPost(context, post.id.toString()) {}
                            }
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = CoreUiR.string.title_report))
                    }
                    if (onMenuFavoriteClick != null) {
                        DropdownMenuItem(
                            onClick = {
                                onMenuFavoriteClick(post)
                                menuState.expanded = false
                            }
                        ) {
                            if (isCollected(post)) {
                                Text(text = stringResource(id = CoreUiR.string.title_collect_on))
                            } else {
                                Text(text = stringResource(id = CoreUiR.string.title_collect_floor))
                            }
                        }
                    }
                    if ((canDelete(post) || threadAuthorId == account.uid.toLong()) && onMenuDeleteClick != null) {
                        DropdownMenuItem(
                            onClick = {
                                onMenuDeleteClick(post)
                                menuState.expanded = false
                            }
                        ) {
                            Text(text = stringResource(id = CoreUiR.string.title_delete))
                        }
                    }
                }
            }
        ) {
            Card(
                header = {
                    if (!immersiveMode) {
                        UserHeader(
                            avatar = {
                                Avatar(
                                    data = StringUtil.getAvatarUrl(author.portrait),
                                    size = Sizes.Small,
                                    contentDescription = stringResource(id = CoreUiR.string.user_portrait)
                                )
                            },
                            name = {
                                UserNameText(
                                    userName = StringUtil.getUsernameAnnotatedString(
                                        LocalContext.current,
                                        author.name,
                                        author.nameShow
                                    ),
                                    userLevel = author.level_id,
                                    isLz = author.id == threadAuthorId,
                                    bawuType = author.bawuType,
                                )
                            },
                            desc = {
                                Text(
                                    text = getDescText(
                                        post.time.toLong(),
                                        post.floor,
                                        author.ip_address
                                    )
                                )
                            },
                            onClick = {
                                onUserClick(author)
                            }
                        ) {
                            if (post.floor > 1) {
                                PostAgreeBtn(
                                    hasAgreed = hasAgreed,
                                    agreeNum = agreeNum,
                                    onClick = onAgree
                                )
                            }
                        }
                    }
                },
                content = {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = paddingModifier
                            .fillMaxWidth()
                    ) {
                        if (showTitle) {
                            Text(
                                text = post.title,
                                style = MaterialTheme.typography.subtitle1,
                                fontSize = 15.sp
                            )
                        }

                        if (isCollected(post)) {
                            Chip(
                                text = stringResource(id = CoreUiR.string.title_collected_floor),
                                invertColor = true,
                                prefixIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }

                        var waterfallImages: MutableList<PicContentRender>? = null

                        contentRenders.forEach { render ->
                            if (render is PicContentRender) {
                                if (waterfallImages == null) waterfallImages = mutableListOf()
                                waterfallImages!!.add(render)
                            } else {
                                waterfallImages?.let { PicWaterfallContentRender(it) }
                                waterfallImages = null
                                render.Render()
                            }
                        }
                        waterfallImages?.let { PicWaterfallContentRender(it) }
                    }

                    if (showSubPosts && post.sub_post_number > 0 && subPosts.isNotEmpty() && !immersiveMode) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(paddingModifier)
                                .clip(RoundedCornerShape(6.dp))
                                .background(ExtendedTheme.colors.floorCard)
                                .padding(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            subPosts.fastForEach { item ->
                                BlockableContent(
                                    blocked = item.blocked,
                                    blockedTip = {
                                        Text(
                                            text = stringResource(id = CoreUiR.string.tip_blocked_sub_post),
                                            style = MaterialTheme.typography.body2.copy(
                                                color = ExtendedTheme.colors.textDisabled,
                                                fontSize = 13.sp
                                            ),
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        )
                                    },
                                ) {
                                    SubPostItem(
                                        subPostList = item.subPost,
                                        subPostContent = item.subPostContent,
                                        floorLabel = item.floorLabel,
                                        floorOwner = item.floorOwner,
                                        threadAuthorId = threadAuthorId,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp),
                                        onReplyClick = {
                                            onSubPostReplyClick?.invoke(post, it)
                                        },
                                        onOpenSubPosts = onOpenSubPosts,
                                        onMenuCopyClick = {
                                            onMenuCopyClick?.invoke(it.content.plainText)
                                        }
                                    )
                                }
                            }

                            if (post.sub_post_number > subPosts.size) {
                                Text(
                                    text = stringResource(
                                        id = CoreUiR.string.open_all_sub_posts,
                                        post.sub_post_number
                                    ),
                                    style = MaterialTheme.typography.caption,
                                    fontSize = 13.sp,
                                    color = ExtendedTheme.colors.accent,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 2.dp)
                                        .debounceClickable(onClick = { onOpenSubPosts(0) })
                                        .padding(horizontal = 12.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
    }
}

@Composable
private fun SubPostItem(
    subPostList: ImmutableHolder<SubPostList>,
    subPostContent: AnnotatedString,
    modifier: Modifier = Modifier,
    onReplyClick: ((SubPostList) -> Unit)?,
    onOpenSubPosts: (Long) -> Unit,
    onMenuCopyClick: ((SubPostList) -> Unit)?,
    threadAuthorId: Long,
    floorLabel: String? = null,
    floorOwner: Boolean = false,
) {
    val context = LocalContext.current
    val navigator = LocalNavigator.current
    val coroutineScope = rememberCoroutineScope()
    val menuState = rememberMenuState()
    val author = subPostList.get { author }?.wrapImmutable()
    val isLz = author?.get { id } == threadAuthorId
    val bawuType = author?.get { bawuType }
    LongClickMenu(
        menuState = menuState,
        menuContent = {
            if (onMenuCopyClick != null) {
                DropdownMenuItem(
                    onClick = {
                        onMenuCopyClick(subPostList.get())
                        menuState.expanded = false
                    }
                ) {
                    Text(text = stringResource(id = CoreUiR.string.menu_copy))
                }
            }
            if (AccountUtil.LocalAccount.current != null) {
                if (!context.appPreferences.hideReply) {
                    DropdownMenuItem(
                        onClick = {
                            onReplyClick?.invoke(subPostList.get())
                            menuState.expanded = false
                        }
                    ) {
                        Text(text = stringResource(id = CoreUiR.string.title_reply))
                    }
                }
                DropdownMenuItem(
                    onClick = {
                        coroutineScope.launch {
                            HostActionRuntime.reportPost(
                                context,
                                subPostList.get { id }.toString()
                            ) {}
                        }
                        menuState.expanded = false
                    }
                ) {
                    Text(text = stringResource(id = CoreUiR.string.title_report))
                }
            }
        },
        shape = RoundedCornerShape(0),
        onClick = {
            onOpenSubPosts(subPostList.get { id })
        }
    ) {
        ProvideTextStyle(value = MaterialTheme.typography.body2.copy(color = ExtendedTheme.colors.text)) {
            PbContentText(
                text = subPostContent,
                modifier = modifier,
                // 与楼层正文完全同源：同字号（15sp）、同样式基准（body1，无固定行高）、同表情倍率，
                // 保证楼中楼预览的表情/文字尺寸与楼层一致，不再随继承样式漂移。
                fontSize = 15.sp,
                style = MaterialTheme.typography.body1,
                emoticonSize = 0.9f,
                overflow = TextOverflow.Ellipsis,
                maxLines = 4,
                lineSpacing = 0.8.sp,
                // 标签顺序与 UserNameText 一致：[楼主|层主] [吧务] [n楼]；配色同官方风
                inlineContent = buildMap {
                    if (isLz) {
                        put(
                            "Lz",
                            buildChipInlineContent(
                                stringResource(id = CoreUiR.string.tip_lz),
                                color = RoleLzColor,
                                backgroundColor = RoleLzColor.copy(alpha = 0.10f),
                                shape = AuthorRoleChipShape,
                                borderColor = RoleLzColor.copy(alpha = 0.45f),
                            )
                        )
                    } else if (floorOwner) {
                        put(
                            "FloorOwner",
                            buildChipInlineContent(
                                stringResource(id = CoreUiR.string.tip_floor_owner),
                                color = RoleFloorOwnerColor,
                                backgroundColor = RoleFloorOwnerColor.copy(alpha = 0.10f),
                                shape = AuthorRoleChipShape,
                                borderColor = RoleFloorOwnerColor.copy(alpha = 0.45f),
                            )
                        )
                    }
                    if (!bawuType.isNullOrBlank()) {
                        put(
                            "Bawu",
                            buildChipInlineContent(
                                bawuType,
                                color = RoleBawuColor,
                                backgroundColor = RoleBawuColor.copy(alpha = 0.08f),
                            )
                        )
                    }
                    if (floorLabel != null) {
                        put(
                            "Floor",
                            buildChipInlineContent(floorLabel)
                        )
                    }
                },
            )
        }
    }
}

/**
 * 身份标签官方风格：楼主/层主统一蓝描边（官方单色），吧务红描边；
 * 等级徽章颜色由等级决定（蓝/黄等），与身份标签无关。
 * 半透明底/描边，明暗主题通用。
 */
internal val RoleLzColor = Color(0xFF1E88E5)
internal val RoleFloorOwnerColor = Color(0xFF1E88E5)
internal val RoleBawuColor = Color(0xFFE53935)
internal val AuthorRoleChipShape = RoundedCornerShape(100)

/**
 * 身份标签组（官方顺序）：[楼主|层主] [吧主|小吧主] [等级] [n楼]。
 * 楼主/层主互斥（整帖楼主优先），n楼永远在最后。
 */
@Composable
fun SubPostRoleChips(
    isLz: Boolean,
    isFloorOwner: Boolean,
    bawuType: String?,
    floorLabel: String?,
    userLevel: Int = 0,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        if (isLz) {
            AuthorRoleChip(
                text = stringResource(id = CoreUiR.string.tip_lz),
                color = RoleLzColor,
                backgroundColor = RoleLzColor.copy(alpha = 0.08f),
                borderColor = RoleLzColor.copy(alpha = 0.45f),
            )
        } else if (isFloorOwner) {
            AuthorRoleChip(
                text = stringResource(id = CoreUiR.string.tip_floor_owner),
                color = RoleFloorOwnerColor,
                backgroundColor = RoleFloorOwnerColor.copy(alpha = 0.08f),
                borderColor = RoleFloorOwnerColor.copy(alpha = 0.45f),
            )
        }
        if (!bawuType.isNullOrBlank()) {
            AuthorRoleChip(
                text = bawuType,
                color = RoleBawuColor,
                backgroundColor = RoleBawuColor.copy(alpha = 0.06f),
                borderColor = RoleBawuColor.copy(alpha = 0.45f),
            )
        }
        if (userLevel > 0) {
            AuthorRoleChip(
                text = "$userLevel",
                color = Color(getIconColorByLevel("$userLevel")),
                backgroundColor = Color(getIconColorByLevel("$userLevel")).copy(alpha = 0.25f),
            )
        }
        if (!floorLabel.isNullOrBlank()) {
            AuthorRoleChip(text = floorLabel)
        }
    }
}

@Composable
fun UserNameText(
    userName: AnnotatedString,
    userLevel: Int,
    modifier: Modifier = Modifier,
    isLz: Boolean = false,
    isFloorOwner: Boolean = false,
    bawuType: String? = null,
    floorLabel: String? = null,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        PostNicknameText(
            text = userName,
            maxLines = 1,
            modifier = Modifier.weight(1f, fill = false),
        )
        SubPostRoleChips(
            isLz = isLz,
            isFloorOwner = isFloorOwner,
            bawuType = bawuType,
            floorLabel = floorLabel,
            userLevel = userLevel,
        )
    }
}

@Composable
fun AuthorRoleChip(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = ExtendedTheme.colors.onChip,
    backgroundColor: Color = ExtendedTheme.colors.chip,
    borderColor: Color? = null,
) {
    Text(
        text = text,
        maxLines = 1,
        softWrap = false,
        style = LocalTextStyle.current.copy(
            fontSize = 11.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Medium,
        ),
        textAlign = TextAlign.Center,
        color = color,
        modifier = modifier
            .then(
                if (borderColor != null) {
                    Modifier.border(
                        width = 1.dp,
                        color = borderColor,
                        shape = AuthorRoleChipShape,
                    )
                } else {
                    Modifier
                }
            )
            .clip(AuthorRoleChipShape)
            .background(backgroundColor)
            .padding(horizontal = 5.dp, vertical = 1.dp)
    )
}
