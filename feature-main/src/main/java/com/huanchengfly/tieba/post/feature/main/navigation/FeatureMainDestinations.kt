package com.huanchengfly.tieba.post.feature.main.navigation

import com.huanchengfly.tieba.post.ui.page.main.destinations.HotPageDestination
import com.huanchengfly.tieba.post.ui.page.main.destinations.MainPageDestination
import com.huanchengfly.tieba.post.ui.page.main.destinations.NotificationsPageDestination
import com.ramcosta.composedestinations.spec.DestinationSpec

val featureMainDestinations: List<DestinationSpec<*>> = listOf(
    MainPageDestination,
    NotificationsPageDestination,
    HotPageDestination,
)
