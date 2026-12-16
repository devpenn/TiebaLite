package com.huanchengfly.tieba.post.ui.page.thread

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.util.Log
import android.content.Context
import androidx.compose.material.ScaffoldState
import androidx.compose.material.SnackbarDuration
import androidx.compose.material.SnackbarResult
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.huanchengfly.tieba.post.api.TiebaApi
import com.huanchengfly.tieba.post.api.models.protos.Post
import com.huanchengfly.tieba.post.api.models.protos.SimpleForum
import com.huanchengfly.tieba.post.api.models.protos.User
import com.huanchengfly.tieba.post.api.retrofit.exception.getErrorMessage
import com.huanchengfly.tieba.post.arch.ImmutableHolder
import com.huanchengfly.tieba.post.models.ThreadHistoryInfoBean
import com.huanchengfly.tieba.post.models.database.History
import com.huanchengfly.tieba.post.toJson
import com.huanchengfly.tieba.post.toastShort
import com.huanchengfly.tieba.post.feature.thread.R as FeatureThreadR
import com.huanchengfly.tieba.post.ui.page.thread.destinations.ThreadPageDestination
import com.huanchengfly.tieba.post.ui.widgets.compose.ConfirmDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.MyBackHandler
import com.huanchengfly.tieba.post.ui.widgets.compose.PromptDialog
import com.huanchengfly.tieba.post.ui.widgets.compose.rememberDialogState
import com.huanchengfly.tieba.post.ui.widgets.compose.DialogState
import com.huanchengfly.tieba.post.utils.HistoryUtil
import com.huanchengfly.tieba.post.utils.StringUtil
import com.huanchengfly.tieba.post.utils.appPreferences
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import kotlin.concurrent.thread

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
                // 热门排序下的回复没有楼层号（floor=0），按"回复"口径提示
                else deletePost.get { floor }.takeIf { it > 0 }
                    ?.let { stringResource(id = FeatureThreadR.string.tip_post_floor, it) }
                    ?: stringResource(id = FeatureThreadR.string.title_reply)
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
                                // 热门排序下楼层号为 0，不作为阅读位置记录
                                floor = lastVisibilityPost?.get { floor }?.takeIf { it > 0 }?.toString()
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
