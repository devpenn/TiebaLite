package com.huanchengfly.tieba.post.ui.widgets.compose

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

    fun forum(forumName: String): String = "forum_page/${encode(forumName)}"
    fun userProfile(uid: Long): String = "user_profile_page/$uid"
    fun history(): String = "history_page"
    fun web(url: String, title: String? = null): String =
        "web_view_page?url=${encode(url)}" + (title?.let { "&title=${encode(it)}" } ?: "")

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")
}
