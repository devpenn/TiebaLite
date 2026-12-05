package com.huanchengfly.tieba.post.ui.widgets.compose

import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import java.net.URLEncoder

/**
 * 跨 feature 路由字符串契约。
 * feature 只允许使用这里的 route builder / RouteRuntime 回调，禁止 import 其他 feature 的生成目的地。
 */
object FeatureRoutes {
    const val MAIN = "main_page"
    const val SEARCH = "search_page"
    const val HOT = "hot_page"
    const val THREAD_STORE = "thread_store_page"
    const val LOGIN = "login_page"
    const val THREAD = "thread_page"
    const val SUB_POSTS = "sub_posts_page"
    const val REPLY = "reply_page"
    const val APP_THEME = "app_theme_page"
    const val SETTINGS = "settings_page"
    const val ABOUT = "about_page"
    const val FOLLOW_LIST = "follow_list_page"
    const val HOT_TOPIC_LIST = "hot_topic_list_page"
    const val TOPIC_DETAIL = "topic_detail_page"

    fun forum(forumName: String): String = "forum_page/${encode(forumName)}"
    fun userProfile(uid: Long): String = "user_profile_page/$uid"
    fun history(): String = "history_page"
    fun threadStore(): String = THREAD_STORE
    fun appTheme(): String = APP_THEME
    fun settings(): String = SETTINGS
    fun about(): String = ABOUT
    fun followList(): String = FOLLOW_LIST
    fun hotTopicList(): String = HOT_TOPIC_LIST
    fun topicDetail(topicId: String, topicName: String? = null): String =
        "$TOPIC_DETAIL/$topicId" + (topicName?.let { "?topicName=${encode(it)}" } ?: "")

    fun web(url: String, title: String? = null): String =
        "web_view_page?url=${encode(url)}" + (title?.let { "&title=${encode(it)}" } ?: "")

    /** 最小 thread 路由契约；复杂参数（尤其是 ThreadInfo 预览）走 [RouteRuntime.navigateThread]。 */
    fun thread(threadId: Long): String = "$THREAD/$threadId"

    fun thread(
        threadId: Long,
        forumId: Long? = null,
        postId: Long = 0,
        seeLz: Boolean = false,
        sortType: Int = 0,
        from: String = "",
        scrollToReply: Boolean = false,
    ): String = "$THREAD/$threadId" +
            "?forumId=${encodeNullableLong(forumId)}" +
            "&postId=$postId" +
            "&seeLz=$seeLz" +
            "&sortType=$sortType" +
            "&from=${encode(from)}" +
            "&threadInfo=null" +
            "&scrollToReply=$scrollToReply"

    fun subPosts(
        threadId: Long,
        forumId: Long = 0,
        postId: Long = 0,
        subPostId: Long = 0,
        loadFromSubPost: Boolean = false,
    ): String = "$SUB_POSTS/$threadId" +
            "?forumId=$forumId" +
            "&postId=$postId" +
            "&subPostId=$subPostId" +
            "&loadFromSubPost=$loadFromSubPost"

    fun reply(
        forumId: Long,
        forumName: String,
        threadId: Long,
        postId: Long? = null,
        subPostId: Long? = null,
        replyUserId: Long? = null,
        replyUserName: String? = null,
        replyUserPortrait: String? = null,
        tbs: String? = null,
    ): String = "$REPLY/$forumId/${encode(forumName)}/$threadId" +
            "?postId=${encodeNullableLong(postId)}" +
            "&subPostId=${encodeNullableLong(subPostId)}" +
            "&replyUserId=${encodeNullableLong(replyUserId)}" +
            "&replyUserName=${encodeNullable(replyUserName)}" +
            "&replyUserPortrait=${encodeNullable(replyUserPortrait)}" +
            "&tbs=${encodeNullable(tbs)}"

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun encodeNullable(value: String?): String =
        value?.let(::encode) ?: "null"

    private fun encodeNullableLong(value: Long?): String =
        value?.toString() ?: "null"
}

data class RouteDirection(
    override val route: String,
) : com.ramcosta.composedestinations.spec.Direction

fun String.routeDirection(): com.ramcosta.composedestinations.spec.Direction = RouteDirection(this)
