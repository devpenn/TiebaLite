package com.huanchengfly.tieba.post.ui.widgets.compose

import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo

/**
 * 复杂跨 feature 导航契约。
 *
 * 简单参数可直接用 [FeatureRoutes] 的 route builder；ThreadInfo 预览等自定义 NavType 参数不能
 * 用纯字符串契约可靠表达，因此宿主通过回调绑定生成 Destination。快照语义由调用方显式传入，
 * 禁止在契约层静默丢弃。
 */
object RouteRuntime {
    var onNavigateForumSearch: () -> Unit = {}
    var onNavigateLogin: () -> Unit = {}
    var onNavigateThread: (ThreadRouteRequest) -> Unit = {}
    var onNavigateSubPosts: (SubPostsRouteRequest) -> Unit = {}
    var onNavigateReply: (ReplyRouteRequest) -> Unit = {}

    fun navigateThread(request: ThreadRouteRequest) = onNavigateThread(request)
    fun navigateSubPosts(request: SubPostsRouteRequest) = onNavigateSubPosts(request)
    fun navigateReply(request: ReplyRouteRequest) = onNavigateReply(request)
}

data class ThreadRouteRequest(
    val threadId: Long,
    val forumId: Long? = null,
    val postId: Long = 0,
    val seeLz: Boolean = false,
    val sortType: Int = 0,
    val from: String = "",
    /** thread 域私有 sealed extra；feature 调用方不感知具体类型，宿主绑定后恢复。 */
    val extra: Any? = null,
    /** ThreadPage 秒开预览快照；为 null 表示原有无快照路径，不做降级或补齐。 */
    val threadInfo: ThreadInfo? = null,
    val scrollToReply: Boolean = false,
)

data class SubPostsRouteRequest(
    val threadId: Long,
    val forumId: Long = 0,
    val postId: Long = 0,
    val subPostId: Long = 0,
    val loadFromSubPost: Boolean = false,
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
