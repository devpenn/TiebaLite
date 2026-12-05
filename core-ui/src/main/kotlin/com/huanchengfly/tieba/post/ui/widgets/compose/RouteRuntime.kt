package com.huanchengfly.tieba.post.ui.widgets.compose

import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo

/** Complex cross-feature navigation contracts. */
object RouteRuntime {
    var onNavigateForumSearch: () -> Unit = {}
    var onNavigateLogin: () -> Unit = {}
    var onNavigateThread: (ThreadRouteRequest) -> Unit = {}
    var onNavigateSubPosts: (SubPostsRouteRequest) -> Unit = {}
    var onNavigateReply: (ReplyRouteRequest) -> Unit = {}
    var onNavigateWeb: (String, String?) -> Unit = { _, _ -> }
    var onNavigateUserProfile: (Long) -> Unit = {}
    var onNavigatePhotoView: (android.content.Context, com.huanchengfly.tieba.post.models.PhotoViewData) -> Unit = { _, _ -> }

    fun navigateThread(request: ThreadRouteRequest) = onNavigateThread(request)
    fun navigateSubPosts(request: SubPostsRouteRequest) = onNavigateSubPosts(request)
    fun navigateReply(request: ReplyRouteRequest) = onNavigateReply(request)
    fun navigateWeb(url: String, title: String? = null) = onNavigateWeb(url, title)
    fun navigateUserProfile(uid: Long) = onNavigateUserProfile(uid)
    fun navigatePhotoView(context: android.content.Context, data: com.huanchengfly.tieba.post.models.PhotoViewData) =
        onNavigatePhotoView(context, data)
}

data class ThreadRouteRequest(
    val threadId: Long,
    val forumId: Long? = null,
    val postId: Long = 0,
    val seeLz: Boolean = false,
    val sortType: Int = 0,
    val from: String = "",
    val extra: Any? = null,
    val threadInfo: ThreadInfo? = null,
    val scrollToReply: Boolean = false,
)

data class SubPostsRouteRequest(
    val threadId: Long,
    val forumId: Long = 0,
    val postId: Long = 0,
    val subPostId: Long = 0,
    val loadFromSubPost: Boolean = false,
    val isSheet: Boolean = false,
)

data class ReplyRouteRequest(
    val forumId: Long,
    val forumName: String,
    val threadId: Long,
    val postId: Long? = null,
    val subPostId: Long? = null,
    val replyUserId: Long? = null,
    val replyUserName: String? = null,
    val replyUserPortrait: String? = null,
    val tbs: String? = null,
)

object HostUiRuntime {
    var statusBarColorTransformer: ((androidx.compose.ui.graphics.Color) -> androidx.compose.ui.graphics.Color) = { it }
}

/** Shared contract for ThreadPage's store-entry restore payload. */
data class ThreadStoreRouteExtra(
    val maxPid: Long,
    val maxFloor: Int,
)
