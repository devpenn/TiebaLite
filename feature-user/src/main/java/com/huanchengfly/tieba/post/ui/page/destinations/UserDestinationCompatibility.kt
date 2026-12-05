package com.huanchengfly.tieba.post.ui.page.destinations

import androidx.compose.material.ExperimentalMaterialApi
import com.huanchengfly.tieba.post.ui.page.user.destinations.FollowListPageDestination as FeatureFollowListPageDestination
import com.huanchengfly.tieba.post.ui.page.user.destinations.UserProfilePageDestination as FeatureUserProfilePageDestination

@OptIn(ExperimentalMaterialApi::class)
/**
 * 过渡兼容：保持旧包路径的 app 调用点可编译。
 * 待总控切换 FeatureRoutes/RouteRuntime 后删除本文件。
 */
val UserProfilePageDestination: FeatureUserProfilePageDestination
    get() = FeatureUserProfilePageDestination

val FollowListPageDestination: FeatureFollowListPageDestination
    get() = FeatureFollowListPageDestination
