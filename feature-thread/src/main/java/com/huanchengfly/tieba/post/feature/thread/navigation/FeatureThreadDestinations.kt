package com.huanchengfly.tieba.post.feature.thread.navigation

import com.huanchengfly.tieba.post.ui.page.thread.destinations.ThreadPageDestination
import com.ramcosta.composedestinations.spec.DestinationSpec

/** :app 聚合入口；只导出 thread 域本轮迁移的 @Destination 页面。 */
val featureThreadDestinations: List<DestinationSpec<*>> = listOf(
    ThreadPageDestination,
)
