package com.huanchengfly.tieba.post.ui.page.destinations

import com.huanchengfly.tieba.post.ui.page.thread.destinations.ThreadPageDestination as FeatureThreadPageDestination

/**
 * 旧 app 聚合层调用点兼容导出。
 * 待总控切换为 `RouteRuntime.navigateThread` 或 feature generated destination 后删除。
 */
typealias ThreadPageDestination = FeatureThreadPageDestination
