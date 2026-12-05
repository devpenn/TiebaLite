package com.huanchengfly.tieba.post.feature.user.navigation

import androidx.compose.material.ExperimentalMaterialApi

import com.huanchengfly.tieba.post.ui.page.user.destinations.FollowListPageDestination
import com.huanchengfly.tieba.post.ui.page.user.destinations.UserProfilePageDestination
import com.ramcosta.composedestinations.spec.DestinationSpec

/** 导出 user feature 精确迁移的两个目的地。 */
@OptIn(ExperimentalMaterialApi::class)
val featureUserDestinations: List<DestinationSpec<*>> = listOf(
    UserProfilePageDestination as DestinationSpec<*>,
    FollowListPageDestination as DestinationSpec<*>,
)
