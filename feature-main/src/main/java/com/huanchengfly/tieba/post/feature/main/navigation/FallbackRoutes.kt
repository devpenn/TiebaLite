package com.huanchengfly.tieba.post.feature.main.navigation

/**
 * Temporary route contracts for destinations not yet represented in [com.huanchengfly.tieba.post.ui.widgets.compose.FeatureRoutes].
 * 待总控下沉为共享路由契约。
 */
object FallbackRoutes {
    const val HISTORY = "history_page"
    const val THREAD_STORE = "thread_store_page"
    const val APP_THEME = "app_theme_page"
    const val SETTINGS = "settings_page"
    const val ABOUT = "about_page"
    const val FOLLOW_LIST = "follow_list_page"
    const val HOT_TOPIC_LIST = "hot_topic_list_page"
    const val TOPIC_DETAIL = "topic_detail_page"

    val HistoryPageDestination get() = HISTORY.routeDirection()
    val ThreadStorePageDestination get() = THREAD_STORE.routeDirection()
    val AppThemePageDestination get() = APP_THEME.routeDirection()
    val SettingsPageDestination get() = SETTINGS.routeDirection()
    val AboutPageDestination get() = ABOUT.routeDirection()
    val FollowListPageDestination get() = FOLLOW_LIST.routeDirection()
    val HotTopicListPageDestination get() = HOT_TOPIC_LIST.routeDirection()
}
